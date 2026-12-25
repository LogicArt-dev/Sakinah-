package com.logicart.sakinah.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.logicart.sakinah.core.data.prefs.SettingsRepository
import com.logicart.sakinah.core.notifications.RamadanScheduler
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class RamadanSettingsViewModel @Inject constructor(
    private val settingsRepository: SettingsRepository,
    private val ramadanScheduler: RamadanScheduler
) : ViewModel() {

    val ramadanModeAuto: StateFlow<Boolean> = settingsRepository.ramadanModeAuto
        .stateIn(viewModelScope, SharingStarted.Eagerly, true)

    val ramadanManualForce: StateFlow<Boolean> = settingsRepository.ramadanManualForce
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    val ramadanIftarNotifEnabled: StateFlow<Boolean> = settingsRepository.ramadanIftarNotifEnabled
        .stateIn(viewModelScope, SharingStarted.Eagerly, true)

    val ramadanIftarCannonEnabled: StateFlow<Boolean> = settingsRepository.ramadanIftarCannonEnabled
        .stateIn(viewModelScope, SharingStarted.Eagerly, true)

    val ramadanImsakEnabled: StateFlow<Boolean> = settingsRepository.ramadanImsakEnabled
        .stateIn(viewModelScope, SharingStarted.Eagerly, true)

    val ramadanImsakMinutesBefore: StateFlow<Int> = settingsRepository.ramadanImsakMinutesBefore
        .stateIn(viewModelScope, SharingStarted.Eagerly, SettingsRepository.DEFAULT_RAMADAN_IMSAK_MINUTES)

    val ramadanQiyamEnabled: StateFlow<Boolean> = settingsRepository.ramadanQiyamEnabled
        .stateIn(viewModelScope, SharingStarted.Eagerly, true)

    val ramadanQiyamAfterIshaMinutes: StateFlow<Int> = settingsRepository.ramadanQiyamAfterIshaMinutes
        .stateIn(viewModelScope, SharingStarted.Eagerly, SettingsRepository.DEFAULT_RAMADAN_QIYAM_MINUTES)

    val hijriDayOffset: StateFlow<Int> = settingsRepository.hijriDayOffset
        .stateIn(viewModelScope, SharingStarted.Eagerly, 0)

    val showCalendarOnHome: StateFlow<Boolean> = settingsRepository.showCalendarOnHome
        .stateIn(viewModelScope, SharingStarted.Eagerly, true)

    val isRamadanActiveNow: StateFlow<Boolean> = combine(
        ramadanModeAuto,
        ramadanManualForce,
        hijriDayOffset
    ) { auto, manual, offset ->
        settingsRepository.isRamadanModeActive(auto = auto, manualForce = manual, hijriOffset = offset)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, false)

    fun setRamadanModeAuto(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setRamadanModeAuto(enabled)
            ramadanScheduler.rescheduleAll()
        }
    }

    fun setRamadanManualForce(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setRamadanManualForce(enabled)
            ramadanScheduler.rescheduleAll()
        }
    }

    fun setRamadanIftarNotifEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setRamadanIftarNotifEnabled(enabled)
            ramadanScheduler.rescheduleAll()
        }
    }

    fun setRamadanIftarCannonEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setRamadanIftarCannonEnabled(enabled)
            ramadanScheduler.rescheduleAll()
        }
    }

    fun setRamadanImsakEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setRamadanImsakEnabled(enabled)
            ramadanScheduler.rescheduleAll()
        }
    }

    fun setRamadanImsakMinutesBefore(minutes: Int) {
        viewModelScope.launch {
            settingsRepository.setRamadanImsakMinutesBefore(minutes)
            ramadanScheduler.rescheduleAll()
        }
    }

    fun setRamadanQiyamEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setRamadanQiyamEnabled(enabled)
            ramadanScheduler.rescheduleAll()
        }
    }

    fun setRamadanQiyamAfterIshaMinutes(minutes: Int) {
        viewModelScope.launch {
            settingsRepository.setRamadanQiyamAfterIshaMinutes(minutes)
            ramadanScheduler.rescheduleAll()
        }
    }

    fun setHijriDayOffset(offset: Int) {
        viewModelScope.launch {
            settingsRepository.setHijriDayOffset(offset)
            ramadanScheduler.rescheduleAll()
        }
    }

    fun setShowCalendarOnHome(show: Boolean) {
        viewModelScope.launch {
            settingsRepository.setShowCalendarOnHome(show)
        }
    }
}
