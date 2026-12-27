package com.logicart.sakinah.core.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.logicart.sakinah.core.data.prefs.SettingsRepository
import com.logicart.sakinah.core.prayer.PrayerEngine
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import timber.log.Timber
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SalawatRandomScheduler @Inject constructor(
    @ApplicationContext private val context: Context,
    private val settingsRepository: SettingsRepository,
    private val prayerEngine: PrayerEngine
) {
    private val mutex = Mutex()
    private val alarmManager: AlarmManager?
        get() = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager

    suspend fun rescheduleAll() = mutex.withLock {
        val manager = alarmManager ?: return@withLock
        cancelLocked(manager)

        if (!settingsRepository.isSalawatRemindersEnabled()) {
            Timber.d("Salawat reminders disabled; alarm cleared")
            return@withLock
        }

        val intervalMinutes = settingsRepository.getSalawatIntervalMinutes()
        val mode = settingsRepository.getSalawatStartMode()
        val (startHour, endHour) = settingsRepository.getSalawatHours()
        val zone = ZoneId.systemDefault()
        val nowMillis = System.currentTimeMillis()
        val today = Instant.ofEpochMilli(nowMillis).atZone(zone).toLocalDate()

        val nextTriggerMillis = if (mode == SettingsRepository.SALAWAT_MODE_BEFORE_FAJR_30) {
            val loc = settingsRepository.getCurrentLocation()
            val lat = loc?.latitude ?: CAIRO_LAT
            val lng = loc?.longitude ?: CAIRO_LNG
            val method = settingsRepository.getCurrentMethod()
            val madhab = settingsRepository.getCurrentMadhab()
            val todayFajr = prayerEngine.calculate(lat, lng, today, method, madhab).fajr
            val tomorrowFajr = prayerEngine.calculate(lat, lng, today.plusDays(1), method, madhab).fajr
            findNextTriggerMillisForWindow(
                nowMillis = nowMillis,
                zone = zone,
                intervalMinutes = intervalMinutes,
                todayStart = todayFajr.minusMinutes(BEFORE_FAJR_OFFSET_MINUTES).toLocalTime(),
                tomorrowStart = tomorrowFajr.minusMinutes(BEFORE_FAJR_OFFSET_MINUTES).toLocalTime(),
                endHour = endHour
            )
        } else {
            findNextTriggerMillis(
                nowMillis = nowMillis,
                zone = zone,
                intervalMinutes = intervalMinutes,
                startHour = startHour,
                endHour = endHour
            )
        }

        val pending = createPendingIntent()
        AlarmSchedulingUtils.scheduleReliableAlarm(
            context = context,
            alarmManager = manager,
            triggerAtMillis = nextTriggerMillis,
            operation = pending,
            showIntentRequestCode = SHOW_INTENT_REQUEST_CODE,
            tag = "Salawat"
        )
        Timber.d(
            "Scheduled next Salawat reminder at %d (mode=%s, intervalMinutes=%d, window=%d..%d)",
            nextTriggerMillis,
            mode,
            intervalMinutes,
            startHour,
            endHour
        )
    }

    suspend fun isWithinActiveHours(nowMillis: Long = System.currentTimeMillis()): Boolean {
        val mode = settingsRepository.getSalawatStartMode()
        val (startHour, endHour) = settingsRepository.getSalawatHours()
        val zone = ZoneId.systemDefault()
        val today = Instant.ofEpochMilli(nowMillis).atZone(zone).toLocalDate()
        val todayStart = if (mode == SettingsRepository.SALAWAT_MODE_BEFORE_FAJR_30) {
            val loc = settingsRepository.getCurrentLocation()
            val lat = loc?.latitude ?: CAIRO_LAT
            val lng = loc?.longitude ?: CAIRO_LNG
            val method = settingsRepository.getCurrentMethod()
            val madhab = settingsRepository.getCurrentMadhab()
            prayerEngine.calculate(lat, lng, today, method, madhab)
                .fajr.minusMinutes(BEFORE_FAJR_OFFSET_MINUTES).toLocalTime()
        } else {
            LocalTime.of(startHour.coerceIn(0, 22), 0)
        }
        return isWithinActiveWindow(
            nowMillis = nowMillis,
            zone = zone,
            todayStart = todayStart,
            endHour = endHour
        )
    }

    suspend fun cancel() = mutex.withLock {
        val manager = alarmManager ?: return@withLock
        cancelLocked(manager)
    }

    private fun cancelLocked(manager: AlarmManager) {
        val existing = PendingIntent.getBroadcast(
            context,
            REQUEST_CODE,
            Intent(context, SalawatReminderReceiver::class.java),
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (existing != null) {
            manager.cancel(existing)
            existing.cancel()
        }
    }

    private fun createPendingIntent(): PendingIntent {
        val intent = Intent(context, SalawatReminderReceiver::class.java)
        return PendingIntent.getBroadcast(
            context,
            REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    companion object {
        private const val REQUEST_CODE = 6000
        private const val SHOW_INTENT_REQUEST_CODE = 6099
        const val BEFORE_FAJR_OFFSET_MINUTES = 30L
        private const val CAIRO_LAT = 30.0444
        private const val CAIRO_LNG = 31.2357

        fun isWithinActiveWindow(
            nowMillis: Long,
            zone: ZoneId,
            todayStart: LocalTime,
            endHour: Int
        ): Boolean {
            val safeEnd = endHour.coerceIn(1, 23)
            val nowZdt = Instant.ofEpochMilli(nowMillis).atZone(zone)
            val today = nowZdt.toLocalDate()
            val windowStart = today.atTime(todayStart).atZone(zone)
            val windowEnd = today.atTime(safeEnd, 0).atZone(zone)
            return !nowZdt.isBefore(windowStart) && !nowZdt.isAfter(windowEnd)
        }

        fun findNextTriggerMillis(
            nowMillis: Long,
            zone: ZoneId,
            intervalMinutes: Int,
            startHour: Int,
            endHour: Int
        ): Long {
            val safeStart = startHour.coerceIn(0, 22)
            val safeEnd = endHour.coerceIn(safeStart + 1, 23)
            val startTime = LocalTime.of(safeStart, 0)
            return findNextTriggerMillisForWindow(
                nowMillis = nowMillis,
                zone = zone,
                intervalMinutes = intervalMinutes,
                todayStart = startTime,
                tomorrowStart = startTime,
                endHour = safeEnd
            )
        }

        fun findNextTriggerMillisForWindow(
            nowMillis: Long,
            zone: ZoneId,
            intervalMinutes: Int,
            todayStart: LocalTime,
            tomorrowStart: LocalTime,
            endHour: Int
        ): Long {
            val safeEnd = endHour.coerceIn(1, 23)
            val safeInterval = intervalMinutes.coerceIn(3, 60).toLong()

            val nowZdt = Instant.ofEpochMilli(nowMillis).atZone(zone)
            val today = nowZdt.toLocalDate()
            val windowStart = today.atTime(todayStart).atZone(zone)
            val windowEnd = today.atTime(safeEnd, 0).atZone(zone)
            val nextDayStart = today.plusDays(1).atTime(tomorrowStart).atZone(zone)

            if (nowZdt.isBefore(windowStart)) {
                return windowStart.toInstant().toEpochMilli()
            }

            if (!nowZdt.isBefore(windowEnd)) {
                return nextDayStart.toInstant().toEpochMilli()
            }

            val candidate = nowZdt.plusMinutes(safeInterval)
            return if (!candidate.isAfter(windowEnd)) {
                candidate.toInstant().toEpochMilli()
            } else {
                nextDayStart.toInstant().toEpochMilli()
            }
        }
    }
}
