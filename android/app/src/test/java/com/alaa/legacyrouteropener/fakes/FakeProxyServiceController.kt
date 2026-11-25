package com.alaa.legacyrouteropener.fakes

import com.alaa.legacyrouteropener.domain.service.ProxyServiceController

class FakeProxyServiceController : ProxyServiceController {
    val started = mutableListOf<String>()
    var stops = 0

    override fun start(target: String) {
        started += target
    }

    override fun stop() {
        stops++
    }
}
