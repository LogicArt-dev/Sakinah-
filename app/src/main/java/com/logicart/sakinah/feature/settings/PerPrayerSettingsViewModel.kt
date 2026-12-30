package com.logicart.sakinah.feature.settings

import android.content.Context
import android.net.Uri
import androidx.core.content.ContextCompat
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.logicart.sakinah.core.audio.AdhanAudioPolicy
import com.logicart.sakinah.core.audio.AdhanPlaybackState
import com.logicart.sakinah.core.audio.AdhanPlayerService
import com.logicart.sakinah.core.audio.CustomAdhanStorage
import com.logicart.sakinah.core.audio.MuezzinRegistry
import com.logicart.sakinah.core.audio.ShortAudioPlayer
import com.logicart.sakinah.core.data.prefs.PerPrayerSettings
import com.logicart.sakinah.core.data.prefs.SettingsRepository
import androidx.work.ExistingWorkPolicy
import com.logicart.sakinah.core.notifications.FocusModeScheduler
import com.logicart.sakinah.core.notifications.PostPrayerDuaReceiver
import com.logicart.sakinah.core.notifications.PrayerAlarmScheduler
import com.logicart.sakinah.core.notifications.PreparationReminderScheduler
import com.logicart.sakinah.core.packs.PackIds
import com.logicart.sakinah.core.packs.PackManager
import com.logicart.sakinah.core.packs.PackState
import com.logicart.sakinah.core.packs.ResolvedPackMeta
import com.logicart.sakinah.core.prayer.PrayerName
import com.logicart.sakinah.core.widget.NextPrayerWidgetProvider
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import timber.log.Timber
import javax.inject.Inject

@HiltViewModel
class PerPrayerSettingsViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    @ApplicationContext private val appContext: Context,
    private val settingsRepository: SettingsRepository,
    private val alarmScheduler: PrayerAlarmScheduler,
    private val preparationReminderScheduler: PreparationReminderScheduler,
    private val focusModeScheduler: FocusModeScheduler,
    private val packManager: PackManager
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

    val playbackState: StateFlow<AdhanPlaybackState> = AdhanPlayerService.playbackState

    val extraAdhanPackState: StateFlow<PackState> = packManager.states
        .map { it[PackIds.ADHAN_EXTRA] ?: PackState.NotInstalled }
        .stateIn(viewModelScope, SharingStarted.Eagerly, PackState.NotInstalled)

    val extraAdhanPackMeta: ResolvedPackMeta?
        get() = packManager.resolveMeta(PackIds.ADHAN_EXTRA)

    val muezzinAvailability: StateFlow<Map<String, Boolean>> = packManager.packChangedTick
        .map {
            MuezzinRegistry.ALL.associate { muezzin ->
                muezzin.id to MuezzinRegistry.isAvailable(appContext, muezzin)
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = MuezzinRegistry.ALL.associate { muezzin ->
                muezzin.id to MuezzinRegistry.isAvailable(appContext, muezzin)
            }
        )

    fun downloadExtraAdhanPack() {
        viewModelScope.launch {
            val wifiOnly = settingsRepository.isPackWifiOnly()
            packManager.enqueueDownload(
                packId = PackIds.ADHAN_EXTRA,
                wifiOnly = wifiOnly,
                existingPolicy = ExistingWorkPolicy.REPLACE
            )
        }
    }

    fun cancelExtraAdhanDownload() {
        packManager.cancelDownload(PackIds.ADHAN_EXTRA)
    }

    val isDuaAudioAvailable: Boolean =
        ShortAudioPlayer.hasAsset(appContext, PostPrayerDuaReceiver.DUA_ASSET_PATH)

    val isDuaAfterAdhanAudioAvailable: Boolean =
        ShortAudioPlayer.hasAsset(appContext, AdhanPlayerService.DUA_AFTER_ADHAN_ASSET_PATH)

    private val _customImportFailed = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val customImportFailed: SharedFlow<Unit> = _customImportFailed.asSharedFlow()

    fun setAdhanEnabled(enabled: Boolean) {
        if (!enabled && playbackState.value.isPlaying) {
            stopMuezzinPlayback()
        }
        updateSettings { it.copy(adhanEnabled = enabled) }
    }

    fun setDuaAfterAdhanEnabled(enabled: Boolean) {
        updateSettings { it.copy(duaAfterAdhanEnabled = enabled) }
    }

    fun selectAdhanSource(source: String) {
        val normalized = if (source == PerPrayerSettings.SOURCE_CUSTOM) {
            PerPrayerSettings.SOURCE_CUSTOM
        } else {
            PerPrayerSettings.SOURCE_BUNDLED
        }
        if (playbackState.value.isPlaying) {
            stopMuezzinPlayback()
        }
        updateSettings { it.copy(source = normalized) }
    }

    fun importCustomAdhanFile(uri: Uri) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                CustomAdhanStorage.importAudioFile(appContext, prayer, uri)
            }
            if (result == null) {
                _customImportFailed.tryEmit(Unit)
                return@launch
            }
            val current = settingsRepository.getPerPrayerSettings(prayer)
            val updated = current.copy(
                source = PerPrayerSettings.SOURCE_CUSTOM,
                customFilePath = result.absolutePath,
                customDisplayName = result.displayName
            )
            settingsRepository.setPerPrayerSettings(prayer, updated)
            alarmScheduler.rescheduleAll()
            NextPrayerWidgetProvider.requestUpdate(appContext)
        }
    }

    fun clearCustomAdhanFile() {
        if (playbackState.value.isPlaying && playbackState.value.isCustomSource) {
            stopMuezzinPlayback()
        }
        viewModelScope.launch {
            val current = settingsRepository.getPerPrayerSettings(prayer)
            withContext(Dispatchers.IO) {
                CustomAdhanStorage.clearCustomFile(appContext, prayer, current.customFilePath)
            }
            val updated = current.copy(
                source = PerPrayerSettings.SOURCE_BUNDLED,
                customFilePath = null,
                customDisplayName = null
            )
            settingsRepository.setPerPrayerSettings(prayer, updated)
            alarmScheduler.rescheduleAll()
            NextPrayerWidgetProvider.requestUpdate(appContext)
        }
    }

    fun playCustomAdhan(previewMode: Boolean = false) {
        val current = settings.value
        val file = AdhanAudioPolicy.isUsableCustomFile(current.customFilePath)
        if (!file) return
        runCatching {
            ContextCompat.startForegroundService(
                appContext,
                AdhanPlayerService.startIntent(
                    context = appContext,
                    muezzinId = current.muezzinId,
                    previewMode = previewMode,
                    prayerName = prayer.name,
                    previewDurationMs = AdhanPlayerService.PREVIEW_DURATION_MS,
                    replaceExisting = true,
                    source = PerPrayerSettings.SOURCE_CUSTOM,
                    customFilePath = current.customFilePath,
                    customDisplayName = current.customDisplayName
                )
            )
        }.onFailure { err ->
            Timber.w(err, "Failed to start custom adhan playback")
        }
    }

    fun selectMuezzin(muezzinId: String) {
        val resolved = MuezzinRegistry.byId(muezzinId).id
        if (muezzinAvailability.value[resolved] != true) return
        updateSettings { it.copy(muezzinId = resolved, source = PerPrayerSettings.SOURCE_BUNDLED) }
        startPlayback(muezzinId = resolved, previewMode = true)
    }

    fun playFullMuezzin(muezzinId: String) {
        val resolved = MuezzinRegistry.byId(muezzinId).id
        if (muezzinAvailability.value[resolved] != true) return
        updateSettings { it.copy(muezzinId = resolved, source = PerPrayerSettings.SOURCE_BUNDLED) }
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
                    replaceExisting = true,
                    source = PerPrayerSettings.SOURCE_BUNDLED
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

    fun setIqamahEnabled(enabled: Boolean) {
        updateSettings { it.copy(iqamahEnabled = enabled) }
    }

    fun setIqamahMinutes(minutes: Int) {
        updateSettings { it.copy(iqamahMinutes = minutes.coerceIn(1, 30)) }
    }

    fun setFocusModeEnabled(enabled: Boolean) {
        updateSettings { it.copy(focusModeEnabled = enabled) }
    }

    fun setFocusModeDurationMinutes(minutes: Int) {
        updateSettings { it.copy(focusModeDurationMinutes = minutes.coerceIn(5, 60)) }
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
            preparationReminderScheduler.rescheduleAll()
            focusModeScheduler.rescheduleAll(cancelEndAlarm = false)
            NextPrayerWidgetProvider.requestUpdate(appContext)
        }
    }
}
