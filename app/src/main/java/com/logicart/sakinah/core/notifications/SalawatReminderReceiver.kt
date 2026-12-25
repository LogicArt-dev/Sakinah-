package com.logicart.sakinah.core.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.logicart.sakinah.core.audio.ReminderAudioService
import com.logicart.sakinah.core.audio.ShortAudioPlayer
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
class SalawatReminderReceiver : BroadcastReceiver() {

    @Inject
    lateinit var settingsRepository: SettingsRepository

    @Inject
    lateinit var salawatRandomScheduler: SalawatRandomScheduler

    @Inject
    lateinit var prayerNotifier: PrayerNotifier

    override fun onReceive(context: Context, intent: Intent) {
        val pendingResult = goAsync()
        val finished = AtomicBoolean(false)
        fun finishOnce() {
            if (finished.compareAndSet(false, true)) {
                runCatching { pendingResult.finish() }
            }
        }

        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            var asyncPlaybackStarted = false
            try {
                if (settingsRepository.isSalawatRemindersEnabled()) {
                    salawatRandomScheduler.rescheduleAll()
                    prayerNotifier.notifySalawat()
                    val assetPath = ReminderAudioService.resolveAssetPath(
                        type = ReminderAudioService.TYPE_SALAWAT,
                        prayer = null
                    )
                    val volume = settingsRepository.getAdhanVolume()
                    if (assetPath != null) {
                        asyncPlaybackStarted = ShortAudioPlayer.playShortAudio(
                            context = context,
                            assetPath = assetPath,
                            volume = volume,
                            onComplete = { finishOnce() }
                        )
                    }
                }
            } catch (err: Exception) {
                Timber.w(err, "Error handling SalawatReminderReceiver")
            } finally {
                if (!asyncPlaybackStarted) {
                    finishOnce()
                }
            }
        }
    }
}
