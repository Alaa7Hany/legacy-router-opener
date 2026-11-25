package com.alaa.legacyrouteropener.data.proxy

import com.alaa.legacyrouteropener.data.network.http.Headers
import com.alaa.legacyrouteropener.data.network.http.RouterResponse
import com.alaa.legacyrouteropener.data.network.io.BudgetExceeded
import com.alaa.legacyrouteropener.data.network.io.MIB
import com.alaa.legacyrouteropener.data.network.io.MemoryBudget
import com.alaa.legacyrouteropener.data.network.io.WireBody
import java.io.Closeable

internal class StaticCache {
    private data class Asset(val headers: Headers, val payload: ByteArray, val reservation: Closeable)
    private val entries = LinkedHashMap<String, Asset>(16, .75f, true)
    private var size = 0

    @Synchronized
    fun get(path: String, budget: MemoryBudget): RouterResponse? {
        val asset = entries[path] ?: return null
        val body = WireBody(budget)
        try {
            body.write(asset.payload)
            return RouterResponse(200, asset.headers, body)
        } catch (_: BudgetExceeded) {
            body.close()
            return null
        }
    }

    @Synchronized
    fun put(path: String, headers: Headers, body: WireBody, budget: MemoryBudget) {
        val byteSize = body.size
        val reservation = try {
            budget.reserve(byteSize)
        } catch (_: BudgetExceeded) {
            return
        }
        try {
            val payload = ByteArray(byteSize)
            body.inputStream().use { input ->
                var offset = 0
                while (offset < payload.size) {
                    val read = input.read(payload, offset, payload.size - offset)
                    if (read < 0) break
                    offset += read
                }
                if (offset != payload.size) {
                    reservation.close()
                    return
                }
            }
            entries.remove(path)?.let { existing ->
                size -= existing.payload.size
                existing.reservation.close()
            }
            while (entries.size >= 128 || size + byteSize > 8 * MIB) {
                val first = entries.entries.iterator()
                val evicted = first.next().value
                size -= evicted.payload.size
                evicted.reservation.close()
                first.remove()
            }
            entries[path] = Asset(headers, payload, reservation)
            size += byteSize
        } catch (failure: Throwable) {
            reservation.close()
            throw failure
        }
    }

    @Synchronized
    fun clear() {
        entries.values.forEach { it.reservation.close() }
        entries.clear()
        size = 0
    }
}
