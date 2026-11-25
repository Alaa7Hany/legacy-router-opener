package com.alaa.legacyrouteropener.presentation.webview.view.components

import android.webkit.WebView
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.alaa.legacyrouteropener.presentation.webview.contract.RouterWebViewIntent

@Composable
internal fun RouterWebViewHost(
    sessionUrl: String,
    holder: RouterWebViewHolder,
    onIntent: (RouterWebViewIntent) -> Unit,
    modifier: Modifier = Modifier
) {
    AndroidView(
        modifier = modifier,
        factory = { context ->
            WebView(context).also { view ->
                RouterWebViewConfigurer.configure(
                    webView = view,
                    sessionUrl = sessionUrl,
                    holder = holder,
                    onProgressChanged = { onIntent(RouterWebViewIntent.ProgressChanged(it)) },
                    onHistoryUpdated = { onIntent(RouterWebViewIntent.HistoryUpdated(it)) },
                    onHttpAuthRequested = { onIntent(RouterWebViewIntent.HttpAuthRequested(it)) }
                )
            }
        },
        onRelease = { view ->
            holder.cancelPendingAuth()
            view.stopLoading()
            view.clearHistory()
            view.clearFormData()
            view.destroy()
            holder.detach(view)
        }
    )

    LifecycleResumeEffect(holder) {
        holder.webView?.onResume()
        onPauseOrDispose {
            holder.webView?.onPause()
        }
    }
}
