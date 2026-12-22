package com.alaa.legacyrouteropener.data.network.client

import com.alaa.legacyrouteropener.data.network.http.Headers
import com.alaa.legacyrouteropener.data.network.http.HttpWireCodec
import com.alaa.legacyrouteropener.data.network.http.RouterRequest
import com.alaa.legacyrouteropener.data.network.http.RouterResponse
import com.alaa.legacyrouteropener.data.network.http.first
import com.alaa.legacyrouteropener.data.network.io.MemoryBudget
import com.alaa.legacyrouteropener.data.network.io.SocketDeadline
import com.alaa.legacyrouteropener.data.network.io.SocketRegistry
import com.alaa.legacyrouteropener.data.network.io.WireBody
import com.alaa.legacyrouteropener.data.network.tls.HandshakeInput
import com.alaa.legacyrouteropener.data.network.tls.LegacyRouterTlsClient
import com.alaa.legacyrouteropener.data.network.tls.TlsProfile
import com.alaa.legacyrouteropener.domain.model.Endpoint
import com.alaa.legacyrouteropener.domain.model.HardwarePreset
import com.alaa.legacyrouteropener.domain.model.TlsInfo
import org.bouncycastle.tls.TlsClientProtocol
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.EOFException
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.net.ConnectException
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.Socket
import java.net.SocketException
import java.net.SocketTimeoutException
import java.util.concurrent.Semaphore
import java.util.concurrent.TimeUnit

internal class DirectRouterHttpClient(
    private val target: Endpoint,
    preset: HardwarePreset,
    private val budget: MemoryBudget,
    private val sockets: SocketRegistry,
    private val blockedPort: Int,
    private val origin: String,
    private val dnsResolver: (String) -> Array<InetAddress> = InetAddress::getAllByName,
    private val socketConnector: (Socket, InetSocketAddress, Int) -> Unit = { socket, address, timeoutMs ->
        socket.connect(address, timeoutMs)
    }
) : RouterHttpClient {
    private data class Attempt(val endpoint: Endpoint, val profile: TlsProfile?)
    private class BeforeWrite(
        val staged: UpstreamStageException,
        val connected: Boolean,
        val plaintext: Boolean
    ) : IOException(staged.message, staged)
    private val presetConfig = preset.toConfig()
    private val slots = Semaphore(presetConfig.sockets, true)
    private val isImplicitTarget get() = !target.explicitScheme && !target.explicitPort
    @Volatile private var preferred: Attempt? = null

    override fun send(request: RouterRequest, cookies: String): UpstreamResult {
        var acquired = acquireSlot()
        try {
            val cached = preferred
            val attempts = buildAttempts(cached)
            val dns = dnsResolver(target.host).filterNot { it.isAnyLocalAddress || it.isMulticastAddress }
            if (dns.isEmpty()) throw IOException("Target resolves to a blocked address")
            var last: IOException? = null
            var retriedCached = false
            while (attempts.isNotEmpty() && !sockets.closed) {
                val attempt = attempts.removeFirst()
                try {
                    return connect(attempt, dns, request, cookies).also { result ->
                        if (shouldCachePreferred(attempt, result.response)) {
                            preferred = attempt
                        } else if (preferred == attempt) {
                            preferred = null
                        }
                    }
                } catch (failure: BeforeWrite) {
                    val staged = failure.staged
                    val cause = staged.cause
                    last = staged
                    val endpoint = attempt.endpoint
                    if (attempt == cached && !retriedCached &&
                        (cause is SocketException || cause is EOFException)
                    ) {
                        retriedCached = true
                        // Release the permit during retry backoff so scarce 2-socket presets don't stall.
                        slots.release()
                        acquired = false
                        Thread.sleep(150)
                        if (sockets.closed) break
                        acquired = acquireSlot()
                        attempts.addFirst(attempt)
                        continue
                    }
                    val connectTimedOut = !failure.connected && cause is SocketTimeoutException
                    if (connectTimedOut && endpoint.tls && isImplicitTarget) {
                        attempts.removeAll { it.endpoint == endpoint }
                    }
                    enqueueHttpFallbackIfNeeded(endpoint, cause, connectTimedOut, failure.plaintext, cached, attempts)
                    if (attempt == cached) preferred = null
                    if (connectTimedOut && !(endpoint.tls && isImplicitTarget && attempts.any { !it.endpoint.tls })) break
                }
            }
            throw last ?: IOException("Session closed")
        } finally {
            if (acquired) slots.release()
        }
    }

    private fun acquireSlot(): Boolean {
        if (sockets.closed || !slots.tryAcquire(15, TimeUnit.SECONDS)) throw IOException("Upstream busy")
        return true
    }

    private fun buildAttempts(cached: Attempt?): ArrayDeque<Attempt> {
        val attempts = ArrayDeque<Attempt>()
        if (cached != null) attempts.add(cached)
        val profiles = if (!target.tls) listOf(null) else if (presetConfig.preferLegacyTls) {
            listOf(TlsProfile.LEGACY_STRIPPED, TlsProfile.MODERN, TlsProfile.SSLV3_ONLY)
        } else {
            listOf(TlsProfile.MODERN, TlsProfile.LEGACY_STRIPPED, TlsProfile.SSLV3_ONLY)
        }
        profiles.map { Attempt(target, it) }.filterNot { it == cached }.forEach(attempts::add)
        return attempts
    }

    private fun enqueueHttpFallbackIfNeeded(
        endpoint: Endpoint,
        cause: IOException,
        connectTimedOut: Boolean,
        plaintext: Boolean,
        cached: Attempt?,
        attempts: ArrayDeque<Attempt>
    ) {
        val implicitHttp = isImplicitTarget &&
            (connectTimedOut || cause is ConnectException || cause is SocketException || cause is EOFException)
        val customHttp = !target.explicitScheme && target.explicitPort && plaintext
        if (endpoint.tls && (implicitHttp || customHttp)) {
            val fallback = Attempt(endpoint.copy(tls = false, port = if (implicitHttp) 80 else endpoint.port), null)
            if (cached != fallback && fallback !in attempts) attempts.addLast(fallback)
        }
    }

    private fun shouldCachePreferred(attempt: Attempt, response: RouterResponse): Boolean {
        if (!attempt.endpoint.tls && target.tls && response.status in 300..399) {
            val location = response.headers.first("location")?.trim() ?: return true
            val redirectedHost = httpsRedirectLocation.matchEntire(location)?.groupValues?.get(1)
            if (redirectedHost != null && redirectedHost.equals(target.bracketedHost, ignoreCase = true)) {
                return false
            }
        }
        return true
    }

    private fun connect(
        attempt: Attempt,
        addresses: List<InetAddress>,
        request: RouterRequest,
        cookies: String
    ): UpstreamResult {
        val endpoint = attempt.endpoint
        var socket: Socket? = null
        var connected = false
        var startedWrite = false
        var stage = UpstreamStage.CONNECT
        var inspection: HandshakeInput? = null
        val connectTimeoutMs = if (isImplicitTarget) IMPLICIT_CONNECT_TIMEOUT_MS else DEFAULT_CONNECT_TIMEOUT_MS
        try {
            socket = dialSocket(endpoint, addresses, connectTimeoutMs)
            connected = true
            val rawInput = BufferedInputStream(socket.getInputStream())
            val rawOutput = socket.getOutputStream()
            val tls = attempt.profile?.let { profile ->
                stage = UpstreamStage.TLS
                val probe = HandshakeInput(rawInput)
                inspection = probe
                negotiateTls(socket, endpoint, profile, probe, rawOutput)
            }
            val output = BufferedOutputStream(tls?.first?.outputStream ?: rawOutput, 8192)
            val input = BufferedInputStream(tls?.first?.inputStream ?: rawInput)
            val headers = buildUpstreamHeaders(endpoint, request, cookies)
            stage = UpstreamStage.WRITE
            SocketDeadline(socket, WRITE_TIMEOUT_MS).use { deadline ->
                deadline.check()
                startedWrite = true
                HttpWireCodec.writeHead(output, "${request.method} ${request.path} HTTP/1.1", headers, canonicalNames = true)
                request.body.writeTo(output)
                output.flush()
            }
            request.body.close()
            stage = UpstreamStage.READ
            val response = readUpstreamResponse(socket, input, request.method)
            val telemetry = tls?.second ?: TlsInfo(endpoint.authority, "HTTP")
            return UpstreamResult(response, endpoint, telemetry)
        } catch (failure: IOException) {
            val staged = if (failure is UpstreamStageException) failure else UpstreamStageException(stage, endpoint.port, failure)
            if (startedWrite || sockets.closed) throw staged
            throw BeforeWrite(staged, connected, inspection?.isPlaintext() == true)
        } finally {
            if (socket != null) {
                sockets.forget(socket)
                runCatching { socket.close() }
            }
        }
    }

    private fun dialSocket(endpoint: Endpoint, addresses: List<InetAddress>, connectTimeoutMs: Int): Socket {
        // Use vetted numerical addresses for the dial. HTTP Host and TLS SNI still use the configured hostname.
        val allowed = addresses.filterNot { it.isLoopbackAddress && endpoint.port == blockedPort }
        if (allowed.isEmpty()) throw IOException("Self-proxy blocked")
        var lastError: IOException? = null
        for (address in allowed) {
            if (sockets.closed) throw IOException("Session closed")
            val candidate = sockets.track(Socket())
            try {
                socketConnector(candidate, InetSocketAddress(address, endpoint.port), connectTimeoutMs)
                return candidate
            } catch (failure: IOException) {
                sockets.forget(candidate)
                runCatching { candidate.close() }
                lastError = failure
            }
        }
        throw lastError ?: IOException("Unable to connect")
    }

    private fun negotiateTls(
        socket: Socket,
        endpoint: Endpoint,
        profile: TlsProfile,
        probe: HandshakeInput,
        rawOutput: OutputStream
    ): Pair<TlsClientProtocol, TlsInfo> {
        val protocol = TlsClientProtocol(probe, rawOutput)
        val client = LegacyRouterTlsClient(endpoint, profile)
        SocketDeadline(socket, TLS_HANDSHAKE_TIMEOUT_MS).use { deadline ->
            deadline.check()
            protocol.connect(client)
        }
        return protocol to client.info()
    }

    private fun buildUpstreamHeaders(endpoint: Endpoint, request: RouterRequest, cookies: String): Headers {
        val headers = HttpWireCodec.forwardedHeaders(request.headers).toMutableMap()
        headers.keys.removeAll(strippedUpstreamHeaders)
        headers["host"] = listOf(endpoint.authority)
        headers["connection"] = listOf("close")
        headers["accept-encoding"] = listOf("identity")
        val incomingOrigin = headers.first("origin")
        if (incomingOrigin == null || incomingOrigin.equals(origin, ignoreCase = true)) {
            headers["origin"] = listOf(endpoint.url)
        }
        val incomingReferer = headers.first("referer")
        headers["referer"] = listOf(
            when {
                incomingReferer == null -> "${endpoint.url}/"
                incomingReferer.equals(origin, ignoreCase = true) -> "${endpoint.url}/"
                incomingReferer.startsWith("$origin/", ignoreCase = true) ->
                    endpoint.url + incomingReferer.substring(origin.length)
                else -> incomingReferer
            }
        )
        if (cookies.isNotEmpty()) headers["cookie"] = listOf(cookies)
        if (request.body.size > 0 || request.method in setOf("POST", "PUT", "PATCH") ||
            request.headers.containsKey("content-length") || request.headers.containsKey("transfer-encoding")) {
            headers["content-length"] = listOf(request.body.size.toString())
        }
        return headers
    }

    private fun readUpstreamResponse(socket: Socket, input: InputStream, method: String): RouterResponse {
        val head = SocketDeadline(socket, RESPONSE_HEAD_TIMEOUT_MS).use {
            it.check()
            HttpWireCodec.readResponse(input)
        }
        val keepAliveEmptyRedirect = head.status in setOf(301, 302, 303, 307, 308) &&
            head.headers.first("location") != null &&
            head.headers.first("content-length") == null &&
            !head.headers.containsKey("transfer-encoding") &&
            head.headers.first("connection")?.equals("close", ignoreCase = true) != true
        val body = if (HttpWireCodec.hasBody(method, head.status) && !keepAliveEmptyRedirect) {
            SocketDeadline(socket, RESPONSE_BODY_TIMEOUT_MS).use {
                it.check()
                HttpWireCodec.body(input, head.headers, budget, closeDelimited = true)
            }
        } else WireBody(budget)
        return RouterResponse(head.status, head.headers, body)
    }

    private companion object {
        const val IMPLICIT_CONNECT_TIMEOUT_MS = 5_000
        const val DEFAULT_CONNECT_TIMEOUT_MS = 10_000
        const val TLS_HANDSHAKE_TIMEOUT_MS = 10_000L
        const val WRITE_TIMEOUT_MS = 15_000L
        const val RESPONSE_HEAD_TIMEOUT_MS = 15_000L
        const val RESPONSE_BODY_TIMEOUT_MS = 30_000L

        val httpsRedirectLocation = Regex(
            """^https://(\[[^\]]+]|[^/:?#]+)(?::[0-9]{1,5})?(?:[/?#].*)?$""",
            RegexOption.IGNORE_CASE
        )

        val strippedUpstreamHeaders = setOf(
            "host", "cookie", "if-modified-since", "if-none-match", "upgrade-insecure-requests"
        )
    }
}
