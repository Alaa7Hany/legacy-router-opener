package com.alaa.legacyrouteropener

import com.alaa.legacyrouteropener.domain.model.AppLanguage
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
import com.alaa.legacyrouteropener.presentation.webview.contract.RouterWebViewEffect
import com.alaa.legacyrouteropener.presentation.webview.contract.RouterWebViewIntent
import com.alaa.legacyrouteropener.presentation.webview.viewmodel.RouterWebViewModel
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
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class RouterWebViewModelTest {
    private fun createController(): ProxyController {
        val prefs = object : PreferencesStore {
            override fun loadTarget(): String? = null
            override fun saveTarget(target: String, presetId: String) {}
            override fun loadPresetId(): String? = null
            override fun loadLanguage(): AppLanguage? = null
            override fun saveLanguage(language: AppLanguage) {}
        }
        val factory = object : ProxySessionFactory {
            override fun create(
                endpoint: Endpoint,
                preset: HardwarePreset,
                language: () -> AppLanguage,
                telemetry: (TlsInfo) -> Unit,
                log: (String) -> Unit
            ): ProxySession = object : ProxySession {
                override val endpoint = endpoint
                override val preset = preset
                override val url = "http://session1.localhost:8080/"
                override fun start() {}
                override fun retiredCookies() = emptyList<Pair<String, String>>()
                override fun close() {}
            }
        }
        return ProxyController(
            preferences = prefs,
            gatewayProvider = object : GatewayProvider { override fun detectGatewayIp() = "192.168.1.1" },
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

    @Test fun mismatchedOrBlankSessionUrlImmediatelyCloses() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        Dispatchers.setMain(dispatcher)
        try {
            val controller = createController()
            val blankVm = RouterWebViewModel("", controller)
            assertFalse(blankVm.uiState.value.isSessionValid)
            assertEquals(RouterWebViewEffect.CloseSession, blankVm.effects.first())

            controller.open()
            val staleVm = RouterWebViewModel("http://stale.localhost:8080/", controller)
            assertFalse(staleVm.uiState.value.isSessionValid)
            assertEquals(RouterWebViewEffect.CloseSession, staleVm.effects.first())
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test fun controllerStopClosesSessionAndLanguageUpdatesUiState() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        Dispatchers.setMain(dispatcher)
        try {
            val controller = createController()
            val sessionUrl = checkNotNull(controller.open())
            val viewModel = RouterWebViewModel(sessionUrl, controller)
            advanceUntilIdle()
            assertTrue(viewModel.uiState.value.isSessionValid)
            assertEquals("192.168.1.1", viewModel.uiState.value.activeTarget)
            assertEquals(AppLanguage.EN, viewModel.uiState.value.language)

            controller.chooseLanguage(AppLanguage.AR)
            advanceUntilIdle()
            assertEquals(AppLanguage.AR, viewModel.uiState.value.language)

            val closeEffect = async { viewModel.effects.first() }
            controller.stop()
            advanceUntilIdle()
            assertFalse(viewModel.uiState.value.isSessionValid)
            assertEquals(RouterWebViewEffect.CloseSession, closeEffect.await())
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test fun openExternalValidatesSameOriginAndFallsBackToSessionUrl() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        Dispatchers.setMain(dispatcher)
        try {
            val controller = createController()
            val sessionUrl = checkNotNull(controller.open())
            val viewModel = RouterWebViewModel(sessionUrl, controller)

            val sameOrigin = async { viewModel.effects.first() }
            viewModel.onIntent(RouterWebViewIntent.OpenExternalClicked("http://session1.localhost:8080/html/status.asp"))
            advanceUntilIdle()
            assertEquals(
                RouterWebViewEffect.OpenExternalBrowser("http://session1.localhost:8080/html/status.asp"),
                sameOrigin.await()
            )

            val foreignHost = async { viewModel.effects.first() }
            viewModel.onIntent(RouterWebViewIntent.OpenExternalClicked("https://evil.example/login"))
            advanceUntilIdle()
            assertEquals(RouterWebViewEffect.OpenExternalBrowser(sessionUrl), foreignHost.await())

            val foreignPort = async { viewModel.effects.first() }
            viewModel.onIntent(RouterWebViewIntent.OpenExternalClicked("http://session1.localhost:9090/"))
            advanceUntilIdle()
            assertEquals(RouterWebViewEffect.OpenExternalBrowser(sessionUrl), foreignPort.await())

            viewModel.onIntent(RouterWebViewIntent.BrowserUnavailable)
            assertTrue(viewModel.uiState.value.browserUnavailable)
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test fun navigateUpAndHttpAuthFlowEmitExpectedEffects() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        Dispatchers.setMain(dispatcher)
        try {
            val controller = createController()
            val sessionUrl = checkNotNull(controller.open())
            val viewModel = RouterWebViewModel(sessionUrl, controller)

            val closeEffect = async { viewModel.effects.first() }
            viewModel.onIntent(RouterWebViewIntent.NavigateUpClicked)
            advanceUntilIdle()
            assertEquals(RouterWebViewEffect.CloseSession, closeEffect.await())

            viewModel.onIntent(RouterWebViewIntent.HistoryUpdated(true))
            val backEffect = async { viewModel.effects.first() }
            viewModel.onIntent(RouterWebViewIntent.NavigateUpClicked)
            advanceUntilIdle()
            assertEquals(RouterWebViewEffect.GoBackInWebView, backEffect.await())

            viewModel.onIntent(RouterWebViewIntent.HttpAuthRequested("Router Admin"))
            assertEquals("192.168.1.1 · Router Admin", viewModel.uiState.value.authSubtitle)

            val proceedEffect = async { viewModel.effects.first() }
            viewModel.onIntent(RouterWebViewIntent.HttpAuthSubmitted("admin", "pass"))
            advanceUntilIdle()
            assertNull(viewModel.uiState.value.authSubtitle)
            assertEquals(RouterWebViewEffect.ProceedHttpAuth("admin", "pass"), proceedEffect.await())

            viewModel.onIntent(RouterWebViewIntent.HttpAuthRequested(null))
            assertEquals("192.168.1.1", viewModel.uiState.value.authSubtitle)

            val cancelEffect = async { viewModel.effects.first() }
            viewModel.onIntent(RouterWebViewIntent.HttpAuthCancelled)
            advanceUntilIdle()
            assertNull(viewModel.uiState.value.authSubtitle)
            assertEquals(RouterWebViewEffect.CancelHttpAuth, cancelEffect.await())
        } finally {
            Dispatchers.resetMain()
        }
    }
}
