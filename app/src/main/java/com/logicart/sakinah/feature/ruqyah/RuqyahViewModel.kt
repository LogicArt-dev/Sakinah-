package com.logicart.sakinah.feature.ruqyah

import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.work.ExistingWorkPolicy
import com.logicart.sakinah.core.audio.RuqyahPlaybackState
import com.logicart.sakinah.core.audio.RuqyahPlayerService
import com.logicart.sakinah.core.data.prefs.RuqyahSettings
import com.logicart.sakinah.core.data.prefs.SettingsRepository
import com.logicart.sakinah.core.packs.PackIds
import com.logicart.sakinah.core.packs.PackManager
import com.logicart.sakinah.core.packs.PackState
import com.logicart.sakinah.core.packs.ResolvedPackMeta
import com.logicart.sakinah.core.ruqyah.RuqyahSection
import com.logicart.sakinah.core.ruqyah.RuqyahTextLoader
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class RuqyahViewModel @Inject constructor(
    @ApplicationContext private val appContext: Context,
    private val settingsRepository: SettingsRepository,
    private val packManager: PackManager
) : ViewModel() {

    val playbackState: StateFlow<RuqyahPlaybackState> = RuqyahPlayerService.state

    val ruqyahPackState: StateFlow<PackState> = packManager.states
        .map { it[PackIds.RUQYAH_MAHER] ?: PackState.NotInstalled }
        .stateIn(viewModelScope, SharingStarted.Eagerly, PackState.NotInstalled)

    val ruqyahPackMeta: ResolvedPackMeta?
        get() = packManager.resolveMeta(PackIds.RUQYAH_MAHER)

    val ruqyahSettings: StateFlow<RuqyahSettings> = settingsRepository.ruqyahSettings
        .stateIn(viewModelScope, SharingStarted.Eagerly, RuqyahSettings())

    private val _sections = MutableStateFlow<List<RuqyahSection>>(emptyList())
    val sections: StateFlow<List<RuqyahSection>> = _sections.asStateFlow()

    init {
        RuqyahPlayerService.checkAsset(appContext)
        viewModelScope.launch {
            ruqyahPackState
                .map { it is PackState.Installed }
                .distinctUntilChanged()
                .collect {
                    RuqyahPlayerService.checkAsset(appContext)
                }
        }
        viewModelScope.launch(Dispatchers.IO) {
            _sections.value = RuqyahTextLoader.loadSections(appContext)
        }
    }

    fun downloadRuqyahAudio() {
        viewModelScope.launch {
            val wifiOnly = settingsRepository.isPackWifiOnly()
            packManager.enqueueDownload(
                packId = PackIds.RUQYAH_MAHER,
                wifiOnly = wifiOnly,
                existingPolicy = ExistingWorkPolicy.REPLACE
            )
        }
    }

    fun cancelRuqyahDownload() {
        packManager.cancelDownload(PackIds.RUQYAH_MAHER)
    }

    fun retryRuqyahDownload() {
        downloadRuqyahAudio()
    }

    fun togglePlayPause() {
        val cur = playbackState.value
        when {
            cur.isPlaying -> sendCommandIfRunning(RuqyahPlayerService.ACTION_PAUSE)
            cur.isPaused -> {
                val intent = RuqyahPlayerService.commandIntent(appContext, RuqyahPlayerService.ACTION_RESUME)
                runCatching { ContextCompat.startForegroundService(appContext, intent) }
            }
            else -> {
                val intent = RuqyahPlayerService.commandIntent(appContext, RuqyahPlayerService.ACTION_PLAY)
                runCatching { ContextCompat.startForegroundService(appContext, intent) }
            }
        }
    }

    fun stop() {
        sendCommandIfRunning(RuqyahPlayerService.ACTION_STOP)
    }

    fun seekTo(positionMs: Int) {
        if (playbackState.value.isPlaying || playbackState.value.isPaused) {
            val intent = RuqyahPlayerService.commandIntent(appContext, RuqyahPlayerService.ACTION_SEEK).apply {
                putExtra(RuqyahPlayerService.EXTRA_POSITION_MS, positionMs)
            }
            runCatching { appContext.startService(intent) }
        }
    }

    fun setSpeed(speed: Float) {
        val safe = speed.coerceIn(0.75f, 1.5f)
        viewModelScope.launch {
            settingsRepository.setRuqyahPlaybackSpeed(safe)
        }
        if (playbackState.value.isPlaying || playbackState.value.isPaused) {
            val intent = RuqyahPlayerService.commandIntent(appContext, RuqyahPlayerService.ACTION_SET_SPEED).apply {
                putExtra(RuqyahPlayerService.EXTRA_SPEED, safe)
            }
            runCatching { appContext.startService(intent) }
        }
    }

    fun setLoopEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setRuqyahLoopEnabled(enabled)
        }
        if (playbackState.value.isPlaying || playbackState.value.isPaused) {
            val intent = RuqyahPlayerService.commandIntent(appContext, RuqyahPlayerService.ACTION_SET_LOOP).apply {
                putExtra(RuqyahPlayerService.EXTRA_ENABLED, enabled)
            }
            runCatching { appContext.startService(intent) }
        }
    }

    fun setSleepTimerMinutes(minutes: Int) {
        if (playbackState.value.isPlaying || playbackState.value.isPaused) {
            val intent = RuqyahPlayerService.commandIntent(appContext, RuqyahPlayerService.ACTION_SET_SLEEP_TIMER).apply {
                putExtra(RuqyahPlayerService.EXTRA_SLEEP_MINUTES, minutes.coerceAtLeast(0))
            }
            runCatching { appContext.startService(intent) }
        }
    }

    private fun sendCommandIfRunning(action: String) {
        val cur = playbackState.value
        if (!cur.isPlaying && !cur.isPaused) return
        val intent: Intent = RuqyahPlayerService.commandIntent(appContext, action)
        runCatching { appContext.startService(intent) }
    }
}
