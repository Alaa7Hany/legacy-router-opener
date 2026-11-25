package com.alaa.legacyrouteropener.presentation.webview.view.components

import android.webkit.HttpAuthHandler
import android.webkit.WebView

internal class RouterWebViewHolder {
    var webView: WebView? = null
        private set
    private var pendingAuthHandler: HttpAuthHandler? = null

    fun attach(view: WebView) {
        webView = view
    }

    fun detach(view: WebView) {
        cancelPendingAuth()
        if (webView === view) webView = null
    }

    fun replacePendingAuth(handler: HttpAuthHandler) {
        pendingAuthHandler?.cancel()
        pendingAuthHandler = handler
    }

    fun proceedPendingAuth(username: String, password: String) {
        val handler = pendingAuthHandler
        pendingAuthHandler = null
        handler?.proceed(username, password)
    }

    fun cancelPendingAuth() {
        val handler = pendingAuthHandler
        pendingAuthHandler = null
        handler?.cancel()
    }

    fun stopAndClear() {
        cancelPendingAuth()
        webView?.apply {
            stopLoading()
            clearHistory()
            clearFormData()
        }
    }
}
