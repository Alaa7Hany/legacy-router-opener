package com.alaa.legacyrouteropener.data.network.io

import java.io.Closeable
import java.io.IOException
import java.net.Socket

internal class SocketRegistry : Closeable {
    private val sockets = mutableSetOf<Socket>()
    @Volatile var closed = false
        private set

    @Synchronized
    fun <T : Socket> track(socket: T): T {
        if (closed) {
            socket.close()
            throw IOException("Session closed")
        }
        sockets.add(socket)
        return socket
    }

    @Synchronized
    fun forget(socket: Socket) {
        sockets.remove(socket)
    }

    override fun close() {
        val pending = synchronized(this) {
            closed = true
            sockets.toList().also { sockets.clear() }
        }
        pending.forEach { runCatching { it.close() } }
    }
}
