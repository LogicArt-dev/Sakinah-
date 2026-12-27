package com.logicart.sakinah.core.notifications

import android.app.ForegroundServiceStartNotAllowedException
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.PowerManager
import androidx.core.content.ContextCompat
import com.logicart.sakinah.core.audio.AdhanAudioPolicy
import com.logicart.sakinah.core.audio.ReminderAudioService
import com.logicart.sakinah.core.audio.SakinahAudioCoordinator
import com.logicart.sakinah.core.audio.ShortKind
import com.logicart.sakinah.core.data.prefs.SettingsRepository
import com.logicart.sakinah.core.prayer.PrayerName
import com.logicart.sakinah.core.utils.IslamicDateHelper
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import timber.log.Timber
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
        val extraMinutes = intent.getIntExtra(EXTRA_MINUTES_BEFORE, 0)
        val targetPrayerMs = intent.getLongExtra(EXTRA_TARGET_TIME_MS, 0L)
        val pendingResult = goAsync()

        val powerManager = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
        val wakeLock = powerManager?.newWakeLock(
            PowerManager.PARTIAL_WAKE_LOCK,
            RECEIVER_WAKELOCK_TAG
        )?.apply {
            setReferenceCounted(false)
            runCatching { acquire(RECEIVER_WAKELOCK_TIMEOUT_MS) }
        }

        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val isEnabled = if (prayer == "QIYAM") {
                    settingsRepository.isPrepQiyamEnabled()
                } else {
                    val parsed = runCatching { PrayerName.valueOf(prayer) }.getOrNull()
                    if (parsed != null) {
                        settingsRepository.getPerPrayerSettings(parsed).preReminderEnabled
                    } else {
                        false
                    }
                }
                if (isEnabled) {
                    val minutesBefore = if (extraMinutes > 0) {
                        extraMinutes
                    } else if (prayer == "QIYAM") {
                        settingsRepository.getPrepQiyamLeadMinutes()
                    } else {
                        val parsed = runCatching { PrayerName.valueOf(prayer) }.getOrNull()
                        if (parsed != null) settingsRepository.getPerPrayerSettings(parsed).preReminderMinutes else 15
                    }
                    dispatchPrePrayerReminder(
                        context = context,
                        prayer = prayer,
                        minutesBefore = minutesBefore,
                        targetPrayerTimeMs = targetPrayerMs,
                        settingsRepository = settingsRepository,
                        prayerNotifier = prayerNotifier
                    )
                    preparationReminderScheduler.rescheduleAll()
                }
            } catch (err: Exception) {
                Timber.w(err, "Error handling PreparationReminderReceiver for %s", prayer)
                runCatching { settingsRepository.recordAlarmError("Prep $prayer: ${err.message}") }
            } finally {
                runCatching {
                    if (wakeLock?.isHeld == true) {
                        wakeLock.release()
                    }
                }
                runCatching { pendingResult.finish() }
            }
        }
    }

    companion object {
        const val EXTRA_PRAYER = "extra_prayer"
        const val EXTRA_MINUTES_BEFORE = "extra_minutes_before"
        const val EXTRA_TARGET_TIME_MS = "extra_target_time_ms"
        private const val DEDUP_WINDOW_MS = 90_000L
        private const val RECEIVER_WAKELOCK_TAG = "sakinah:prep_receiver"
        private const val RECEIVER_WAKELOCK_TIMEOUT_MS = 10_000L

        suspend fun dispatchPrePrayerReminder(
            context: Context,
            prayer: String,
            minutesBefore: Int,
            targetPrayerTimeMs: Long,
            settingsRepository: SettingsRepository,
            prayerNotifier: PrayerNotifier
        ) {
            val now = System.currentTimeMillis()
            val (lastPrayer, lastMs) = settingsRepository.getLastPrepTriggerInfo()
            if (lastPrayer == prayer && (now - lastMs) in 0L..DEDUP_WINDOW_MS) {
                Timber.d("Skipping duplicate pre-prayer reminder for %s within dedup window", prayer)
                return
            }
            settingsRepository.recordPrepTrigger(prayer, now)

            val isFriday = IslamicDateHelper.isFriday()
            val assetPath = ReminderAudioService.resolveAssetPath(
                type = ReminderAudioService.TYPE_PREP,
                prayer = prayer,
                isFriday = isFriday
            )
            val title = ReminderAudioService.resolveNotificationTitle(
                context = context,
                type = ReminderAudioService.TYPE_PREP,
                prayer = prayer,
                isFriday = isFriday
            )
            val body = ReminderAudioService.resolveReminderText(
                context = context,
                type = ReminderAudioService.TYPE_PREP,
                prayer = prayer,
                isFriday = isFriday
            )
            val color = ReminderAudioService.resolveColorFor(ReminderAudioService.TYPE_PREP, prayer)
            val effectiveTargetMs = if (targetPrayerTimeMs > now) {
                targetPrayerTimeMs
            } else {
                now + minutesBefore.coerceAtLeast(1) * 60_000L
            }
            val linkedNotificationId = PrayerNotifier.prePrayerNotificationId(prayer)

            // 1. Start ReminderAudioService via foreground service FIRST (holds audio WakeLock)
            val audioAllowed = SakinahAudioCoordinator.getIfInitialized()
                ?.preCheckShortStart(ShortKind.PRE_PRAYER) ?: true
            if (audioAllowed && assetPath != null && !AdhanAudioPolicy.isCallActive(context)) {
                try {
                    ContextCompat.startForegroundService(
                        context,
                        ReminderAudioService.playAssetIntent(
                            context = context,
                            assetPath = assetPath,
                            title = title,
                            body = body,
                            color = color,
                            tag = "prep_$prayer",
                            suppressAlertNotification = true,
                            cancelNotificationId = linkedNotificationId
                        )
                    )
                } catch (err: Exception) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                        err is ForegroundServiceStartNotAllowedException
                    ) {
                        Timber.e(err, "Foreground service blocked for prep reminder %s", prayer)
                    } else {
                        Timber.e(err, "Failed starting ReminderAudioService for prep %s", prayer)
                    }
                    runCatching { settingsRepository.recordAlarmError("PrepFGS $prayer: ${err.message}") }
                }
            }

            // 2. Post HIGH-importance full-screen "Muezzin Electronic" alarm notification
            val fullScreenIntent = prayerNotifier.notifyPrePrayerFullscreen(
                prayer = prayer,
                minutesBefore = minutesBefore,
                targetPrayerTimeMs = effectiveTargetMs,
                assetPath = assetPath.orEmpty(),
                isFriday = isFriday
            )

            // 3. When awake/unlocked over other apps (or if full-screen notification intent was not yet granted)
            //    launch Activity directly where Android permits (overlay permission / pre-Android Q),
            //    without crashing if BAL is restricted.
            if (fullScreenIntent != null && FullScreenIntentHelper.canLaunchActivityOverOtherApps(context)) {
                val shouldLaunchDirectly = !FullScreenIntentHelper.isScreenLockedOrOff(context) ||
                    !FullScreenIntentHelper.canUseFullScreenIntent(context)
                if (shouldLaunchDirectly) {
                    runCatching {
                        context.startActivity(fullScreenIntent)
                    }.onFailure { err ->
                        Timber.w(err, "Direct pre-prayer screen launch blocked; relying on notification intent")
                    }
                }
            }
        }
    }
}
