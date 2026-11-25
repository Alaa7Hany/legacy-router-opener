package com.alaa.legacyrouteropener.presentation.home.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alaa.legacyrouteropener.domain.model.BannerMessage
import com.alaa.legacyrouteropener.domain.session.ProxyController
import com.alaa.legacyrouteropener.presentation.home.contract.HomeEffect
import com.alaa.legacyrouteropener.presentation.home.contract.HomeIntent
import com.alaa.legacyrouteropener.presentation.home.contract.HomeUiState
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class HomeViewModel(
    private val controller: ProxyController,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) : ViewModel() {
    private data class LocalUiState(
        val isOpening: Boolean = false,
        val uiBannerOverride: BannerMessage? = null
    )

    private val localState = MutableStateFlow(LocalUiState())
    private val effectChannel = Channel<HomeEffect>(Channel.BUFFERED)
    private var notificationPrompted = false
    private var pendingExternalLaunch: Boolean? = null

    val uiState: StateFlow<HomeUiState> = combine(controller.state, localState) { proxy, local ->
        HomeUiState(
            proxy = proxy,
            isOpening = local.isOpening,
            uiBannerOverride = local.uiBannerOverride
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = HomeUiState(proxy = controller.state.value)
    )

    val logs: StateFlow<List<String>> = controller.logs
    val effects: Flow<HomeEffect> = effectChannel.receiveAsFlow()

    fun onIntent(intent: HomeIntent) {
        when (intent) {
            HomeIntent.RefreshGateway -> viewModelScope.launch(ioDispatcher) {
                controller.refreshGateway()
            }
            is HomeIntent.UpdateRouterIp -> {
                clearBannerOverride()
                controller.changeAddress(intent.ip)
            }
            is HomeIntent.ChoosePreset -> {
                clearBannerOverride()
                controller.choosePreset(intent.preset)
            }
            is HomeIntent.ChooseLanguage -> controller.chooseLanguage(intent.language)
            HomeIntent.UseDetectedGateway -> {
                clearBannerOverride()
                controller.useDetected()
            }
            HomeIntent.ApplyChanges -> {
                clearBannerOverride()
                viewModelScope.launch(ioDispatcher) { controller.applyChanges() }
            }
            HomeIntent.ResetLogin -> {
                clearBannerOverride()
                viewModelScope.launch(ioDispatcher) { controller.resetLogin() }
            }
            HomeIntent.StopProxy -> {
                clearBannerOverride()
                viewModelScope.launch(ioDispatcher) { controller.stop() }
            }
            HomeIntent.ClearLogs -> controller.clearLogs()
            is HomeIntent.OpenRouterClicked -> handleOpenRouter(intent)
            HomeIntent.NotificationPermissionResult -> {
                val external = pendingExternalLaunch ?: return
                pendingExternalLaunch = null
                launchRouterSession(external)
            }
            is HomeIntent.OpenExternalLinkClicked -> {
                effectChannel.trySend(HomeEffect.OpenExternalBrowser(intent.url, createNewTab = false))
            }
            HomeIntent.BrowserUnavailable -> {
                localState.update { it.copy(uiBannerOverride = BannerMessage.BROWSER_UNAVAILABLE) }
            }
        }
    }

    private fun handleOpenRouter(intent: HomeIntent.OpenRouterClicked) {
        if (localState.value.isOpening) return
        clearBannerOverride()
        if (intent.notificationPermissionMissing && !notificationPrompted) {
            notificationPrompted = true
            pendingExternalLaunch = intent.external
            effectChannel.trySend(HomeEffect.RequestNotificationPermission)
            return
        }
        launchRouterSession(intent.external)
    }

    private fun launchRouterSession(external: Boolean) {
        if (localState.value.isOpening) return
        localState.update { it.copy(isOpening = true, uiBannerOverride = null) }
        viewModelScope.launch(ioDispatcher) {
            try {
                val url = controller.open() ?: return@launch
                val effect = if (external) {
                    HomeEffect.OpenExternalBrowser(url, createNewTab = true)
                } else {
                    HomeEffect.OpenInAppWebView(url)
                }
                effectChannel.send(effect)
            } finally {
                localState.update { it.copy(isOpening = false) }
            }
        }
    }

    private fun clearBannerOverride() {
        localState.update { if (it.uiBannerOverride == null) it else it.copy(uiBannerOverride = null) }
    }
}
