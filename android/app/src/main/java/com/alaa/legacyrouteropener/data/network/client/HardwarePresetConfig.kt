package com.alaa.legacyrouteropener.data.network.client

import com.alaa.legacyrouteropener.domain.model.HardwarePreset

internal data class HardwarePresetConfig(
    val sockets: Int,
    val seedCookies: Map<String, String>,
    val rewriteSingleLabelHost: Boolean,
    val preferLegacyTls: Boolean
)

private val huaweiSeedCookies = mapOf(
    "FirstMenu" to "Admin_0",
    "SecondMenu" to "Admin_0_0",
    "ThirdMenu" to "Admin_0_0_0",
    "Language" to "en"
)

internal fun HardwarePreset.toConfig(): HardwarePresetConfig = when (this) {
    HardwarePreset.AUTO -> HardwarePresetConfig(
        sockets = 4,
        seedCookies = huaweiSeedCookies,
        rewriteSingleLabelHost = true,
        preferLegacyTls = false
    )
    HardwarePreset.HUAWEI_ZTE -> HardwarePresetConfig(
        sockets = 4,
        seedCookies = huaweiSeedCookies,
        rewriteSingleLabelHost = false,
        preferLegacyTls = true
    )
    HardwarePreset.IDRAC -> HardwarePresetConfig(
        sockets = 4,
        seedCookies = emptyMap(),
        rewriteSingleLabelHost = true,
        preferLegacyTls = true
    )
    HardwarePreset.ILO -> HardwarePresetConfig(
        sockets = 2,
        seedCookies = emptyMap(),
        rewriteSingleLabelHost = true,
        preferLegacyTls = true
    )
    HardwarePreset.APC -> HardwarePresetConfig(
        sockets = 2,
        seedCookies = emptyMap(),
        rewriteSingleLabelHost = true,
        preferLegacyTls = true
    )
    HardwarePreset.CISCO_HP -> HardwarePresetConfig(
        sockets = 4,
        seedCookies = emptyMap(),
        rewriteSingleLabelHost = true,
        preferLegacyTls = true
    )
    HardwarePreset.PRINTER_NAS -> HardwarePresetConfig(
        sockets = 4,
        seedCookies = emptyMap(),
        rewriteSingleLabelHost = true,
        preferLegacyTls = false
    )
}
