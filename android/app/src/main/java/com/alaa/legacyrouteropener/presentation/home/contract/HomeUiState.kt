package com.alaa.legacyrouteropener.presentation.home.contract

import androidx.compose.runtime.Immutable
import com.alaa.legacyrouteropener.domain.model.BannerMessage
import com.alaa.legacyrouteropener.domain.model.ProxyState

@Immutable
data class HomeUiState(
    val proxy: ProxyState = ProxyState(),
    val isOpening: Boolean = false,
    val uiBannerOverride: BannerMessage? = null
) {
    val displayedBanner: BannerMessage?
        get() = uiBannerOverride ?: proxy.banner
}
