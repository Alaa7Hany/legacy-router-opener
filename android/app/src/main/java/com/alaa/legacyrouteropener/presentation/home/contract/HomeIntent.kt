package com.alaa.legacyrouteropener.presentation.home.contract

import com.alaa.legacyrouteropener.domain.model.AppLanguage
import com.alaa.legacyrouteropener.domain.model.HardwarePreset

sealed interface HomeIntent {
    data object RefreshGateway : HomeIntent
    data class UpdateRouterIp(val ip: String) : HomeIntent
    data class ChoosePreset(val preset: HardwarePreset) : HomeIntent
    data class ChooseLanguage(val language: AppLanguage) : HomeIntent
    data object UseDetectedGateway : HomeIntent
    data object ApplyChanges : HomeIntent
    data object ResetLogin : HomeIntent
    data object StopProxy : HomeIntent
    data object ClearLogs : HomeIntent
    data class OpenRouterClicked(
        val external: Boolean,
        val notificationPermissionMissing: Boolean = false
    ) : HomeIntent
    data object NotificationPermissionResult : HomeIntent
    data class OpenExternalLinkClicked(val url: String) : HomeIntent
    data object BrowserUnavailable : HomeIntent
}
