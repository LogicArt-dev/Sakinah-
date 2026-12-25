package com.logicart.sakinah.core.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.logicart.sakinah.core.data.prefs.SalawatIntensity
import com.logicart.sakinah.core.data.prefs.SettingsRepository
import com.logicart.sakinah.main.MainActivity
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import timber.log.Timber
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.random.Random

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

        val intensity = settingsRepository.getSalawatIntensity()
        val (startHour, endHour) = settingsRepository.getSalawatHours()
        val zone = ZoneId.systemDefault()
        val nowMillis = System.currentTimeMillis()
        val today = LocalDate.now(zone)

        val nextTriggerMillis = findNextTriggerMillis(
            nowMillis = nowMillis,
            date = today,
            zone = zone,
            intensity = intensity,
            startHour = startHour,
            endHour = endHour
        )

        val pending = createPendingIntent()
        val showIntent = PendingIntent.getActivity(
            context,
            SHOW_INTENT_REQUEST_CODE,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        try {
            manager.setAlarmClock(
                AlarmManager.AlarmClockInfo(nextTriggerMillis, showIntent),
                pending
            )
            Timber.d("Scheduled next Salawat reminder at %d (intensity=%s)", nextTriggerMillis, intensity)
        } catch (err: SecurityException) {
            Timber.w(err, "setAlarmClock denied for Salawat; falling back to setAndAllowWhileIdle")
            manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, nextTriggerMillis, pending)
        }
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

        fun computeDailySlots(
            date: LocalDate,
            zone: ZoneId,
            intensity: SalawatIntensity,
            startHour: Int,
            endHour: Int,
            random: Random = Random.Default
        ): List<Long> {
            val safeStart = startHour.coerceIn(0, 22)
            val safeEnd = endHour.coerceIn(safeStart + 1, 23)
            val windowStartMillis = date.atTime(safeStart, 0).atZone(zone).toInstant().toEpochMilli()
            val windowEndMillis = date.atTime(safeEnd, 0).atZone(zone).toInstant().toEpochMilli()
            val count = intensity.dailyCount.coerceAtLeast(1)
            val totalMillis = (windowEndMillis - windowStartMillis).coerceAtLeast(count.toLong())
            val slotWidth = (totalMillis / count).coerceAtLeast(1L)

            return (0 until count).map { index ->
                val slotStart = windowStartMillis + (index * slotWidth)
                val offset = if (slotWidth > 1L) random.nextLong(0L, slotWidth) else 0L
                (slotStart + offset).coerceAtMost(windowEndMillis)
            }.sorted()
        }

        fun findNextTriggerMillis(
            nowMillis: Long,
            date: LocalDate,
            zone: ZoneId,
            intensity: SalawatIntensity,
            startHour: Int,
            endHour: Int,
            random: Random = Random.Default
        ): Long {
            val todaySlots = computeDailySlots(date, zone, intensity, startHour, endHour, random)
            val upcomingToday = todaySlots.firstOrNull { it > nowMillis }
            if (upcomingToday != null) return upcomingToday

            val tomorrowSlots = computeDailySlots(
                date.plusDays(1),
                zone,
                intensity,
                startHour,
                endHour,
                random
            )
            return tomorrowSlots.first()
        }
    }
}
