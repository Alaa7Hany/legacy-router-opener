package com.alaa.legacyrouteropener.fakes

import com.alaa.legacyrouteropener.domain.model.AppLanguage
import com.alaa.legacyrouteropener.domain.repository.GatewayProvider
import com.alaa.legacyrouteropener.domain.repository.PreferencesStore
import com.alaa.legacyrouteropener.domain.service.ProxyServiceController
import com.alaa.legacyrouteropener.domain.session.ProxyController
import com.alaa.legacyrouteropener.domain.session.ProxySessionFactory
import com.alaa.legacyrouteropener.domain.session.SessionCookieCleaner

fun createTestProxyController(
    preferences: PreferencesStore = FakePreferencesStore(),
    gatewayProvider: GatewayProvider = FakeGatewayProvider(),
    serviceController: ProxyServiceController = FakeProxyServiceController(),
    cookieCleaner: SessionCookieCleaner = FakeSessionCookieCleaner(),
    sessionFactory: ProxySessionFactory = FakeProxySessionFactory(),
    defaultLanguage: AppLanguage = AppLanguage.EN
): ProxyController = ProxyController(
    preferences = preferences,
    gatewayProvider = gatewayProvider,
    serviceController = serviceController,
    cookieCleaner = cookieCleaner,
    sessionFactory = sessionFactory,
    defaultLanguage = defaultLanguage
)
