package com.alaa.legacyrouteropener.domain.model

enum class HardwarePreset(val id: String) {
    AUTO("auto"),
    HUAWEI_ZTE("huawei-zte"),
    IDRAC("idrac"),
    ILO("ilo"),
    APC("apc"),
    CISCO_HP("cisco-hp"),
    PRINTER_NAS("printer-nas");

    companion object {
        fun find(id: String?): HardwarePreset = entries.firstOrNull { it.id == id } ?: AUTO
    }
}
