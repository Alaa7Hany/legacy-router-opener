package com.alaa.legacyrouteropener.data.proxy

import com.alaa.legacyrouteropener.data.network.io.SocketRegistry
import com.alaa.legacyrouteropener.domain.model.Endpoint
import com.alaa.legacyrouteropener.domain.model.HardwarePreset
import com.alaa.legacyrouteropener.domain.session.ProxySession

internal class LiveProxySession(
    override val endpoint: Endpoint,
    override val preset: HardwarePreset,
    override val url: String,
    private val listener: LocalHttpServer,
    private val sockets: SocketRegistry,
    private val proxy: ProxyServer
) : ProxySession {
    override fun start() {
        listener.start(proxy::serve)
    }

    override fun retiredCookies(): List<Pair<String, String>> = proxy.retiredCookies()

    override fun close() {
        sockets.close()
        listener.close()
        proxy.close()
    }
}
