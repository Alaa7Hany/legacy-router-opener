package com.alaa.legacyrouteropener

import android.app.Application
import com.alaa.legacyrouteropener.di.AppContainer
import kotlinx.coroutines.launch

class LegacyRouterApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        container.applicationScope.launch {
            container.controller.refreshGateway()
        }
    }
}
