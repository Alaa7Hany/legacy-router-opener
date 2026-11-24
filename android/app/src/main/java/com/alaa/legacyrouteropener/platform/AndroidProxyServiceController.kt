package com.alaa.legacyrouteropener.platform

import android.content.Context
import com.alaa.legacyrouteropener.domain.service.ProxyServiceController

internal class AndroidProxyServiceController(context: Context) : ProxyServiceController {
    private val appContext = context.applicationContext

    override fun start(target: String) = ProxyForegroundService.start(appContext, target)

    override fun stop() = ProxyForegroundService.stop(appContext)
}
