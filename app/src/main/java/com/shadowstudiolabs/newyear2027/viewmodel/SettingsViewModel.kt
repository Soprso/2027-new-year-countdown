package com.shadowstudiolabs.newyear2027.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.shadowstudiolabs.newyear2027.ads.ConsentManager
import com.shadowstudiolabs.newyear2027.data.local.SettingsDataStore
import com.shadowstudiolabs.newyear2027.data.model.AppSettings
import com.shadowstudiolabs.newyear2027.domain.AppTheme
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel(
    private val settingsDataStore: SettingsDataStore,
    consentManager: ConsentManager
) : ViewModel() {

    val settings: StateFlow<AppSettings> = settingsDataStore.settings
        .stateIn(viewModelScope, SharingStarted.Eagerly, AppSettings())

    val privacyOptionsRequired: StateFlow<Boolean> = consentManager.privacyOptionsRequired

    fun setMusicEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsDataStore.setMusicEnabled(enabled) }
    }

    fun setTheme(theme: AppTheme) {
        viewModelScope.launch { settingsDataStore.setTheme(theme) }
    }
}
