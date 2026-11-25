package com.alaa.legacyrouteropener

import com.alaa.legacyrouteropener.domain.model.AppLanguage
import com.alaa.legacyrouteropener.fakes.createTestProxyController
import com.alaa.legacyrouteropener.presentation.webview.contract.RouterWebViewEffect
import com.alaa.legacyrouteropener.presentation.webview.contract.RouterWebViewIntent
import com.alaa.legacyrouteropener.presentation.webview.viewmodel.RouterWebViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class RouterWebViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Test fun mismatchedOrBlankSessionUrlImmediatelyCloses() = runTest(mainDispatcherRule.dispatcher) {
        val controller = createTestProxyController()
        val blankVm = RouterWebViewModel("", controller)
        assertFalse(blankVm.uiState.value.isSessionValid)
        assertEquals(RouterWebViewEffect.CloseSession, blankVm.effects.first())

        controller.open()
        val staleVm = RouterWebViewModel("http://stale.localhost:8080/", controller)
        assertFalse(staleVm.uiState.value.isSessionValid)
        assertEquals(RouterWebViewEffect.CloseSession, staleVm.effects.first())
    }

    @Test fun controllerStopClosesSessionAndLanguageUpdatesUiState() = runTest(mainDispatcherRule.dispatcher) {
        val controller = createTestProxyController()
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
    }

    @Test fun openExternalValidatesSameOriginAndFallsBackToSessionUrl() = runTest(mainDispatcherRule.dispatcher) {
        val controller = createTestProxyController()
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
    }

    @Test fun navigateUpAndHttpAuthFlowEmitExpectedEffects() = runTest(mainDispatcherRule.dispatcher) {
        val controller = createTestProxyController()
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
    }
}
