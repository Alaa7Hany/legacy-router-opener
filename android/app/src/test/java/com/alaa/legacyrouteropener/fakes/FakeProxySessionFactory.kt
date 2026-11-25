package com.alaa.legacyrouteropener.fakes

import com.alaa.legacyrouteropener.domain.model.AppLanguage
import com.alaa.legacyrouteropener.domain.model.Endpoint
import com.alaa.legacyrouteropener.domain.model.HardwarePreset
import com.alaa.legacyrouteropener.domain.model.TlsInfo
import com.alaa.legacyrouteropener.domain.session.ProxySession
import com.alaa.legacyrouteropener.domain.session.ProxySessionFactory

class FakeProxySessionFactory(var shouldFail: Boolean = false) : ProxySessionFactory {
    val created = mutableListOf<FakeProxySession>()

    override fun create(
        endpoint: Endpoint,
        preset: HardwarePreset,
        language: () -> AppLanguage,
        telemetry: (TlsInfo) -> Unit,
        log: (String) -> Unit
    ): ProxySession? {
        if (shouldFail) return null
        val index = created.size + 1
        return FakeProxySession(endpoint, preset, "http://session$index.localhost:8080/", log).also {
            created += it
        }
    }
}
