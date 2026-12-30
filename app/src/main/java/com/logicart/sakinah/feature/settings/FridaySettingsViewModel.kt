package com.logicart.sakinah.feature.settings

import android.content.Context
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.work.ExistingWorkPolicy
import com.logicart.sakinah.core.audio.AdhanPlaybackState
import com.logicart.sakinah.core.audio.AdhanPlayerService
import com.logicart.sakinah.core.audio.MuezzinRegistry
import com.logicart.sakinah.core.data.prefs.FridaySettings
import com.logicart.sakinah.core.data.prefs.SettingsRepository
import com.logicart.sakinah.core.notifications.FocusModeHelper
import com.logicart.sakinah.core.notifications.FridayScheduler
import com.logicart.sakinah.core.packs.PackIds
import com.logicart.sakinah.core.packs.PackManager
import com.logicart.sakinah.core.packs.PackState
import com.logicart.sakinah.core.packs.ResolvedPackMeta
import com.logicart.sakinah.core.prayer.PrayerName
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import timber.log.Timber
import javax.inject.Inject

@HiltViewModel
class FridaySettingsViewModel @Inject constructor(
    @ApplicationContext private val appContext: Context,
    private val settingsRepository: SettingsRepository,
    private val fridayScheduler: FridayScheduler,
    private val packManager: PackManager
) : ViewModel() {

    val fridaySettings: StateFlow<FridaySettings> = settingsRepository.fridaySettings
        .stateIn(viewModelScope, SharingStarted.Eagerly, FridaySettings())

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

    fun setKahfEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setFridayKahfEnabled(enabled)
            fridayScheduler.rescheduleAll()
        }
    }

    fun setKahfTime(hour: Int, minute: Int) {
        viewModelScope.launch {
            settingsRepository.setFridayKahfTime(hour, minute)
            fridayScheduler.rescheduleAll()
        }
    }

    fun setFirstAdhanEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setFridayFirstAdhanEnabled(enabled)
            fridayScheduler.rescheduleAll()
        }
    }

    fun setFirstAdhanMinutes(minutes: Int) {
        viewModelScope.launch {
            settingsRepository.setFridayFirstAdhanMinutes(minutes)
            fridayScheduler.rescheduleAll()
        }
    }

    fun selectFirstAdhanMuezzin(muezzinId: String, preview: Boolean = true) {
        val resolved = MuezzinRegistry.byId(muezzinId).id
        if (muezzinAvailability.value[resolved] != true) return
        viewModelScope.launch {
            settingsRepository.setFridayFirstAdhanMuezzinId(resolved)
            fridayScheduler.rescheduleAll()
        }
        if (preview) {
            startPlayback(muezzinId = resolved, previewMode = true)
        }
    }

    fun setSecondAdhanEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setFridaySecondAdhanEnabled(enabled)
            fridayScheduler.rescheduleAll()
        }
    }

    fun setSecondAdhanMinutes(minutes: Int) {
        viewModelScope.launch {
            settingsRepository.setFridaySecondAdhanMinutes(minutes)
            fridayScheduler.rescheduleAll()
        }
    }

    fun selectSecondAdhanMuezzin(muezzinId: String, preview: Boolean = true) {
        val resolved = MuezzinRegistry.byId(muezzinId).id
        if (muezzinAvailability.value[resolved] != true) return
        viewModelScope.launch {
            settingsRepository.setFridaySecondAdhanMuezzinId(resolved)
            fridayScheduler.rescheduleAll()
        }
        if (preview) {
            startPlayback(muezzinId = resolved, previewMode = true)
        }
    }

    fun playFullMuezzin(muezzinId: String) {
        val resolved = MuezzinRegistry.byId(muezzinId).id
        if (muezzinAvailability.value[resolved] != true) return
        startPlayback(muezzinId = resolved, previewMode = false)
    }

    fun stopMuezzinPlayback() {
        runCatching {
            appContext.startService(AdhanPlayerService.stopIntent(appContext))
        }.onFailure { err ->
            Timber.w(err, "Failed stopping Friday Adhan preview")
        }
    }

    fun setKhutbahDndEnabled(enabled: Boolean) {
        if (enabled && !FocusModeHelper.hasPermission(appContext)) return
        viewModelScope.launch {
            settingsRepository.setFridayKhutbahDndEnabled(enabled)
            fridayScheduler.rescheduleAll()
        }
    }

    fun setKhutbahDndDurationMinutes(minutes: Int) {
        viewModelScope.launch {
            settingsRepository.setFridayKhutbahDndDurationMinutes(minutes)
            fridayScheduler.rescheduleAll()
        }
    }

    fun setKhutbahDndStartOffsetMinutes(minutes: Int) {
        viewModelScope.launch {
            settingsRepository.setFridayKhutbahDndStartOffsetMinutes(minutes)
            fridayScheduler.rescheduleAll()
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
                    prayerName = PrayerName.DHUHR.name,
                    previewDurationMs = AdhanPlayerService.PREVIEW_DURATION_MS,
                    replaceExisting = true
                )
            )
        }.onFailure { err ->
            Timber.w(err, "Failed starting Friday muezzin playback (%s)", muezzinId)
        }
    }

    override fun onCleared() {
        if (playbackState.value.isPlaying && playbackState.value.isPreview) {
            stopMuezzinPlayback()
        }
        super.onCleared()
    }
}
