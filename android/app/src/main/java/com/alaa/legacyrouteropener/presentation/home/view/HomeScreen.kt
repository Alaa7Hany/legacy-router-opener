package com.alaa.legacyrouteropener.presentation.home.view

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.net.Uri
import android.os.Build
import android.provider.Browser
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.alaa.legacyrouteropener.domain.model.AppLanguage
import com.alaa.legacyrouteropener.domain.model.BannerMessage
import com.alaa.legacyrouteropener.domain.model.ProxyState
import com.alaa.legacyrouteropener.domain.model.TlsInfo
import com.alaa.legacyrouteropener.presentation.components.BridgeFooter
import com.alaa.legacyrouteropener.presentation.components.BridgeLink
import com.alaa.legacyrouteropener.presentation.components.DisclosureRow
import com.alaa.legacyrouteropener.presentation.components.HelpButton
import com.alaa.legacyrouteropener.presentation.components.InlineNote
import com.alaa.legacyrouteropener.presentation.components.bidiIsolate
import com.alaa.legacyrouteropener.presentation.home.contract.HomeEffect
import com.alaa.legacyrouteropener.presentation.home.contract.HomeIntent
import com.alaa.legacyrouteropener.presentation.home.contract.HomeUiState
import com.alaa.legacyrouteropener.presentation.home.view.components.ConnectionDetailsSection
import com.alaa.legacyrouteropener.presentation.home.view.components.DeviceSettingsSection
import com.alaa.legacyrouteropener.presentation.home.view.components.OpenerHeader
import com.alaa.legacyrouteropener.presentation.home.viewmodel.HomeViewModel
import com.alaa.legacyrouteropener.presentation.webview.WebViewActivity
import com.alaa.legacyrouteropener.ui.theme.LegacyRouterOpenerTheme
import com.alaa.legacyrouteropener.ui.theme.LocalBridgeColors

@Composable
internal fun HomeScreen(
    viewModel: HomeViewModel,
    msg: (AppLanguage, String) -> String
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val logsState = viewModel.logs.collectAsStateWithLifecycle()
    val context = LocalContext.current

    LifecycleResumeEffect(Unit) {
        viewModel.onIntent(HomeIntent.RefreshGateway)
        onPauseOrDispose { }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        viewModel.onIntent(HomeIntent.NotificationPermissionResult)
    }

    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                HomeEffect.RequestNotificationPermission -> {
                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
                is HomeEffect.OpenInAppWebView -> {
                    context.startActivity(
                        Intent(context, WebViewActivity::class.java).putExtra(WebViewActivity.URL, effect.url)
                    )
                }
                is HomeEffect.OpenExternalBrowser -> {
                    try {
                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(effect.url)).apply {
                            if (effect.createNewTab) putExtra(Browser.EXTRA_CREATE_NEW_TAB, true)
                        }
                        context.startActivity(intent)
                    } catch (_: ActivityNotFoundException) {
                        viewModel.onIntent(HomeIntent.BrowserUnavailable)
                    }
                }
            }
        }
    }

    LegacyRouterOpenerTheme(uiState.proxy.language) {
        HomeContent(
            state = uiState,
            logsProvider = { logsState.value },
            msg = { key -> msg(uiState.proxy.language, key) },
            onIntent = { intent ->
                when (intent) {
                    is HomeIntent.OpenRouterClicked -> {
                        val permissionMissing = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                            ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.POST_NOTIFICATIONS
                            ) != PackageManager.PERMISSION_GRANTED
                        viewModel.onIntent(intent.copy(notificationPermissionMissing = permissionMissing))
                    }
                    else -> viewModel.onIntent(intent)
                }
            }
        )
    }
}

@Composable
internal fun HomeContent(
    state: HomeUiState,
    logsProvider: () -> List<String>,
    msg: (String) -> String,
    onIntent: (HomeIntent) -> Unit
) {
    val proxy = state.proxy
    val colors = LocalBridgeColors.current
    val addressFocus = remember { FocusRequester() }
    var deviceExpanded by rememberSaveable { mutableStateOf(false) }
    var detailsExpanded by rememberSaveable { mutableStateOf(false) }
    var loginHelp by rememberSaveable { mutableStateOf(false) }
    var addressHelp by rememberSaveable { mutableStateOf(false) }
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl

    LaunchedEffect(proxy.validationError) {
        if (proxy.validationError != null) {
            deviceExpanded = true
            withFrameNanos { }
            addressFocus.requestFocus()
        }
    }

    Scaffold(
        containerColor = colors.background,
        contentWindowInsets = WindowInsets.systemBars.union(WindowInsets.displayCutout)
    ) { insets ->
        BoxWithConstraints(
            Modifier
                .fillMaxSize()
                .padding(insets)
                .consumeWindowInsets(insets)
                .imePadding()
        ) {
            val viewport = maxHeight
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .heightIn(min = viewport)
                    .padding(horizontal = 16.dp, vertical = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Surface(
                    modifier = Modifier
                        .widthIn(max = 420.dp)
                        .fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = colors.card,
                    border = BorderStroke(1.dp, colors.border),
                    shadowElevation = 1.dp
                ) {
                    Column(Modifier.padding(24.dp)) {
                        OpenerHeader(proxy.language, msg) { language ->
                            onIntent(HomeIntent.ChooseLanguage(language))
                        }
                        Text(
                            msg("device_address") + " " + bidiIsolate(proxy.activeTarget ?: proxy.routerIp),
                            color = colors.muted,
                            fontSize = 14.sp
                        )
                        Spacer(Modifier.height(20.dp))
                        Button(
                            onClick = { onIntent(HomeIntent.OpenRouterClicked(external = false)) },
                            enabled = !state.isOpening,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 50.dp),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(msg("open_router"), fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                            Spacer(Modifier.width(8.dp))
                            Text(if (rtl) "↖" else "↗", fontSize = 17.sp)
                        }
                        Row(Modifier.align(Alignment.CenterHorizontally)) {
                            BridgeLink(msg("open_external"), enabled = !state.isOpening) {
                                onIntent(HomeIntent.OpenRouterClicked(external = true))
                            }
                        }
                        Row(
                            Modifier.align(Alignment.CenterHorizontally),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            BridgeLink(msg("fix_login")) { onIntent(HomeIntent.ResetLogin) }
                            HelpButton(msg("login_help_label")) { loginHelp = !loginHelp }
                        }
                        if (loginHelp) InlineNote(msg("login_help"))
                        val banner = state.displayedBanner
                        if (banner != null) {
                            InlineNote(msg(banner.messageKey), if (banner.isError) colors.error else colors.success)
                        }
                        HorizontalDivider(color = colors.border)
                        DisclosureRow(msg("change_device"), deviceExpanded, msg) {
                            deviceExpanded = !deviceExpanded
                        }
                        if (deviceExpanded) {
                            DeviceSettingsSection(
                                state = proxy,
                                addressFocus = addressFocus,
                                addressHelp = addressHelp,
                                onToggleAddressHelp = { addressHelp = !addressHelp },
                                msg = msg,
                                onIntent = onIntent
                            )
                        }
                        HorizontalDivider(color = colors.border)
                        DisclosureRow(msg("connection_details"), detailsExpanded, msg) {
                            detailsExpanded = !detailsExpanded
                        }
                        if (detailsExpanded) {
                            ConnectionDetailsSection(
                                tlsInfo = proxy.tlsInfo,
                                logsProvider = logsProvider,
                                msg = msg,
                                onClear = { onIntent(HomeIntent.ClearLogs) }
                            )
                        }
                        if (proxy.isRunning) {
                            HorizontalDivider(color = colors.border)
                            Column(
                                Modifier
                                    .fillMaxWidth()
                                    .padding(top = 12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(msg("proxy_active"), color = colors.muted, fontSize = 13.sp)
                                BridgeLink(msg("stop_proxy")) { onIntent(HomeIntent.StopProxy) }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                BridgeFooter(
                    msg = msg,
                    onOpenUrl = { url -> onIntent(HomeIntent.OpenExternalLinkClicked(url)) }
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun HomeContentIdlePreview() {
    val state = HomeUiState(
        proxy = ProxyState(
            routerIp = "192.168.1.1",
            detectedGateway = "192.168.1.1"
        )
    )
    LegacyRouterOpenerTheme(AppLanguage.EN) {
        HomeContent(
            state = state,
            logsProvider = { emptyList() },
            msg = { key -> previewHomeMessage(AppLanguage.EN, key) },
            onIntent = {}
        )
    }
}

@Preview(showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun HomeContentRunningDarkRtlPreview() {
    val state = HomeUiState(
        proxy = ProxyState(
            routerIp = "192.168.1.1",
            detectedGateway = "192.168.1.1",
            language = AppLanguage.AR,
            activeUrl = "http://preview.localhost:8080/",
            activeTarget = "192.168.1.1",
            tlsInfo = TlsInfo(
                target = "192.168.1.1",
                protocol = "TLSv1.0",
                cipherSuite = "TLS_RSA_WITH_RC4_128_SHA",
                peerSubject = "CN=Router"
            ),
            banner = BannerMessage.CHANGES_SAVED
        )
    )
    val sampleLogs = listOf(
        "[PROXY] 192.168.1.1",
        "[GET] /",
        "[200] /"
    )
    LegacyRouterOpenerTheme(AppLanguage.AR) {
        HomeContent(
            state = state,
            logsProvider = { sampleLogs },
            msg = { key -> previewHomeMessage(AppLanguage.AR, key) },
            onIntent = {}
        )
    }
}

private fun previewHomeMessage(language: AppLanguage, key: String): String = when (language) {
    AppLanguage.EN -> when (key) {
        "app_title" -> "Legacy Router Opener"
        "language_label" -> "Language"
        "device_address" -> "Device address"
        "open_router" -> "Open router page"
        "open_external" -> "Open in external browser"
        "fix_login" -> "Fix stuck login"
        "login_help_label" -> "What does fixing a stuck login do?"
        "change_device" -> "Change device"
        "connection_details" -> "Connection details"
        "proxy_active" -> "Local proxy is active."
        "stop_proxy" -> "Stop local proxy"
        "footer_website" -> "Website"
        "footer_source" -> "GitHub"
        else -> key
    }
    AppLanguage.AR -> when (key) {
        "app_title" -> "فاتح صفحة الراوتر"
        "language_label" -> "اللغة"
        "device_address" -> "عنوان الجهاز"
        "open_router" -> "فتح صفحة الراوتر"
        "open_external" -> "فتح في المتصفح الخارجي"
        "fix_login" -> "حل مشكلة تسجيل الدخول"
        "login_help_label" -> "ماذا يفعل خيار حل مشكلة تسجيل الدخول؟"
        "changes_saved" -> "تم حفظ التغييرات."
        "change_device" -> "تغيير الجهاز"
        "connection_details" -> "تفاصيل الاتصال"
        "proxy_active" -> "الوكيل المحلي يعمل."
        "stop_proxy" -> "إيقاف الوكيل المحلي"
        "footer_website" -> "الموقع"
        "footer_source" -> "GitHub"
        else -> key
    }
}
