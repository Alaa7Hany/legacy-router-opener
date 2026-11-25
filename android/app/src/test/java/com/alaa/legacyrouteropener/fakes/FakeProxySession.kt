package com.alaa.legacyrouteropener.fakes

import com.alaa.legacyrouteropener.domain.model.Endpoint
import com.alaa.legacyrouteropener.domain.model.HardwarePreset
import com.alaa.legacyrouteropener.domain.session.ProxySession

class FakeProxySession(
    override val endpoint: Endpoint,
    override val preset: HardwarePreset,
    override val url: String,
    val emitLog: (String) -> Unit = {},
    val cookies: List<Pair<String, String>> = listOf("sid" to "/")
) : ProxySession {
    var started = false
    var closed = false

    override fun start() {
        started = true
    }

    override fun retiredCookies() = cookies

    override fun close() {
        closed = true
    }
}
