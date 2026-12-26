package com.logicart.sakinah.feature.radio

import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.logicart.sakinah.core.audio.RadioPlaybackState
import com.logicart.sakinah.core.audio.RadioPlayerService
import com.logicart.sakinah.core.data.prefs.RadioSettings
import com.logicart.sakinah.core.data.prefs.SettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class RadioViewModel @Inject constructor(
    @ApplicationContext private val appContext: Context,
    private val settingsRepository: SettingsRepository
) : ViewModel() {

    val playbackState: StateFlow<RadioPlaybackState> = RadioPlayerService.state

    val radioSettings: StateFlow<RadioSettings> = settingsRepository.radioSettings
        .stateIn(viewModelScope, SharingStarted.Eagerly, RadioSettings())

    init {
        RadioPlayerService.refreshTracks(appContext)
    }

    fun refreshTracks() {
        RadioPlayerService.refreshTracks(appContext)
    }

    fun playTrack(index: Int = playbackState.value.currentIndex) {
        val intent = RadioPlayerService.playIntent(appContext, trackIndex = index)
        runCatching { ContextCompat.startForegroundService(appContext, intent) }
    }

    fun togglePlayPause() {
        val cur = playbackState.value
        when {
            cur.isPlaying -> sendCommand(RadioPlayerService.ACTION_PAUSE)
            cur.isPaused -> {
                val intent = RadioPlayerService.commandIntent(appContext, RadioPlayerService.ACTION_RESUME)
                runCatching { ContextCompat.startForegroundService(appContext, intent) }
            }
            else -> playTrack(cur.currentIndex)
        }
    }

    fun stop() {
        sendCommand(RadioPlayerService.ACTION_STOP)
    }

    fun next() {
        sendCommand(RadioPlayerService.ACTION_NEXT)
    }

    fun previous() {
        sendCommand(RadioPlayerService.ACTION_PREV)
    }

    fun seekTo(positionMs: Int) {
        val intent = RadioPlayerService.commandIntent(appContext, RadioPlayerService.ACTION_SEEK).apply {
            putExtra(RadioPlayerService.EXTRA_POSITION_MS, positionMs)
        }
        startIfActive(intent)
    }

    fun setLoopEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setRadioLoopEnabled(enabled)
        }
        if (playbackState.value.isPlaying || playbackState.value.isPaused) {
            val intent = RadioPlayerService.commandIntent(appContext, RadioPlayerService.ACTION_SET_LOOP).apply {
                putExtra(RadioPlayerService.EXTRA_ENABLED, enabled)
            }
            startIfActive(intent)
        }
    }

    fun setShuffleEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setRadioShuffleEnabled(enabled)
        }
        if (playbackState.value.isPlaying || playbackState.value.isPaused) {
            val intent = RadioPlayerService.commandIntent(appContext, RadioPlayerService.ACTION_SET_SHUFFLE).apply {
                putExtra(RadioPlayerService.EXTRA_ENABLED, enabled)
            }
            startIfActive(intent)
        }
    }

    fun setVolume(volume: Float) {
        val clamped = volume.coerceIn(0f, 1f)
        viewModelScope.launch {
            settingsRepository.setRadioVolume(clamped)
        }
        if (playbackState.value.isPlaying || playbackState.value.isPaused) {
            val intent = RadioPlayerService.commandIntent(appContext, RadioPlayerService.ACTION_SET_VOLUME).apply {
                putExtra(RadioPlayerService.EXTRA_VOLUME, clamped)
            }
            startIfActive(intent)
        }
    }

    fun setSleepTimerMinutes(minutes: Int) {
        val intent = RadioPlayerService.commandIntent(appContext, RadioPlayerService.ACTION_SET_SLEEP_TIMER).apply {
            putExtra(RadioPlayerService.EXTRA_SLEEP_MINUTES, minutes.coerceAtLeast(0))
        }
        startIfActive(intent)
    }

    private fun sendCommand(action: String) {
        val cur = playbackState.value
        if (!cur.isPlaying && !cur.isPaused) return
        val intent = RadioPlayerService.commandIntent(appContext, action)
        startIfActive(intent)
    }

    private fun startIfActive(intent: Intent) {
        runCatching { appContext.startService(intent) }
    }
}
