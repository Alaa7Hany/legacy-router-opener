package com.alaa.legacyrouteropener.domain.service

interface ProxyServiceController {
    fun start(target: String)
    fun stop()
}
