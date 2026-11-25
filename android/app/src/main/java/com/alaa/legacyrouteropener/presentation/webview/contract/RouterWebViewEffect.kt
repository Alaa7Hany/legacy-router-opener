package com.alaa.legacyrouteropener.presentation.webview.contract

sealed interface RouterWebViewEffect {
    data object CloseSession : RouterWebViewEffect
    data object GoBackInWebView : RouterWebViewEffect
    data object ReloadWebView : RouterWebViewEffect
    data class OpenExternalBrowser(val url: String) : RouterWebViewEffect
    data class ProceedHttpAuth(val username: String, val password: String) : RouterWebViewEffect
    data object CancelHttpAuth : RouterWebViewEffect
}
