package com.logicart.sakinah.core.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.logicart.sakinah.core.audio.ShortAudioPlayer
import com.logicart.sakinah.core.data.prefs.SettingsRepository
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import timber.log.Timber
import javax.inject.Inject

@AndroidEntryPoint
class DuhaReminderReceiver : BroadcastReceiver() {

    @Inject
    lateinit var settingsRepository: SettingsRepository

    @Inject
    lateinit var prayerNotifier: PrayerNotifier

    @Inject
    lateinit var scheduler: DuhaReminderScheduler

    override fun onReceive(context: Context, intent: Intent) {
        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                if (!settingsRepository.isDuhaReminderEnabled()) return@launch
                prayerNotifier.notifyDuha()
                if (ShortAudioPlayer.hasAsset(context, DUHA_AUDIO_ASSET)) {
                    ShortAudioPlayer.playShortAudio(
                        context = context,
                        assetPath = DUHA_AUDIO_ASSET,
                        volume = 0.9f,
                        onComplete = {}
                    )
                }
                scheduler.scheduleNextDay()
            } catch (err: Exception) {
                Timber.e(err, "DuhaReminderReceiver failed")
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        private const val DUHA_AUDIO_ASSET = "audio/reminders/duha.mp3"
    }
}
