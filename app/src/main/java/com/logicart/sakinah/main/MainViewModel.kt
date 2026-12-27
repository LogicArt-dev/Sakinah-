package com.logicart.sakinah.main

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.logicart.sakinah.core.data.prefs.SettingsRepository
import com.logicart.sakinah.core.design.ThemeMode
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class AppLaunchGate {
    LOADING,
    INTRO,
    ONBOARDING,
    MAIN
}

object AppLaunchGateResolver {
    /**
     * Resolves the single initial launch destination once at startup.
     * Existing users (onboardingCompleted == true) always skip Intro.
     */
    fun resolveInitial(
        onboardingCompleted: Boolean,
        introCompleted: Boolean
    ): AppLaunchGate = when {
        onboardingCompleted -> AppLaunchGate.MAIN
        !introCompleted -> AppLaunchGate.INTRO
        else -> AppLaunchGate.ONBOARDING
    }
}

@HiltViewModel
class MainViewModel @Inject constructor(
    private val settingsRepository: SettingsRepository
) : ViewModel() {

    val themeMode: StateFlow<ThemeMode> = settingsRepository.themeMode
        .stateIn(viewModelScope, SharingStarted.Eagerly, ThemeMode.ART)

    // Null until DataStore emits its first value so returning users never flash Onboarding.
    val onboardingCompleted: StateFlow<Boolean?> = settingsRepository.onboardingCompleted
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    // Null until DataStore emits its first value so locked users never flash Home.
    val biometricEnabled: StateFlow<Boolean?> = settingsRepository.biometricEnabled
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val appLanguage: StateFlow<String> = settingsRepository.language
        .stateIn(viewModelScope, SharingStarted.Eagerly, "SYSTEM")

    // Decided ONCE at launch so writing INTRO_COMPLETED while Intro is visible
    // never auto-dismisses the screen before the user taps Continue/Skip.
    private val _launchGate = MutableStateFlow(AppLaunchGate.LOADING)
    val launchGate: StateFlow<AppLaunchGate> = _launchGate.asStateFlow()

    init {
        viewModelScope.launch {
            val onboardingDone = settingsRepository.onboardingCompleted.first()
            val introDone = settingsRepository.isIntroCompleted()

            if (onboardingDone && !introDone) {
                // Silent migration for existing users: never show Intro.
                settingsRepository.setIntroCompleted(true)
            }

            _launchGate.value = AppLaunchGateResolver.resolveInitial(
                onboardingCompleted = onboardingDone,
                introCompleted = introDone
            )
        }

        viewModelScope.launch {
            settingsRepository.onboardingCompleted.collect { done ->
                if (done && _launchGate.value == AppLaunchGate.ONBOARDING) {
                    _launchGate.value = AppLaunchGate.MAIN
                }
            }
        }
    }

    /**
     * Persists intro completion for future launches without dismissing IntroScreen.
     */
    fun markIntroCompleted() {
        viewModelScope.launch {
            settingsRepository.setIntroCompleted(true)
        }
    }

    /**
     * Callback-driven transition from IntroScreen -> OnboardingScreen.
     */
    fun onIntroFinished() {
        viewModelScope.launch {
            settingsRepository.setIntroCompleted(true)
        }
        if (_launchGate.value == AppLaunchGate.INTRO) {
            _launchGate.value = AppLaunchGate.ONBOARDING
        }
    }
}
