package com.logicart.sakinah.feature.settings

import android.content.Context
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.logicart.sakinah.core.audio.MuezzinRegistry
import com.logicart.sakinah.core.data.prefs.PerPrayerSettings
import com.logicart.sakinah.core.data.prefs.SettingsRepository
import com.logicart.sakinah.core.notifications.PrayerAlarmScheduler
import com.logicart.sakinah.core.prayer.PrayerName
import com.logicart.sakinah.core.widget.NextPrayerWidgetProvider
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class PerPrayerSettingsViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    @ApplicationContext private val appContext: Context,
    private val settingsRepository: SettingsRepository,
    private val alarmScheduler: PrayerAlarmScheduler
) : ViewModel() {

    val prayer: PrayerName = savedStateHandle.get<String>("prayerName")
        ?.let { raw -> runCatching { PrayerName.valueOf(raw) }.getOrNull() }
        ?.takeIf { it in PerPrayerSettings.CONFIGURABLE_PRAYERS }
        ?: PrayerName.FAJR

    val settings: StateFlow<PerPrayerSettings> = settingsRepository
        .perPrayerSettingsFlow(prayer)
        .stateIn(viewModelScope, SharingStarted.Eagerly, PerPrayerSettings())

    val globalNotificationsEnabled: StateFlow<Boolean> = settingsRepository.notificationsEnabled
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    val adhanVolume: StateFlow<Float> = settingsRepository.adhanVolume
        .stateIn(viewModelScope, SharingStarted.Eagerly, SettingsRepository.DEFAULT_ADHAN_VOLUME)

    val muezzinAvailability: Map<String, Boolean> = MuezzinRegistry.ALL.associate { muezzin ->
        muezzin.id to MuezzinRegistry.isAvailable(appContext, muezzin)
    }

    fun setAdhanEnabled(enabled: Boolean) {
        updateSettings { it.copy(adhanEnabled = enabled) }
    }

    fun selectMuezzin(muezzinId: String) {
        val resolved = MuezzinRegistry.byId(muezzinId).id
        updateSettings { it.copy(muezzinId = resolved) }
    }

    fun setPreReminderEnabled(enabled: Boolean) {
        updateSettings { it.copy(preReminderEnabled = enabled) }
    }

    fun setPreReminderMinutes(minutes: Int) {
        updateSettings { it.copy(preReminderMinutes = minutes.coerceIn(5, 60)) }
    }

    fun setNotificationEnabled(enabled: Boolean) {
        updateSettings { it.copy(notificationEnabled = enabled) }
    }

    private fun updateSettings(transform: (PerPrayerSettings) -> PerPrayerSettings) {
        viewModelScope.launch {
            val current = settingsRepository.getPerPrayerSettings(prayer)
            val updated = transform(current)
            settingsRepository.setPerPrayerSettings(prayer, updated)
            alarmScheduler.rescheduleAll()
            NextPrayerWidgetProvider.requestUpdate(appContext)
        }
    }
}
