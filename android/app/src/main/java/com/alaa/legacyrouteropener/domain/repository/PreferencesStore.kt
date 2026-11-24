package com.alaa.legacyrouteropener.domain.repository

import com.alaa.legacyrouteropener.domain.model.AppLanguage

interface PreferencesStore {
    fun loadTarget(): String?
    fun saveTarget(target: String, presetId: String)
    fun loadPresetId(): String?
    fun loadLanguage(): AppLanguage?
    fun saveLanguage(language: AppLanguage)
}
