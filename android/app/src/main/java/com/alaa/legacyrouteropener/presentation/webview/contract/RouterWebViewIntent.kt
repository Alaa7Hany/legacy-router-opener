package com.alaa.legacyrouteropener.presentation.webview.contract

sealed interface RouterWebViewIntent {
    data class ProgressChanged(val progress: Int) : RouterWebViewIntent
    data class HistoryUpdated(val canGoBack: Boolean) : RouterWebViewIntent
    data object NavigateUpClicked : RouterWebViewIntent
    data object ReloadClicked : RouterWebViewIntent
    data class OpenExternalClicked(val currentUrl: String? = null) : RouterWebViewIntent
    data object BrowserUnavailable : RouterWebViewIntent
    data class HttpAuthRequested(val realm: String?) : RouterWebViewIntent
    data class HttpAuthSubmitted(val username: String, val password: String) : RouterWebViewIntent
    data object HttpAuthCancelled : RouterWebViewIntent
}
