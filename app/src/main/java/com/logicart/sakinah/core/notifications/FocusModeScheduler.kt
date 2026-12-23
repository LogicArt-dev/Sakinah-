package com.logicart.sakinah.core.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.logicart.sakinah.core.data.prefs.SettingsRepository
import com.logicart.sakinah.core.prayer.PrayerEngine
import com.logicart.sakinah.core.prayer.PrayerName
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

            cancelAllLocked(manager, cancelEndAlarm)

            val enabled = settingsRepository.isFocusModeEnabled()
            if (!enabled) return@withLock
            if (!FocusModeHelper.hasPermission(context)) return@withLock

            val method = settingsRepository.getCurrentMethod()
            val madhab = settingsRepository.getCurrentMadhab()
            val loc = settingsRepository.getCurrentLocation()
            val lat = loc?.latitude ?: 30.0444
            val lng = loc?.longitude ?: 31.2357

            val now = LocalDateTime.now()
            val today = now.toLocalDate()

            var scheduled = 0
            for (dayOffset in 0L..1L) {
                val date = today.plusDays(dayOffset)
                val times = prayerEngine.calculate(lat, lng, date, method, madhab)
                val prayers = listOf(
                    PrayerName.FAJR to times.fajr,
                    PrayerName.DHUHR to times.dhuhr,
                    PrayerName.ASR to times.asr,
                    PrayerName.MAGHRIB to times.maghrib,
                    PrayerName.ISHA to times.isha
                )
                for ((prayer, time) in prayers) {
                    if (!time.isAfter(now)) continue
                    scheduleStart(manager, prayer, time, dayOffset.toInt())
                    scheduled++
                }
            }
            Timber.d("Scheduled %d Focus Mode start alarms", scheduled)
        }
    }

    private fun scheduleStart(
        manager: AlarmManager,
        prayer: PrayerName,
        time: LocalDateTime,
        dayOffset: Int
    ) {
        val baseCode = basePrayerCodes[prayer] ?: return
        // Use distinct request codes per day (today: 4001..4005, tomorrow: 4011..4015)
        // so tomorrow's alarm does not overwrite today's pending alarm.
        val requestCode = baseCode + (dayOffset * 10)
        val millis = time.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        val intent = Intent(context, FocusModeStartReceiver::class.java).apply {
            putExtra(FocusModeStartReceiver.EXTRA_PRAYER_NAME, prayer.name)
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
        for (dayOffset in 0..1) {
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
     * Schedule DND to turn off after N minutes.
     * Called by FocusModeStartReceiver after activating DND.
     */
    fun scheduleEnd(durationMinutes: Int) {
        val manager = alarmManager ?: return
        val endTime = LocalDateTime.now().plusMinutes(durationMinutes.toLong())
        val millis = endTime.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        val intent = Intent(context, FocusModeEndReceiver::class.java)
        val pi = PendingIntent.getBroadcast(
            context,
            END_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        scheduleExactOrFallback(manager, millis, pi)
    }

    private fun scheduleExactOrFallback(
        manager: AlarmManager,
        millis: Long,
        pi: PendingIntent
    ) {
        try {
            if (ExactAlarmHelper.canScheduleExact(context)) {
                manager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, millis, pi)
            } else {
                manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, millis, pi)
            }
        } catch (_: SecurityException) {
            manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, millis, pi)
        }
    }

    companion object {
        private const val END_REQUEST_CODE = 4100
    }
}
