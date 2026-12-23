package com.logicart.sakinah.main

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.logicart.sakinah.core.data.prefs.SettingsRepository
import com.logicart.sakinah.core.design.ThemeMode
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

@HiltViewModel
class MainViewModel @Inject constructor(
    settingsRepository: SettingsRepository
) : ViewModel() {

    val themeMode: StateFlow<ThemeMode> = settingsRepository.themeMode
        .stateIn(viewModelScope, SharingStarted.Eagerly, ThemeMode.ART)

    // Null until DataStore emits its first value so returning users never flash Onboarding.
    val onboardingCompleted: StateFlow<Boolean?> = settingsRepository.onboardingCompleted
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    // Null until DataStore emits its first value so locked users never flash Home.
    val biometricEnabled: StateFlow<Boolean?> = settingsRepository.biometricEnabled
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)
}
