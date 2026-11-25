package com.alaa.legacyrouteropener.fakes

import com.alaa.legacyrouteropener.domain.model.AppLanguage
import com.alaa.legacyrouteropener.domain.repository.PreferencesStore

class FakePreferencesStore(
    var target: String? = null,
    var presetId: String? = null,
    var language: AppLanguage? = null
) : PreferencesStore {
    override fun loadTarget() = target

    override fun saveTarget(target: String, presetId: String) {
        this.target = target
        this.presetId = presetId
    }

    override fun loadPresetId() = presetId

    override fun loadLanguage() = language

    override fun saveLanguage(language: AppLanguage) {
        this.language = language
    }
}
