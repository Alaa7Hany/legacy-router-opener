package com.alaa.legacyrouteropener.data.network.io

import java.io.Closeable

internal const val MIB = 1024 * 1024

internal class MemoryBudget(private val limit: Int = 64 * MIB) {
    var used: Int = 0
        @Synchronized get
        private set

    @Synchronized
    fun reserve(size: Int): Closeable {
        if (size > limit - used) throw BudgetExceeded()
        used += size
        return object : Closeable {
            private var released = false

            override fun close() = synchronized(this@MemoryBudget) {
                if (!released) {
                    used -= size
                    released = true
                }
            }
        }
    }
}
