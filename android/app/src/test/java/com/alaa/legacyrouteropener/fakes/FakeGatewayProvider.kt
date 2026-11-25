package com.alaa.legacyrouteropener.fakes

import com.alaa.legacyrouteropener.domain.repository.GatewayProvider

class FakeGatewayProvider(var gateway: String? = "192.168.1.1") : GatewayProvider {
    override fun detectGatewayIp() = gateway
}
