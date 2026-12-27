package com.logicart.sakinah.core.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.logicart.sakinah.core.audio.ShortAudioPlayer
import com.logicart.sakinah.core.audio.ShortKind
import com.logicart.sakinah.core.data.prefs.SettingsRepository
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import timber.log.Timber
import java.util.concurrent.atomic.AtomicBoolean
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
        val finished = AtomicBoolean(false)
        fun finishOnce() {
            if (finished.compareAndSet(false, true)) {
                runCatching { pendingResult.finish() }
            }
        }
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            var asyncAudioStarted = false
            try {
                if (!settingsRepository.isDuhaReminderEnabled()) return@launch
                prayerNotifier.notifyDuha()
                if (ShortAudioPlayer.hasAsset(context, DUHA_AUDIO_ASSET)) {
                    asyncAudioStarted = ShortAudioPlayer.playShortAudio(
                        context = context,
                        assetPath = DUHA_AUDIO_ASSET,
                        volume = 0.9f,
                        shortKind = ShortKind.OTHER,
                        onComplete = { finishOnce() }
                    )
                }
                scheduler.scheduleNextDay()
            } catch (err: Exception) {
                Timber.e(err, "DuhaReminderReceiver failed")
            } finally {
                if (!asyncAudioStarted) {
                    finishOnce()
                }
            }
        }
    }

    companion object {
        private const val DUHA_AUDIO_ASSET = "audio/reminders/duha.mp3"
    }
}
