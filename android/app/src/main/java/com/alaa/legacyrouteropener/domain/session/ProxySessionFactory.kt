package com.alaa.legacyrouteropener.domain.session

import com.alaa.legacyrouteropener.domain.model.AppLanguage
import com.alaa.legacyrouteropener.domain.model.Endpoint
import com.alaa.legacyrouteropener.domain.model.HardwarePreset
import com.alaa.legacyrouteropener.domain.model.TlsInfo

interface ProxySessionFactory {
    fun create(
        endpoint: Endpoint,
        preset: HardwarePreset,
        language: () -> AppLanguage,
        telemetry: (TlsInfo) -> Unit,
        log: (String) -> Unit
    ): ProxySession?
}
