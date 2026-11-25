package com.alaa.legacyrouteropener.presentation.webview.contract

import androidx.compose.runtime.Immutable
import com.alaa.legacyrouteropener.domain.model.AppLanguage

@Immutable
data class RouterWebViewUiState(
    val sessionUrl: String,
    val isSessionValid: Boolean = false,
    val activeTarget: String = "",
    val language: AppLanguage = AppLanguage.EN,
    val canGoBack: Boolean = false,
    val progress: Int = 0,
    val browserUnavailable: Boolean = false,
    val authSubtitle: String? = null
)
