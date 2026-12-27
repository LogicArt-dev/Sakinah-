package com.logicart.sakinah.core.notifications

import android.app.ForegroundServiceStartNotAllowedException
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.content.ContextCompat
import com.logicart.sakinah.core.audio.ReminderAudioService
import com.logicart.sakinah.core.audio.SakinahAudioCoordinator
import com.logicart.sakinah.core.audio.ShortKind
import com.logicart.sakinah.core.data.prefs.SettingsRepository
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import timber.log.Timber
import javax.inject.Inject

@AndroidEntryPoint
class SalawatReminderReceiver : BroadcastReceiver() {

    @Inject
    lateinit var settingsRepository: SettingsRepository

    @Inject
    lateinit var salawatRandomScheduler: SalawatRandomScheduler

    @Inject
    lateinit var prayerNotifier: PrayerNotifier

    @Inject
    lateinit var audioCoordinator: SakinahAudioCoordinator

    override fun onReceive(context: Context, intent: Intent) {
        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                if (settingsRepository.isSalawatRemindersEnabled()) {
                    // Schedule the next interval immediately so cadence never breaks
                    salawatRandomScheduler.rescheduleAll()
                    settingsRepository.recordSalawatTrigger(System.currentTimeMillis())

                    if (!audioCoordinator.preCheckShortStart(ShortKind.SALAWAT)) {
                        Timber.i(
                            "Suppressed Salawat reminder (deferredSalawat=%s)",
                            audioCoordinator.hasDeferredSalawat
                        )
                        return@launch
                    }

                    val assetPath = ReminderAudioService.resolveAssetPath(
                        type = ReminderAudioService.TYPE_SALAWAT,
                        prayer = null
                    )
                    val title = ReminderAudioService.resolveNotificationTitle(
                        context = context,
                        type = ReminderAudioService.TYPE_SALAWAT,
                        prayer = null
                    )
                    val body = ReminderAudioService.resolveReminderText(
                        context = context,
                        type = ReminderAudioService.TYPE_SALAWAT,
                        prayer = null
                    )
                    val color = PrayerColors.argbForSalawat()

                    if (assetPath != null) {
                        try {
                            ContextCompat.startForegroundService(
                                context,
                                ReminderAudioService.playAssetIntent(
                                    context = context,
                                    assetPath = assetPath,
                                    title = title,
                                    body = body,
                                    color = color,
                                    tag = "salawat",
                                    suppressAlertNotification = false
                                )
                            )
                        } catch (err: Exception) {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                                err is ForegroundServiceStartNotAllowedException
                            ) {
                                Timber.e(err, "Foreground service blocked for Salawat reminder")
                            } else {
                                Timber.e(err, "Failed starting ReminderAudioService for Salawat")
                            }
                            runCatching { settingsRepository.recordAlarmError("SalawatFGS: ${err.message}") }
                            prayerNotifier.notifySalawat()
                        }
                    } else {
                        prayerNotifier.notifySalawat()
                    }
                }
            } catch (err: Exception) {
                Timber.w(err, "Error handling SalawatReminderReceiver")
                runCatching { settingsRepository.recordAlarmError("Salawat: ${err.message}") }
            } finally {
                runCatching { pendingResult.finish() }
            }
        }
    }
}
