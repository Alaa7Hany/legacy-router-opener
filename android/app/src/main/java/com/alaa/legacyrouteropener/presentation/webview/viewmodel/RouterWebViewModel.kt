package com.alaa.legacyrouteropener.presentation.webview.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alaa.legacyrouteropener.domain.session.ProxyController
import com.alaa.legacyrouteropener.presentation.webview.contract.RouterWebViewEffect
import com.alaa.legacyrouteropener.presentation.webview.contract.RouterWebViewIntent
import com.alaa.legacyrouteropener.presentation.webview.contract.RouterWebViewUiState
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.net.URI

class RouterWebViewModel(
    private val sessionUrl: String,
    private val controller: ProxyController
) : ViewModel() {
    private val originUri: URI? = runCatching { URI(sessionUrl) }.getOrNull()
    private val effectChannel = Channel<RouterWebViewEffect>(Channel.BUFFERED)
    val effects: Flow<RouterWebViewEffect> = effectChannel.receiveAsFlow()

    private val initialProxy = controller.state.value
    private val initialValid = sessionUrl.isNotBlank() && initialProxy.activeUrl == sessionUrl
    private val mutableUiState = MutableStateFlow(
        RouterWebViewUiState(
            sessionUrl = sessionUrl,
            isSessionValid = initialValid,
            activeTarget = initialProxy.activeTarget ?: originUri?.host.orEmpty(),
            language = initialProxy.language
        )
    )
    val uiState: StateFlow<RouterWebViewUiState> = mutableUiState.asStateFlow()

    init {
        if (!initialValid) {
            effectChannel.trySend(RouterWebViewEffect.CloseSession)
        } else {
            viewModelScope.launch {
                controller.state.collect { proxy ->
                    if (proxy.activeUrl != sessionUrl) {
                        mutableUiState.update { it.copy(isSessionValid = false) }
                        effectChannel.send(RouterWebViewEffect.CloseSession)
                        cancel()
                    } else {
                        mutableUiState.update { state ->
                            state.copy(
                                activeTarget = proxy.activeTarget ?: originUri?.host.orEmpty(),
                                language = proxy.language
                            )
                        }
                    }
                }
            }
        }
    }

    fun onIntent(intent: RouterWebViewIntent) {
        when (intent) {
            is RouterWebViewIntent.ProgressChanged -> {
                mutableUiState.update { it.copy(progress = intent.progress) }
            }
            is RouterWebViewIntent.HistoryUpdated -> {
                mutableUiState.update { it.copy(canGoBack = intent.canGoBack) }
            }
            RouterWebViewIntent.NavigateUpClicked -> {
                val effect = if (mutableUiState.value.canGoBack) {
                    RouterWebViewEffect.GoBackInWebView
                } else {
                    RouterWebViewEffect.CloseSession
                }
                effectChannel.trySend(effect)
            }
            RouterWebViewIntent.ReloadClicked -> {
                effectChannel.trySend(RouterWebViewEffect.ReloadWebView)
            }
            is RouterWebViewIntent.OpenExternalClicked -> {
                effectChannel.trySend(RouterWebViewEffect.OpenExternalBrowser(resolveExternalUrl(intent.currentUrl)))
            }
            RouterWebViewIntent.BrowserUnavailable -> {
                mutableUiState.update { it.copy(browserUnavailable = true) }
            }
            is RouterWebViewIntent.HttpAuthRequested -> {
                val subtitle = listOfNotNull(
                    mutableUiState.value.activeTarget.takeIf { it.isNotBlank() },
                    intent.realm?.takeIf { it.isNotBlank() }
                ).joinToString(" · ")
                mutableUiState.update { it.copy(authSubtitle = subtitle) }
            }
            is RouterWebViewIntent.HttpAuthSubmitted -> {
                mutableUiState.update { it.copy(authSubtitle = null) }
                effectChannel.trySend(RouterWebViewEffect.ProceedHttpAuth(intent.username, intent.password))
            }
            RouterWebViewIntent.HttpAuthCancelled -> {
                mutableUiState.update { it.copy(authSubtitle = null) }
                effectChannel.trySend(RouterWebViewEffect.CancelHttpAuth)
            }
        }
    }

    private fun resolveExternalUrl(currentUrl: String?): String {
        val origin = originUri ?: return sessionUrl
        val candidate = currentUrl?.let { runCatching { URI(it) }.getOrNull() } ?: return sessionUrl
        val sameOrigin = candidate.scheme.equals(origin.scheme, ignoreCase = true) &&
            candidate.host != null &&
            candidate.host.equals(origin.host, ignoreCase = true) &&
            candidate.port == origin.port
        return if (sameOrigin) candidate.toString() else sessionUrl
    }
}
