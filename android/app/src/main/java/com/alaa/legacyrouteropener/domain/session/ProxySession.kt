package com.alaa.legacyrouteropener.domain.session

import com.alaa.legacyrouteropener.domain.model.Endpoint
import com.alaa.legacyrouteropener.domain.model.HardwarePreset
import java.io.Closeable

interface ProxySession : Closeable {
    val endpoint: Endpoint
    val preset: HardwarePreset
    val url: String
    fun start()
    fun retiredCookies(): List<Pair<String, String>>
}
