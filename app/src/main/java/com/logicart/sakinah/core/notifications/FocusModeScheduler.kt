package com.logicart.sakinah.core.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.logicart.sakinah.core.data.prefs.SettingsRepository
import com.logicart.sakinah.core.prayer.PrayerEngine
import com.logicart.sakinah.core.prayer.PrayerName
import com.logicart.sakinah.main.MainActivity
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import timber.log.Timber
import java.time.LocalDateTime
import java.time.ZoneId
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FocusModeScheduler @Inject constructor(
    @ApplicationContext private val context: Context,
    private val settingsRepository: SettingsRepository,
    private val prayerEngine: PrayerEngine
) {
    private val mutex = Mutex()
    private val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager

    private val basePrayerCodes = mapOf(
        PrayerName.FAJR to 4001,
        PrayerName.DHUHR to 4002,
        PrayerName.ASR to 4003,
        PrayerName.MAGHRIB to 4004,
        PrayerName.ISHA to 4005
    )

    suspend fun rescheduleAll(cancelEndAlarm: Boolean = true) = withContext(Dispatchers.IO) {
        mutex.withLock {
            val manager = alarmManager ?: run {
                Timber.w("AlarmManager unavailable; cannot schedule Focus Mode alarms")
                return@withLock
            }

            // Safety net: revert DND immediately if persisted end time already passed.
            FocusModeHelper.enforceAutoRevertIfExpired(context, settingsRepository)

            val nowEpochMs = System.currentTimeMillis()
            val activeEndMs = maxOf(
                settingsRepository.getFocusModeEndTimeMs(),
                settingsRepository.getDndManagedEndEpochMs()
            )
            val anyDndActive = settingsRepository.isFocusModeActive() ||
                settingsRepository.isFridayKhutbahDndActive() ||
                settingsRepository.isRamadanQiyamDndActive()
            val shouldCancelEnd = cancelEndAlarm && !(anyDndActive && activeEndMs > nowEpochMs)

            cancelAllLocked(manager, shouldCancelEnd)

            // If an active DND window is still running, keep its alarmClock end trigger armed.
            if (anyDndActive && activeEndMs > nowEpochMs) {
                scheduleEndAlarmClock(manager, activeEndMs)
            }

            val perPrayerConfigs = basePrayerCodes.keys.associateWith { prayer ->
                settingsRepository.getPerPrayerSettings(prayer)
            }
            if (perPrayerConfigs.values.none { it.focusModeEnabled }) return@withLock
            if (!FocusModeHelper.hasPermission(context)) {
                Timber.i("Focus Mode enabled for one or more prayers, but DND policy access is not granted")
                return@withLock
            }

            val method = settingsRepository.getCurrentMethod()
            val madhab = settingsRepository.getCurrentMadhab()
            val loc = settingsRepository.getCurrentLocation()
            val lat = loc?.latitude ?: 30.0444
            val lng = loc?.longitude ?: 31.2357

            val now = LocalDateTime.now()
            val today = now.toLocalDate()

            var scheduled = 0
            for (dayOffset in 0 until SCHEDULE_DAYS_AHEAD) {
                val date = today.plusDays(dayOffset.toLong())
                val times = prayerEngine.calculate(lat, lng, date, method, madhab)
                val prayers = listOf(
                    PrayerName.FAJR to times.fajr,
                    PrayerName.DHUHR to times.dhuhr,
                    PrayerName.ASR to times.asr,
                    PrayerName.MAGHRIB to times.maghrib,
                    PrayerName.ISHA to times.isha
                )
                for ((prayer, time) in prayers) {
                    val config = perPrayerConfigs[prayer] ?: continue
                    if (!config.focusModeEnabled) continue
                    if (!time.isAfter(now)) continue
                    val durationMinutes = config.focusModeDurationMinutes.coerceIn(5, 60)
                    scheduleStart(manager, prayer, time, dayOffset, durationMinutes)
                    scheduled++
                }
            }
            Timber.d("Scheduled %d per-prayer Focus Mode start alarms", scheduled)
        }
    }

    private fun scheduleStart(
        manager: AlarmManager,
        prayer: PrayerName,
        time: LocalDateTime,
        dayOffset: Int,
        durationMinutes: Int
    ) {
        val baseCode = basePrayerCodes[prayer] ?: return
        // Distinct request codes per prayer & day (4001..4065) so future days never overwrite earlier alarms.
        val requestCode = baseCode + (dayOffset * 10)
        val millis = time.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        val intent = Intent(context, FocusModeStartReceiver::class.java).apply {
            putExtra(FocusModeStartReceiver.EXTRA_PRAYER_NAME, prayer.name)
            putExtra(FocusModeStartReceiver.EXTRA_DURATION_MINUTES, durationMinutes)
        }
        val pi = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        scheduleExactOrFallback(manager, millis, pi)
    }

    fun cancelAll(cancelEndAlarm: Boolean = true) {
        val manager = alarmManager ?: return
        cancelAllLocked(manager, cancelEndAlarm)
    }

    private fun cancelAllLocked(manager: AlarmManager, cancelEndAlarm: Boolean) {
        for (dayOffset in 0 until SCHEDULE_DAYS_AHEAD) {
            for (baseCode in basePrayerCodes.values) {
                val requestCode = baseCode + (dayOffset * 10)
                val intent = Intent(context, FocusModeStartReceiver::class.java)
                val pi = PendingIntent.getBroadcast(
                    context,
                    requestCode,
                    intent,
                    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_NO_CREATE
                )
                pi?.let {
                    manager.cancel(it)
                    it.cancel()
                }
            }
        }
        if (cancelEndAlarm) {
            val endIntent = Intent(context, FocusModeEndReceiver::class.java)
            val endPi = PendingIntent.getBroadcast(
                context,
                END_REQUEST_CODE,
                endIntent,
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_NO_CREATE
            )
            endPi?.let {
                manager.cancel(it)
                it.cancel()
            }
        }
    }

    /**
     * Schedule DND to turn off after N minutes via setAlarmClock.
     */
    fun scheduleEnd(durationMinutes: Int) {
        val endTimeEpochMs = System.currentTimeMillis() +
            durationMinutes.coerceAtLeast(1).toLong() * 60_000L
        scheduleEndAt(endTimeEpochMs)
    }

    /**
     * Reliably schedules (or replaces) the Focus Mode end receiver at an exact epoch time
     * using AlarmManager.setAlarmClock so Doze/OEM throttling cannot strand DND ON.
     */
    fun scheduleEndAt(endTimeEpochMs: Long) {
        val manager = alarmManager ?: return
        val safeTrigger = maxOf(endTimeEpochMs, System.currentTimeMillis() + 1_000L)
        scheduleEndAlarmClock(manager, safeTrigger)
    }

    private fun scheduleEndAlarmClock(manager: AlarmManager, triggerAtMillis: Long) {
        val endIntent = Intent(context, FocusModeEndReceiver::class.java)
        val pi = PendingIntent.getBroadcast(
            context,
            END_REQUEST_CODE,
            endIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        runCatching { manager.cancel(pi) }

        val showIntent = PendingIntent.getActivity(
            context,
            SHOW_INTENT_REQUEST_CODE,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                val alarmClockInfo = AlarmManager.AlarmClockInfo(triggerAtMillis, showIntent)
                manager.setAlarmClock(alarmClockInfo, pi)
                Timber.d("FocusMode end alarm scheduled via setAlarmClock at %d", triggerAtMillis)
            } else {
                manager.setExact(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
            }
        } catch (se: SecurityException) {
            Timber.w(se, "setAlarmClock denied for FocusMode end; falling back to exact/idle alarm")
            runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    manager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
                } else {
                    manager.setExact(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
                }
            }.onFailure {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
                } else {
                    manager.set(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
                }
            }
        }
    }

    private fun scheduleExactOrFallback(
        manager: AlarmManager,
        millis: Long,
        pi: PendingIntent
    ) {
        AlarmSchedulingUtils.scheduleReliableAlarm(
            context = context,
            alarmManager = manager,
            triggerAtMillis = millis,
            operation = pi,
            showIntentRequestCode = SHOW_INTENT_REQUEST_CODE,
            tag = "FocusMode"
        )
    }

    companion object {
        const val SCHEDULE_DAYS_AHEAD = 7
        private const val END_REQUEST_CODE = 4100
        private const val SHOW_INTENT_REQUEST_CODE = 4199
    }
}
