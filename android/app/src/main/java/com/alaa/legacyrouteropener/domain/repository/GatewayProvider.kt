package com.alaa.legacyrouteropener.domain.repository

interface GatewayProvider {
    fun detectGatewayIp(): String?
}
