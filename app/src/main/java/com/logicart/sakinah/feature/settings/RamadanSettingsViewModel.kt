package com.logicart.sakinah.feature.settings

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.logicart.sakinah.core.audio.RadioAssetScanner
import com.logicart.sakinah.core.audio.ReminderAudioService
import com.logicart.sakinah.core.audio.ShortAudioPlayer
import com.logicart.sakinah.core.data.prefs.EidAdhaTakbeerFrequency
import com.logicart.sakinah.core.data.prefs.RadioSettings
import com.logicart.sakinah.core.data.prefs.SettingsRepository
import com.logicart.sakinah.core.notifications.EidTakbeerScheduler
import com.logicart.sakinah.core.notifications.RamadanScheduler
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class RamadanSettingsViewModel @Inject constructor(
    @ApplicationContext private val appContext: Context,
    private val settingsRepository: SettingsRepository,
    private val ramadanScheduler: RamadanScheduler,
    private val eidTakbeerScheduler: EidTakbeerScheduler
) : ViewModel() {

    val ramadanModeAuto: StateFlow<Boolean> = settingsRepository.ramadanModeAuto
        .stateIn(viewModelScope, SharingStarted.Eagerly, true)

    val ramadanManualForce: StateFlow<Boolean> = settingsRepository.ramadanManualForce
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    val ramadanIftarNotifEnabled: StateFlow<Boolean> = settingsRepository.ramadanIftarNotifEnabled
        .stateIn(viewModelScope, SharingStarted.Eagerly, true)

    val ramadanIftarCannonEnabled: StateFlow<Boolean> = settingsRepository.ramadanIftarCannonEnabled
        .stateIn(viewModelScope, SharingStarted.Eagerly, true)

    val ramadanIftarDuaEnabled: StateFlow<Boolean> = settingsRepository.ramadanIftarDuaEnabled
        .stateIn(viewModelScope, SharingStarted.Eagerly, true)

    val ramadanImsakEnabled: StateFlow<Boolean> = settingsRepository.ramadanImsakEnabled
        .stateIn(viewModelScope, SharingStarted.Eagerly, true)

    val ramadanImsakMinutesBefore: StateFlow<Int> = settingsRepository.ramadanImsakMinutesBefore
        .stateIn(viewModelScope, SharingStarted.Eagerly, SettingsRepository.DEFAULT_RAMADAN_IMSAK_MINUTES)

    val ramadanQiyamEnabled: StateFlow<Boolean> = settingsRepository.ramadanQiyamEnabled
        .stateIn(viewModelScope, SharingStarted.Eagerly, true)

    val ramadanQiyamAfterIshaMinutes: StateFlow<Int> = settingsRepository.ramadanQiyamAfterIshaMinutes
        .stateIn(viewModelScope, SharingStarted.Eagerly, SettingsRepository.DEFAULT_RAMADAN_QIYAM_MINUTES)

    val ramadanQiyamDndEnabled: StateFlow<Boolean> = settingsRepository.ramadanQiyamDndEnabled
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    val ramadanQiyamDndOffsetMinutes: StateFlow<Int> = settingsRepository.ramadanQiyamDndOffsetMinutes
        .stateIn(viewModelScope, SharingStarted.Eagerly, SettingsRepository.DEFAULT_RAMADAN_QIYAM_MINUTES)

    val ramadanQiyamDndDurationMinutes: StateFlow<Int> = settingsRepository.ramadanQiyamDndDurationMinutes
        .stateIn(viewModelScope, SharingStarted.Eagerly, SettingsRepository.DEFAULT_RAMADAN_QIYAM_DND_DURATION_MINUTES)

    val ramadanTawashihFajrEnabled: StateFlow<Boolean> = settingsRepository.ramadanTawashihFajrEnabled
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    val ramadanTawashihMaghribEnabled: StateFlow<Boolean> = settingsRepository.ramadanTawashihMaghribEnabled
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    val ramadanTawashihAfterAdhan: StateFlow<Boolean> = settingsRepository.ramadanTawashihAfterAdhan
        .stateIn(viewModelScope, SharingStarted.Eagerly, true)

    val eidFitrTakbeerEnabled: StateFlow<Boolean> = settingsRepository.eidFitrTakbeerEnabled
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    val eidAdhaTakbeerEnabled: StateFlow<Boolean> = settingsRepository.eidAdhaTakbeerEnabled
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    val eidAdhaTakbeerFrequency: StateFlow<EidAdhaTakbeerFrequency> = settingsRepository.eidAdhaTakbeerFrequency
        .stateIn(viewModelScope, SharingStarted.Eagerly, EidAdhaTakbeerFrequency.AFTER_EACH_PRAYER)

    val radioSettings: StateFlow<RadioSettings> = settingsRepository.radioSettings
        .stateIn(viewModelScope, SharingStarted.Eagerly, RadioSettings())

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

    val hasTawashihFajrAsset: Boolean = ReminderAudioService.resolveAssetPath(
        type = ReminderAudioService.TYPE_TAWASHIH,
        prayer = "FAJR"
    )?.let { ShortAudioPlayer.hasAsset(appContext, it) } ?: false

    val hasTawashihMaghribAsset: Boolean = ReminderAudioService.resolveAssetPath(
        type = ReminderAudioService.TYPE_TAWASHIH,
        prayer = "MAGHRIB"
    )?.let { ShortAudioPlayer.hasAsset(appContext, it) } ?: false

    val hasRadioTracks: Boolean = RadioAssetScanner.scanTracks(appContext).isNotEmpty()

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

    fun setRamadanIftarDuaEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setRamadanIftarDuaEnabled(enabled)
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

    fun setRamadanQiyamDndEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setRamadanQiyamDndEnabled(enabled)
            ramadanScheduler.rescheduleAll()
        }
    }

    fun setRamadanQiyamDndOffsetMinutes(minutes: Int) {
        viewModelScope.launch {
            settingsRepository.setRamadanQiyamDndOffsetMinutes(minutes)
            ramadanScheduler.rescheduleAll()
        }
    }

    fun setRamadanQiyamDndDurationMinutes(minutes: Int) {
        viewModelScope.launch {
            settingsRepository.setRamadanQiyamDndDurationMinutes(minutes)
            ramadanScheduler.rescheduleAll()
        }
    }

    fun setRamadanTawashihFajrEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setRamadanTawashihFajrEnabled(enabled)
            ramadanScheduler.rescheduleAll()
        }
    }

    fun setRamadanTawashihMaghribEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setRamadanTawashihMaghribEnabled(enabled)
            ramadanScheduler.rescheduleAll()
        }
    }

    fun setRamadanTawashihAfterAdhan(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setRamadanTawashihAfterAdhan(enabled)
            ramadanScheduler.rescheduleAll()
        }
    }

    fun setEidFitrTakbeerEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setEidFitrTakbeerEnabled(enabled)
            eidTakbeerScheduler.rescheduleAll()
        }
    }

    fun setEidAdhaTakbeerEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setEidAdhaTakbeerEnabled(enabled)
            eidTakbeerScheduler.rescheduleAll()
        }
    }

    fun setEidAdhaTakbeerFrequency(freq: EidAdhaTakbeerFrequency) {
        viewModelScope.launch {
            settingsRepository.setEidAdhaTakbeerFrequency(freq)
            eidTakbeerScheduler.rescheduleAll()
        }
    }

    fun setRadioRamadanFajrEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setRadioRamadanFajrEnabled(enabled)
            ramadanScheduler.rescheduleAll()
        }
    }

    fun setRadioRamadanMaghribEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setRadioRamadanMaghribEnabled(enabled)
            ramadanScheduler.rescheduleAll()
        }
    }

    fun setRadioRamadanDurationMinutes(minutes: Int) {
        viewModelScope.launch {
            settingsRepository.setRadioRamadanDurationMinutes(minutes)
            ramadanScheduler.rescheduleAll()
        }
    }

    fun setHijriDayOffset(offset: Int) {
        viewModelScope.launch {
            settingsRepository.setHijriDayOffset(offset)
            ramadanScheduler.rescheduleAll()
            eidTakbeerScheduler.rescheduleAll()
        }
    }

    fun setShowCalendarOnHome(show: Boolean) {
        viewModelScope.launch {
            settingsRepository.setShowCalendarOnHome(show)
        }
    }
}
