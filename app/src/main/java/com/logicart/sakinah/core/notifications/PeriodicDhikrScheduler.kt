package com.logicart.sakinah.core.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.logicart.sakinah.core.data.prefs.SettingsRepository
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
class PeriodicDhikrScheduler @Inject constructor(
    @ApplicationContext private val context: Context,
    private val settingsRepository: SettingsRepository
) {
    private val mutex = Mutex()
    private val alarmManager: AlarmManager?
        get() = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager

    suspend fun rescheduleAll() = mutex.withLock {
        val manager = alarmManager ?: return@withLock
        cancelLocked(manager)

        val settings = settingsRepository.getPeriodicDhikrSettings()
        if (!settings.enabled) {
            Timber.d("Periodic Dhikr reminders disabled; alarm cleared")
            return@withLock
        }

        val zone = ZoneId.systemDefault()
        val nowMillis = System.currentTimeMillis()
        val nextTriggerMillis = findNextTriggerMillis(
            nowMillis = nowMillis,
            zone = zone,
            intervalMinutes = settings.intervalMinutes,
            startHour = settings.startHour,
            endHour = settings.endHour
        )

        val pending = createAlarmPendingIntent()
        AlarmSchedulingUtils.scheduleReliableAlarm(
            context = context,
            alarmManager = manager,
            triggerAtMillis = nextTriggerMillis,
            operation = pending,
            showIntentRequestCode = SHOW_INTENT_REQUEST_CODE,
            tag = "PeriodicDhikr"
        )
        Timber.d(
            "Scheduled next Periodic Dhikr reminder at %d (interval=%dm, window=%d..%d)",
            nextTriggerMillis,
            settings.intervalMinutes,
            settings.startHour,
            settings.endHour
        )
    }

    suspend fun scheduleSnooze(snoozeMinutes: Int = DEFAULT_SNOOZE_MINUTES) = mutex.withLock {
        val manager = alarmManager ?: return@withLock
        val triggerAtMillis = computeSnoozeMillis(System.currentTimeMillis(), snoozeMinutes)
        val pending = createSnoozePendingIntent()
        AlarmSchedulingUtils.scheduleReliableAlarm(
            context = context,
            alarmManager = manager,
            triggerAtMillis = triggerAtMillis,
            operation = pending,
            showIntentRequestCode = SHOW_INTENT_REQUEST_CODE,
            tag = "PeriodicDhikrSnooze"
        )
        Timber.d("Scheduled Periodic Dhikr snooze in %d minutes", snoozeMinutes)
    }

    suspend fun isWithinActiveHours(nowMillis: Long = System.currentTimeMillis()): Boolean {
        val settings = settingsRepository.getPeriodicDhikrSettings()
        return isWithinActiveWindow(
            nowMillis = nowMillis,
            zone = ZoneId.systemDefault(),
            startHour = settings.startHour,
            endHour = settings.endHour
        )
    }

    suspend fun cancel() = mutex.withLock {
        val manager = alarmManager ?: return@withLock
        cancelLocked(manager)
    }

    private fun cancelLocked(manager: AlarmManager) {
        val mainExisting = PendingIntent.getBroadcast(
            context,
            REQUEST_CODE,
            Intent(context, PeriodicDhikrReceiver::class.java).setAction(PeriodicDhikrReceiver.ACTION_ALARM),
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        mainExisting?.let {
            manager.cancel(it)
            it.cancel()
        }
        val snoozeExisting = PendingIntent.getBroadcast(
            context,
            SNOOZE_REQUEST_CODE,
            Intent(context, PeriodicDhikrReceiver::class.java).setAction(PeriodicDhikrReceiver.ACTION_ALARM),
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        snoozeExisting?.let {
            manager.cancel(it)
            it.cancel()
        }
    }

    private fun createAlarmPendingIntent(): PendingIntent {
        val intent = Intent(context, PeriodicDhikrReceiver::class.java).apply {
            action = PeriodicDhikrReceiver.ACTION_ALARM
        }
        return PendingIntent.getBroadcast(
            context,
            REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun createSnoozePendingIntent(): PendingIntent {
        val intent = Intent(context, PeriodicDhikrReceiver::class.java).apply {
            action = PeriodicDhikrReceiver.ACTION_ALARM
        }
        return PendingIntent.getBroadcast(
            context,
            SNOOZE_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    companion object {
        const val REQUEST_CODE = 6600
        const val SNOOZE_REQUEST_CODE = 6601
        private const val SHOW_INTENT_REQUEST_CODE = 6699
        const val DEFAULT_SNOOZE_MINUTES = 15

        fun computeSnoozeMillis(nowMillis: Long, snoozeMinutes: Int = DEFAULT_SNOOZE_MINUTES): Long {
            val safe = snoozeMinutes.coerceIn(5, 60).toLong()
            return nowMillis + safe * 60_000L
        }

        fun isWithinActiveWindow(
            nowMillis: Long,
            zone: ZoneId,
            startHour: Int,
            endHour: Int
        ): Boolean {
            val safeStart = startHour.coerceIn(0, 22)
            val safeEnd = endHour.coerceIn(safeStart + 1, 23)
            val nowZdt = Instant.ofEpochMilli(nowMillis).atZone(zone)
            val today = nowZdt.toLocalDate()
            val windowStart = today.atTime(LocalTime.of(safeStart, 0)).atZone(zone)
            val windowEnd = today.atTime(LocalTime.of(safeEnd, 0)).atZone(zone)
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
            val safeInterval = intervalMinutes.coerceIn(15, 120).toLong()
            val startTime = LocalTime.of(safeStart, 0)

            val nowZdt = Instant.ofEpochMilli(nowMillis).atZone(zone)
            val today = nowZdt.toLocalDate()
            val windowStart = today.atTime(startTime).atZone(zone)
            val windowEnd = today.atTime(safeEnd, 0).atZone(zone)
            val nextDayStart = today.plusDays(1).atTime(startTime).atZone(zone)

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
