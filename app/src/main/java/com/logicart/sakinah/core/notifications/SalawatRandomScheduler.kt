package com.logicart.sakinah.core.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.logicart.sakinah.core.data.prefs.SettingsRepository
import com.logicart.sakinah.main.MainActivity
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import timber.log.Timber
import java.time.Instant
import java.time.ZoneId
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SalawatRandomScheduler @Inject constructor(
    @ApplicationContext private val context: Context,
    private val settingsRepository: SettingsRepository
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
        val (startHour, endHour) = settingsRepository.getSalawatHours()
        val zone = ZoneId.systemDefault()
        val nowMillis = System.currentTimeMillis()

        val nextTriggerMillis = findNextTriggerMillis(
            nowMillis = nowMillis,
            zone = zone,
            intervalMinutes = intervalMinutes,
            startHour = startHour,
            endHour = endHour
        )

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
            "Scheduled next Salawat reminder at %d (intervalMinutes=%d, window=%d..%d)",
            nextTriggerMillis,
            intervalMinutes,
            startHour,
            endHour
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

        fun findNextTriggerMillis(
            nowMillis: Long,
            zone: ZoneId,
            intervalMinutes: Int,
            startHour: Int,
            endHour: Int
        ): Long {
            val safeStart = startHour.coerceIn(0, 22)
            val safeEnd = endHour.coerceIn(safeStart + 1, 23)
            val safeInterval = intervalMinutes.coerceIn(3, 60).toLong()

            val nowZdt = Instant.ofEpochMilli(nowMillis).atZone(zone)
            val today = nowZdt.toLocalDate()
            val windowStart = today.atTime(safeStart, 0).atZone(zone)
            val windowEnd = today.atTime(safeEnd, 0).atZone(zone)

            if (nowZdt.isBefore(windowStart)) {
                return windowStart.toInstant().toEpochMilli()
            }

            if (!nowZdt.isBefore(windowEnd)) {
                return today.plusDays(1).atTime(safeStart, 0).atZone(zone).toInstant().toEpochMilli()
            }

            val candidate = nowZdt.plusMinutes(safeInterval)
            return if (!candidate.isAfter(windowEnd)) {
                candidate.toInstant().toEpochMilli()
            } else {
                today.plusDays(1).atTime(safeStart, 0).atZone(zone).toInstant().toEpochMilli()
            }
        }
    }
}
