package com.alaa.legacyrouteropener.presentation.home.contract

sealed interface HomeEffect {
    data object RequestNotificationPermission : HomeEffect
    data class OpenInAppWebView(val url: String) : HomeEffect
    data class OpenExternalBrowser(val url: String, val createNewTab: Boolean = false) : HomeEffect
}
