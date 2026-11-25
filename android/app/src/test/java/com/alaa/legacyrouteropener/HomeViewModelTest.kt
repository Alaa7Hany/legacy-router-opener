package com.alaa.legacyrouteropener

import com.alaa.legacyrouteropener.domain.model.AppLanguage
import com.alaa.legacyrouteropener.domain.model.BannerMessage
import com.alaa.legacyrouteropener.domain.model.HardwarePreset
import com.alaa.legacyrouteropener.fakes.FakeGatewayProvider
import com.alaa.legacyrouteropener.fakes.createTestProxyController
import com.alaa.legacyrouteropener.presentation.home.contract.HomeEffect
import com.alaa.legacyrouteropener.presentation.home.contract.HomeIntent
import com.alaa.legacyrouteropener.presentation.home.viewmodel.HomeViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Test fun inAppLaunchRequestsNotificationPermissionOnceAndContinuesSession() = runTest(mainDispatcherRule.dispatcher) {
        val controller = createTestProxyController()
        val viewModel = HomeViewModel(controller, mainDispatcherRule.dispatcher)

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
    }

    @Test fun externalLaunchRequestsNotificationPermissionAndOpensNewTab() = runTest(mainDispatcherRule.dispatcher) {
        val viewModel = HomeViewModel(createTestProxyController(), mainDispatcherRule.dispatcher)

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
    }

    @Test fun browserUnavailableBannerClearsAcrossEditingAndProxyActions() = runTest(mainDispatcherRule.dispatcher) {
        val controller = createTestProxyController(gatewayProvider = FakeGatewayProvider("192.168.0.1"))
        val viewModel = HomeViewModel(controller, mainDispatcherRule.dispatcher)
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
    }

    @Test fun languageAndExternalFooterLinkUpdateStateAndEmitEffect() = runTest(mainDispatcherRule.dispatcher) {
        val viewModel = HomeViewModel(createTestProxyController(), mainDispatcherRule.dispatcher)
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
    }
}
