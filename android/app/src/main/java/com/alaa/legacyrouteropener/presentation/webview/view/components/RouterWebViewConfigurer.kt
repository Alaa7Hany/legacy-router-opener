package com.alaa.legacyrouteropener.presentation.webview.view.components

import android.annotation.SuppressLint
import android.graphics.Color
import android.net.Uri
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.HttpAuthHandler
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import java.io.ByteArrayInputStream

internal object RouterWebViewConfigurer {
    @SuppressLint("SetJavaScriptEnabled")
    fun configure(
        webView: WebView,
        sessionUrl: String,
        holder: RouterWebViewHolder,
        onProgressChanged: (Int) -> Unit,
        onHistoryUpdated: (Boolean) -> Unit,
        onHttpAuthRequested: (String?) -> Unit
    ) {
        val origin = Uri.parse(sessionUrl)
        webView.apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            // Legacy router HTML frequently omits body backgrounds while styling text dark.
            setBackgroundColor(Color.WHITE)
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.useWideViewPort = true
            settings.loadWithOverviewMode = true
            settings.builtInZoomControls = true
            settings.displayZoomControls = false
            settings.allowFileAccess = false
            settings.allowContentAccess = false
            settings.mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
            settings.setSupportMultipleWindows(false)
            val cookieManager = CookieManager.getInstance()
            cookieManager.setAcceptCookie(true)
            cookieManager.setAcceptThirdPartyCookies(this, false)
            webChromeClient = object : WebChromeClient() {
                override fun onProgressChanged(view: WebView, newProgress: Int) {
                    onProgressChanged(newProgress)
                }
            }
            webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                    val uri = request.url
                    return !(isOrigin(uri, origin) || uri.scheme == "javascript" || uri.toString() == "about:blank")
                }

                override fun shouldInterceptRequest(view: WebView, request: WebResourceRequest): WebResourceResponse? {
                    val uri = request.url
                    if (isOrigin(uri, origin) || uri.scheme in setOf("data", "blob") || uri.toString() == "about:blank") {
                        return null
                    }
                    return WebResourceResponse(
                        "text/plain",
                        "utf-8",
                        403,
                        "Forbidden",
                        emptyMap(),
                        ByteArrayInputStream(ByteArray(0))
                    )
                }

                override fun onReceivedHttpAuthRequest(
                    view: WebView,
                    handler: HttpAuthHandler,
                    host: String,
                    realm: String?
                ) {
                    if (!host.equals(origin.host, ignoreCase = true)) {
                        handler.cancel()
                        return
                    }
                    holder.replacePendingAuth(handler)
                    onHttpAuthRequested(realm)
                }

                override fun doUpdateVisitedHistory(view: WebView, url: String?, isReload: Boolean) {
                    onHistoryUpdated(view.canGoBack())
                }
            }
            holder.attach(this)
            loadUrl(sessionUrl)
        }
    }

    private fun isOrigin(uri: Uri, origin: Uri): Boolean =
        uri.scheme == origin.scheme && uri.host == origin.host && uri.port == origin.port
}
