package com.alaa.legacyrouteropener.presentation.webview.view

import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.res.Configuration
import android.net.Uri
import android.provider.Browser
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.alaa.legacyrouteropener.domain.model.AppLanguage
import com.alaa.legacyrouteropener.presentation.components.BridgeIcons
import com.alaa.legacyrouteropener.presentation.webview.contract.RouterWebViewEffect
import com.alaa.legacyrouteropener.presentation.webview.contract.RouterWebViewIntent
import com.alaa.legacyrouteropener.presentation.webview.contract.RouterWebViewUiState
import com.alaa.legacyrouteropener.presentation.webview.view.components.HttpAuthDialog
import com.alaa.legacyrouteropener.presentation.webview.view.components.RouterWebViewHolder
import com.alaa.legacyrouteropener.presentation.webview.view.components.RouterWebViewHost
import com.alaa.legacyrouteropener.presentation.webview.viewmodel.RouterWebViewModel
import com.alaa.legacyrouteropener.ui.theme.LegacyRouterOpenerTheme
import com.alaa.legacyrouteropener.ui.theme.LocalBridgeColors

@Composable
internal fun RouterWebViewScreen(
    viewModel: RouterWebViewModel,
    msg: (AppLanguage, String) -> String,
    onClose: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val holder = remember { RouterWebViewHolder() }

    BackHandler(uiState.canGoBack) {
        viewModel.onIntent(RouterWebViewIntent.NavigateUpClicked)
    }

    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                RouterWebViewEffect.CloseSession -> {
                    holder.stopAndClear()
                    onClose()
                }
                RouterWebViewEffect.GoBackInWebView -> holder.webView?.goBack()
                RouterWebViewEffect.ReloadWebView -> holder.webView?.reload()
                is RouterWebViewEffect.OpenExternalBrowser -> {
                    try {
                        context.startActivity(
                            Intent(Intent.ACTION_VIEW, Uri.parse(effect.url))
                                .putExtra(Browser.EXTRA_CREATE_NEW_TAB, true)
                        )
                    } catch (_: ActivityNotFoundException) {
                        viewModel.onIntent(RouterWebViewIntent.BrowserUnavailable)
                    }
                }
                is RouterWebViewEffect.ProceedHttpAuth -> {
                    holder.proceedPendingAuth(effect.username, effect.password)
                }
                RouterWebViewEffect.CancelHttpAuth -> {
                    holder.cancelPendingAuth()
                }
            }
        }
    }

    LegacyRouterOpenerTheme(uiState.language) {
        RouterWebViewContent(
            state = uiState,
            msg = { key -> msg(uiState.language, key) },
            onIntent = { intent ->
                when (intent) {
                    is RouterWebViewIntent.OpenExternalClicked -> {
                        viewModel.onIntent(RouterWebViewIntent.OpenExternalClicked(holder.webView?.url))
                    }
                    else -> viewModel.onIntent(intent)
                }
            },
            webViewContent = { modifier ->
                if (uiState.isSessionValid) {
                    RouterWebViewHost(
                        sessionUrl = uiState.sessionUrl,
                        holder = holder,
                        onIntent = viewModel::onIntent,
                        modifier = modifier
                    )
                }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun RouterWebViewContent(
    state: RouterWebViewUiState,
    msg: (String) -> String,
    onIntent: (RouterWebViewIntent) -> Unit,
    webViewContent: @Composable (Modifier) -> Unit
) {
    val colors = LocalBridgeColors.current

    state.authSubtitle?.let { subtitle ->
        HttpAuthDialog(
            title = msg("auth_title"),
            subtitle = subtitle,
            usernameLabel = msg("auth_username"),
            passwordLabel = msg("auth_password"),
            confirmLabel = msg("auth_sign_in"),
            cancelLabel = msg("cancel"),
            onConfirm = { username, password ->
                onIntent(RouterWebViewIntent.HttpAuthSubmitted(username, password))
            },
            onDismiss = {
                onIntent(RouterWebViewIntent.HttpAuthCancelled)
            }
        )
    }

    Scaffold(
        containerColor = colors.background,
        contentWindowInsets = WindowInsets.systemBars.union(WindowInsets.displayCutout),
        topBar = {
            TopAppBar(
                title = { Text(msg("router_page"), style = MaterialTheme.typography.titleMedium) },
                navigationIcon = {
                    IconButton(onClick = { onIntent(RouterWebViewIntent.NavigateUpClicked) }) {
                        Icon(BridgeIcons.Back, msg("back_to_opener"))
                    }
                },
                actions = {
                    IconButton(onClick = { onIntent(RouterWebViewIntent.ReloadClicked) }) {
                        Icon(BridgeIcons.Refresh, msg("reload"))
                    }
                    IconButton(onClick = { onIntent(RouterWebViewIntent.OpenExternalClicked()) }) {
                        Icon(BridgeIcons.Open, msg("open_external"))
                    }
                },
                windowInsets = TopAppBarDefaults.windowInsets.union(
                    WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Top)
                ),
                colors = TopAppBarDefaults.topAppBarColors(containerColor = colors.card)
            )
        }
    ) { insets ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(insets)
                .consumeWindowInsets(insets)
                .imePadding()
        ) {
            if (state.progress < 100) {
                LinearProgressIndicator(
                    progress = { state.progress / 100f },
                    modifier = Modifier.fillMaxWidth()
                )
            }
            if (state.browserUnavailable) {
                Text(msg("browser_unavailable"), color = colors.error)
            }
            webViewContent(
                Modifier
                    .fillMaxWidth()
                    .weight(1f)
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun RouterWebViewLoadingPreview() {
    LegacyRouterOpenerTheme(AppLanguage.EN) {
        RouterWebViewContent(
            state = RouterWebViewUiState(
                sessionUrl = "http://preview.localhost:8080/",
                isSessionValid = true,
                activeTarget = "192.168.1.1",
                canGoBack = true,
                progress = 45
            ),
            msg = ::previewWebViewMessage,
            onIntent = {},
            webViewContent = { modifier -> Box(modifier) }
        )
    }
}

@Preview(showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun RouterWebViewAuthDialogPreview() {
    LegacyRouterOpenerTheme(AppLanguage.EN) {
        RouterWebViewContent(
            state = RouterWebViewUiState(
                sessionUrl = "http://preview.localhost:8080/",
                isSessionValid = true,
                activeTarget = "192.168.1.1",
                progress = 100,
                authSubtitle = "192.168.1.1 · Router Admin"
            ),
            msg = ::previewWebViewMessage,
            onIntent = {},
            webViewContent = { modifier -> Box(modifier) }
        )
    }
}

private fun previewWebViewMessage(key: String): String = when (key) {
    "router_page" -> "Router page"
    "back_to_opener" -> "Back to opener"
    "reload" -> "Reload"
    "open_external" -> "Open in external browser"
    "browser_unavailable" -> "No browser is available."
    "auth_title" -> "Sign in"
    "auth_username" -> "Username"
    "auth_password" -> "Password"
    "auth_sign_in" -> "Sign in"
    "cancel" -> "Cancel"
    else -> key
}
