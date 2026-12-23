package com.logicart.sakinah.core.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.logicart.sakinah.core.data.prefs.SettingsRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import timber.log.Timber
import java.time.LocalDateTime
import java.time.ZoneId
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DailyDhikrScheduler @Inject constructor(
    @ApplicationContext private val context: Context,
    private val settingsRepository: SettingsRepository
) {
    private val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager
    private val requestCode = 5001

    suspend fun rescheduleAll() = withContext(Dispatchers.IO) {
        cancel()
        if (!settingsRepository.isDailyDhikrEnabled()) return@withContext
        val (hour, minute) = settingsRepository.getDailyDhikrTime()
        val now = LocalDateTime.now()
        var next = now.toLocalDate().atTime(hour, minute)
        if (!next.isAfter(now)) next = next.plusDays(1)
        scheduleAt(next)
        Timber.d("Scheduled Daily Dhikr alarm for %s", next)
    }

    suspend fun scheduleNextDay() = withContext(Dispatchers.IO) {
        if (!settingsRepository.isDailyDhikrEnabled()) return@withContext
        val (hour, minute) = settingsRepository.getDailyDhikrTime()
        val tomorrow = LocalDateTime.now().toLocalDate().plusDays(1).atTime(hour, minute)
        scheduleAt(tomorrow)
        Timber.d("Scheduled next-day Daily Dhikr alarm for %s", tomorrow)
    }

    private fun scheduleAt(time: LocalDateTime) {
        val manager = alarmManager ?: return
        val millis = time.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        val intent = Intent(context, DailyDhikrReceiver::class.java)
        val pi = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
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

    fun cancel() {
        val manager = alarmManager ?: return
        val intent = Intent(context, DailyDhikrReceiver::class.java)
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
