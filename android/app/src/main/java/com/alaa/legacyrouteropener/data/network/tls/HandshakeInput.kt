package com.alaa.legacyrouteropener.data.network.tls

import java.io.FilterInputStream
import java.io.InputStream

internal class HandshakeInput(stream: InputStream) : FilterInputStream(stream) {
    private val prefix = ByteArray(16)
    private var size = 0

    override fun read(): Int = super.read().also { if (it >= 0 && size < prefix.size) prefix[size++] = it.toByte() }

    override fun read(bytes: ByteArray, offset: Int, length: Int): Int =
        super.read(bytes, offset, length).also { count ->
            if (count > 0 && size < prefix.size) {
                val copied = minOf(count, prefix.size - size)
                bytes.copyInto(prefix, size, offset, offset + copied)
                size += copied
            }
        }

    fun isPlaintext(): Boolean {
        val text = String(prefix, 0, size, Charsets.US_ASCII).lowercase()
        return text.startsWith("http/") || text.startsWith("<html") || text.startsWith("<!doc")
    }
}
