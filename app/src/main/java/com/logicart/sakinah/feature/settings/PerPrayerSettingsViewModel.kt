package com.logicart.sakinah.feature.settings

import android.content.Context
import androidx.core.content.ContextCompat
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.logicart.sakinah.core.audio.AdhanPlaybackState
import com.logicart.sakinah.core.audio.AdhanPlayerService
import com.logicart.sakinah.core.audio.MuezzinRegistry
import com.logicart.sakinah.core.audio.ShortAudioPlayer
import com.logicart.sakinah.core.data.prefs.PerPrayerSettings
import com.logicart.sakinah.core.data.prefs.SettingsRepository
import com.logicart.sakinah.core.notifications.PostPrayerDuaReceiver
import com.logicart.sakinah.core.notifications.PrayerAlarmScheduler
import com.logicart.sakinah.core.prayer.PrayerName
import com.logicart.sakinah.core.widget.NextPrayerWidgetProvider
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import timber.log.Timber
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

    val playbackState: StateFlow<AdhanPlaybackState> = AdhanPlayerService.playbackState

    val muezzinAvailability: Map<String, Boolean> = MuezzinRegistry.ALL.associate { muezzin ->
        muezzin.id to MuezzinRegistry.isAvailable(appContext, muezzin)
    }

    val isDuaAudioAvailable: Boolean =
        ShortAudioPlayer.hasAsset(appContext, PostPrayerDuaReceiver.DUA_ASSET_PATH)

    fun setAdhanEnabled(enabled: Boolean) {
        if (!enabled && playbackState.value.isPlaying) {
            stopMuezzinPlayback()
        }
        updateSettings { it.copy(adhanEnabled = enabled) }
    }

    fun selectMuezzin(muezzinId: String) {
        val resolved = MuezzinRegistry.byId(muezzinId).id
        if (muezzinAvailability[resolved] != true) return
        updateSettings { it.copy(muezzinId = resolved) }
        startPlayback(muezzinId = resolved, previewMode = true)
    }

    fun playFullMuezzin(muezzinId: String) {
        val resolved = MuezzinRegistry.byId(muezzinId).id
        if (muezzinAvailability[resolved] != true) return
        updateSettings { it.copy(muezzinId = resolved) }
        startPlayback(muezzinId = resolved, previewMode = false)
    }

    fun stopMuezzinPlayback() {
        runCatching {
            appContext.startService(AdhanPlayerService.stopIntent(appContext))
        }.onFailure { err ->
            Timber.w(err, "Failed to stop AdhanPlayerService")
        }
    }

    private fun startPlayback(muezzinId: String, previewMode: Boolean) {
        runCatching {
            ContextCompat.startForegroundService(
                appContext,
                AdhanPlayerService.startIntent(
                    context = appContext,
                    muezzinId = muezzinId,
                    previewMode = previewMode,
                    prayerName = prayer.name,
                    previewDurationMs = AdhanPlayerService.PREVIEW_DURATION_MS,
                    replaceExisting = true
                )
            )
        }.onFailure { err ->
            Timber.w(err, "Failed to start muezzin playback (%s, preview=%s)", muezzinId, previewMode)
        }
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

    fun setDuaAfterEnabled(enabled: Boolean) {
        updateSettings { it.copy(duaAfterEnabled = enabled) }
    }

    fun setDuaAfterDelayMinutes(minutes: Int) {
        updateSettings { it.copy(duaAfterDelayMinutes = minutes.coerceIn(0, 15)) }
    }

    override fun onCleared() {
        if (playbackState.value.isPlaying && playbackState.value.isPreview) {
            stopMuezzinPlayback()
        }
        super.onCleared()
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
