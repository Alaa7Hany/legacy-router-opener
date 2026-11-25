package com.alaa.legacyrouteropener

import com.alaa.legacyrouteropener.domain.model.AppLanguage
import com.alaa.legacyrouteropener.domain.model.BannerMessage
import com.alaa.legacyrouteropener.domain.model.Endpoint
import com.alaa.legacyrouteropener.domain.model.HardwarePreset
import com.alaa.legacyrouteropener.domain.model.TlsInfo
import com.alaa.legacyrouteropener.domain.repository.GatewayProvider
import com.alaa.legacyrouteropener.domain.repository.PreferencesStore
import com.alaa.legacyrouteropener.domain.service.ProxyServiceController
import com.alaa.legacyrouteropener.domain.session.ProxyController
import com.alaa.legacyrouteropener.domain.session.ProxySession
import com.alaa.legacyrouteropener.domain.session.ProxySessionFactory
import com.alaa.legacyrouteropener.domain.session.SessionCookieCleaner
import com.alaa.legacyrouteropener.presentation.home.contract.HomeEffect
import com.alaa.legacyrouteropener.presentation.home.contract.HomeIntent
import com.alaa.legacyrouteropener.presentation.home.viewmodel.HomeViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModelTest {
    private class FakePrefs : PreferencesStore {
        var target: String? = null
        var presetId: String? = null
        var language: AppLanguage? = null
        override fun loadTarget() = target
        override fun saveTarget(target: String, presetId: String) {
            this.target = target
            this.presetId = presetId
        }
        override fun loadPresetId() = presetId
        override fun loadLanguage() = language
        override fun saveLanguage(language: AppLanguage) { this.language = language }
    }

    private class FakeSession(
        override val endpoint: Endpoint,
        override val preset: HardwarePreset,
        override val url: String
    ) : ProxySession {
        override fun start() {}
        override fun retiredCookies() = emptyList<Pair<String, String>>()
        override fun close() {}
    }

    private fun createController(gateway: String? = "192.168.1.1"): ProxyController {
        val factory = object : ProxySessionFactory {
            override fun create(
                endpoint: Endpoint,
                preset: HardwarePreset,
                language: () -> AppLanguage,
                telemetry: (TlsInfo) -> Unit,
                log: (String) -> Unit
            ): ProxySession = FakeSession(endpoint, preset, "http://session1.localhost:8080/")
        }
        return ProxyController(
            preferences = FakePrefs(),
            gatewayProvider = object : GatewayProvider { override fun detectGatewayIp() = gateway },
            serviceController = object : ProxyServiceController {
                override fun start(target: String) {}
                override fun stop() {}
            },
            cookieCleaner = object : SessionCookieCleaner {
                override fun clear(url: String, cookies: List<Pair<String, String>>) {}
            },
            sessionFactory = factory,
            defaultLanguage = AppLanguage.EN
        )
    }

    @Test fun inAppLaunchRequestsNotificationPermissionOnceAndContinuesSession() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        Dispatchers.setMain(dispatcher)
        try {
            val controller = createController()
            val viewModel = HomeViewModel(controller, dispatcher)

            val firstEffect = async { viewModel.effects.first() }
            viewModel.onIntent(HomeIntent.OpenRouterClicked(external = false, notificationPermissionMissing = true))
            advanceUntilIdle()
            assertEquals(HomeEffect.RequestNotificationPermission, firstEffect.await())
            assertNull(controller.state.value.activeUrl)

            val secondEffect = async { viewModel.effects.first() }
            viewModel.onIntent(HomeIntent.NotificationPermissionResult)
            advanceUntilIdle()
            assertEquals(HomeEffect.OpenInAppWebView("http://session1.localhost:8080/"), secondEffect.await())

            val thirdEffect = async { viewModel.effects.first() }
            viewModel.onIntent(HomeIntent.OpenRouterClicked(external = false, notificationPermissionMissing = true))
            advanceUntilIdle()
            assertEquals(HomeEffect.OpenInAppWebView("http://session1.localhost:8080/"), thirdEffect.await())
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test fun externalLaunchRequestsNotificationPermissionAndOpensNewTab() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        Dispatchers.setMain(dispatcher)
        try {
            val viewModel = HomeViewModel(createController(), dispatcher)

            val permissionEffect = async { viewModel.effects.first() }
            viewModel.onIntent(HomeIntent.OpenRouterClicked(external = true, notificationPermissionMissing = true))
            advanceUntilIdle()
            assertEquals(HomeEffect.RequestNotificationPermission, permissionEffect.await())

            val browserEffect = async { viewModel.effects.first() }
            viewModel.onIntent(HomeIntent.NotificationPermissionResult)
            advanceUntilIdle()
            assertEquals(
                HomeEffect.OpenExternalBrowser("http://session1.localhost:8080/", createNewTab = true),
                browserEffect.await()
            )
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test fun browserUnavailableBannerClearsAcrossEditingAndProxyActions() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        Dispatchers.setMain(dispatcher)
        try {
            val viewModel = HomeViewModel(createController(gateway = "192.168.0.1"), dispatcher)
            viewModel.onIntent(HomeIntent.RefreshGateway)
            advanceUntilIdle()

            viewModel.onIntent(HomeIntent.BrowserUnavailable)
            advanceUntilIdle()
            assertEquals(BannerMessage.BROWSER_UNAVAILABLE, viewModel.uiState.value.displayedBanner)

            viewModel.onIntent(HomeIntent.UpdateRouterIp("10.0.0.1"))
            advanceUntilIdle()
            assertNull(viewModel.uiState.value.displayedBanner)

            viewModel.onIntent(HomeIntent.BrowserUnavailable)
            advanceUntilIdle()
            viewModel.onIntent(HomeIntent.ChoosePreset(HardwarePreset.IDRAC))
            advanceUntilIdle()
            assertNull(viewModel.uiState.value.displayedBanner)

            viewModel.onIntent(HomeIntent.BrowserUnavailable)
            advanceUntilIdle()
            viewModel.onIntent(HomeIntent.UseDetectedGateway)
            advanceUntilIdle()
            assertEquals(BannerMessage.DETECTED_SAVED, viewModel.uiState.value.displayedBanner)

            viewModel.onIntent(HomeIntent.BrowserUnavailable)
            advanceUntilIdle()
            viewModel.onIntent(HomeIntent.ApplyChanges)
            advanceUntilIdle()
            assertEquals(BannerMessage.CHANGES_SAVED, viewModel.uiState.value.displayedBanner)

            viewModel.onIntent(HomeIntent.BrowserUnavailable)
            advanceUntilIdle()
            viewModel.onIntent(HomeIntent.ResetLogin)
            advanceUntilIdle()
            assertEquals(BannerMessage.LOGIN_FIXED, viewModel.uiState.value.displayedBanner)

            viewModel.onIntent(HomeIntent.BrowserUnavailable)
            advanceUntilIdle()
            viewModel.onIntent(HomeIntent.StopProxy)
            advanceUntilIdle()
            assertNull(viewModel.uiState.value.displayedBanner)
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test fun languageAndExternalFooterLinkUpdateStateAndEmitEffect() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        Dispatchers.setMain(dispatcher)
        try {
            val viewModel = HomeViewModel(createController(), dispatcher)
            viewModel.onIntent(HomeIntent.ChooseLanguage(AppLanguage.AR))
            advanceUntilIdle()
            assertEquals(AppLanguage.AR, viewModel.uiState.value.proxy.language)

            val linkEffect = async { viewModel.effects.first() }
            viewModel.onIntent(HomeIntent.OpenExternalLinkClicked("https://3laa.me/legacy-router-opener/"))
            advanceUntilIdle()
            assertEquals(
                HomeEffect.OpenExternalBrowser("https://3laa.me/legacy-router-opener/", createNewTab = false),
                linkEffect.await()
            )
        } finally {
            Dispatchers.resetMain()
        }
    }
}
