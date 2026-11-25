package com.alaa.legacyrouteropener.presentation.webview

import android.os.Bundle
import android.webkit.WebView
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.alaa.legacyrouteropener.BuildConfig
import com.alaa.legacyrouteropener.LegacyRouterApplication
import com.alaa.legacyrouteropener.presentation.webview.view.RouterWebViewScreen
import com.alaa.legacyrouteropener.presentation.webview.viewmodel.RouterWebViewModel

class WebViewActivity : ComponentActivity() {
    private val container get() = (application as LegacyRouterApplication).container
    private val sessionUrl by lazy(LazyThreadSafetyMode.NONE) {
        intent.getStringExtra(URL).orEmpty()
    }
    private val viewModel: RouterWebViewModel by viewModels {
        container.routerWebViewModelFactory(sessionUrl)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        WebView.setWebContentsDebuggingEnabled(BuildConfig.DEBUG)
        setContent {
            RouterWebViewScreen(
                viewModel = viewModel,
                msg = container.messages::get,
                onClose = ::finish
            )
        }
    }

    companion object {
        const val URL = "URL"
    }
}
