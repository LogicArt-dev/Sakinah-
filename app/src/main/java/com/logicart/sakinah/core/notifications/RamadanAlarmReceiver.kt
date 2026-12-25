package com.logicart.sakinah.core.notifications

import android.app.ForegroundServiceStartNotAllowedException
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.content.ContextCompat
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
class RamadanAlarmReceiver : BroadcastReceiver() {

    @Inject
    lateinit var settingsRepository: SettingsRepository

    @Inject
    lateinit var prayerNotifier: PrayerNotifier

    @Inject
    lateinit var ramadanScheduler: RamadanScheduler

    override fun onReceive(context: Context, intent: Intent) {
        val eventRaw = intent.getStringExtra(EXTRA_EVENT) ?: return
        val event = runCatching { RamadanScheduler.RamadanEventType.valueOf(eventRaw) }.getOrNull() ?: return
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
                if (settingsRepository.isRamadanModeActiveNow()) {
                    ramadanScheduler.rescheduleAll()
                    val volume = settingsRepository.getAdhanVolume()

                    when (event) {
                        RamadanScheduler.RamadanEventType.IMSAK -> {
                            if (settingsRepository.isRamadanImsakEnabled()) {
                                val mins = settingsRepository.getRamadanImsakMinutesBefore()
                                prayerNotifier.notifyRamadanImsak(mins)
                                val asset = ReminderAudioService.resolveAssetPath(
                                    type = ReminderAudioService.TYPE_IMSAK,
                                    prayer = "IMSAK"
                                )
                                if (asset != null) {
                                    asyncPlaybackStarted = ShortAudioPlayer.playShortAudio(
                                        context = context,
                                        assetPath = asset,
                                        volume = volume,
                                        onComplete = { finishOnce() }
                                    )
                                }
                            }
                        }

                        RamadanScheduler.RamadanEventType.IFTAR -> {
                            if (settingsRepository.isRamadanIftarNotifEnabled()) {
                                prayerNotifier.notifyRamadanIftar()
                            }
                            if (settingsRepository.isRamadanIftarCannonEnabled()) {
                                // Cannon audio is > 15s (23s); use ReminderAudioService with ShortAudioPlayer fallback
                                val startedService = startLongAudioServiceSafe(
                                    context = context,
                                    type = ReminderAudioService.TYPE_CANNON,
                                    prayer = "IFTAR"
                                )
                                if (!startedService) {
                                    val asset = ReminderAudioService.resolveAssetPath(
                                        type = ReminderAudioService.TYPE_CANNON,
                                        prayer = "IFTAR"
                                    )
                                    if (asset != null) {
                                        asyncPlaybackStarted = ShortAudioPlayer.playShortAudio(
                                            context = context,
                                            assetPath = asset,
                                            volume = volume,
                                            onComplete = { finishOnce() }
                                        )
                                    }
                                }
                            }
                        }

                        RamadanScheduler.RamadanEventType.QIYAM -> {
                            if (settingsRepository.isRamadanQiyamEnabled()) {
                                prayerNotifier.notifyRamadanQiyam()
                                val asset = ReminderAudioService.resolveAssetPath(
                                    type = ReminderAudioService.TYPE_PREP,
                                    prayer = "QIYAM"
                                )
                                if (asset != null) {
                                    asyncPlaybackStarted = ShortAudioPlayer.playShortAudio(
                                        context = context,
                                        assetPath = asset,
                                        volume = volume,
                                        onComplete = { finishOnce() }
                                    )
                                }
                            }
                        }
                    }
                }
            } catch (err: Exception) {
                Timber.w(err, "Error handling RamadanAlarmReceiver for %s", event)
            } finally {
                if (!asyncPlaybackStarted) {
                    finishOnce()
                }
            }
        }
    }

    private fun startLongAudioServiceSafe(context: Context, type: String, prayer: String?): Boolean {
        return try {
            ContextCompat.startForegroundService(
                context,
                ReminderAudioService.startIntent(
                    context = context,
                    type = type,
                    prayer = prayer,
                    suppressAlertNotification = true
                )
            )
            true
        } catch (err: Exception) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                err is ForegroundServiceStartNotAllowedException
            ) {
                Timber.w(err, "Foreground service start blocked for Ramadan %s; falling back to ShortAudioPlayer", type)
            } else {
                Timber.w(err, "Failed to start ReminderAudioService for Ramadan %s; falling back", type)
            }
            false
        }
    }

    companion object {
        const val EXTRA_EVENT = "extra_ramadan_event"
    }
}
