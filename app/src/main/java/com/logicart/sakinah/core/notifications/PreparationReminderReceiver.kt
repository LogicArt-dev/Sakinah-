package com.logicart.sakinah.core.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.logicart.sakinah.core.audio.ReminderAudioService
import com.logicart.sakinah.core.audio.ShortAudioPlayer
import com.logicart.sakinah.core.data.prefs.SettingsRepository
import com.logicart.sakinah.core.utils.IslamicDateHelper
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import timber.log.Timber
import java.util.concurrent.atomic.AtomicBoolean
import javax.inject.Inject

@AndroidEntryPoint
class PreparationReminderReceiver : BroadcastReceiver() {

    @Inject
    lateinit var settingsRepository: SettingsRepository

    @Inject
    lateinit var preparationReminderScheduler: PreparationReminderScheduler

    @Inject
    lateinit var prayerNotifier: PrayerNotifier

    override fun onReceive(context: Context, intent: Intent) {
        val prayer = intent.getStringExtra(EXTRA_PRAYER) ?: return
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
                val isEnabled = if (prayer == "QIYAM") {
                    settingsRepository.isPrepQiyamEnabled()
                } else {
                    settingsRepository.isPrepRemindersEnabled()
                }
                if (isEnabled) {
                    preparationReminderScheduler.rescheduleAll()
                    val isFriday = IslamicDateHelper.isFriday()
                    prayerNotifier.notifyPrepReminder(prayer = prayer, isFriday = isFriday)
                    val assetPath = ReminderAudioService.resolveAssetPath(
                        type = ReminderAudioService.TYPE_PREP,
                        prayer = prayer,
                        isFriday = isFriday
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
                Timber.w(err, "Error handling PreparationReminderReceiver for %s", prayer)
            } finally {
                if (!asyncPlaybackStarted) {
                    finishOnce()
                }
            }
        }
    }

    companion object {
        const val EXTRA_PRAYER = "extra_prayer"
    }
}
