package com.alaa.legacyrouteropener.di

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.alaa.legacyrouteropener.data.i18n.BridgeMessages
import com.alaa.legacyrouteropener.data.network.gateway.AndroidGatewayProvider
import com.alaa.legacyrouteropener.data.proxy.DefaultProxySessionFactory
import com.alaa.legacyrouteropener.data.repository.SharedPreferencesStore
import com.alaa.legacyrouteropener.domain.model.AppLanguage
import com.alaa.legacyrouteropener.domain.session.ProxyController
import com.alaa.legacyrouteropener.platform.AndroidProxyServiceController
import com.alaa.legacyrouteropener.platform.WebViewCookieCleaner
import com.alaa.legacyrouteropener.presentation.home.viewmodel.HomeViewModel
import com.alaa.legacyrouteropener.presentation.webview.viewmodel.RouterWebViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    val applicationScope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    val messages = BridgeMessages(appContext)

    val controller = ProxyController(
        preferences = SharedPreferencesStore(appContext),
        gatewayProvider = AndroidGatewayProvider(appContext),
        serviceController = AndroidProxyServiceController(appContext),
        cookieCleaner = WebViewCookieCleaner(),
        sessionFactory = DefaultProxySessionFactory(
            message = { language, key -> messages[language, key] }
        ),
        defaultLanguage = AppLanguage.fromLocaleLanguage(appContext.resources.configuration.locales[0].language)
    )

    val homeViewModelFactory: ViewModelProvider.Factory = object : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            require(modelClass == HomeViewModel::class.java) { "Unknown ViewModel class: ${modelClass.name}" }
            return HomeViewModel(controller) as T
        }
    }

    fun routerWebViewModelFactory(sessionUrl: String): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            require(modelClass == RouterWebViewModel::class.java) { "Unknown ViewModel class: ${modelClass.name}" }
            return RouterWebViewModel(sessionUrl, controller) as T
        }
    }
}
