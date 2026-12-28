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
import java.time.Clock
import java.time.LocalDateTime
import java.time.ZoneId
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SukunDailyScheduler @Inject constructor(
    @ApplicationContext private val context: Context,
    private val settingsRepository: SettingsRepository
) {
    private val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager
    private val requestCode = 5601

    suspend fun rescheduleAll() = rescheduleAll(Clock.systemDefaultZone())

    internal suspend fun rescheduleAll(clock: Clock) = withContext(Dispatchers.IO) {
        cancel()
        if (!settingsRepository.isSukunDailyNotifEnabled()) return@withContext
        val (hour, minute) = settingsRepository.getSukunDailyNotifTime()
        val now = LocalDateTime.now(clock)
        val next = computeNextAlarmTime(now, hour, minute)
        scheduleAt(next, clock.zone)
        Timber.d("Scheduled Daily Sukun alarm for %s", next)
    }

    suspend fun scheduleNextDay() = withContext(Dispatchers.IO) {
        if (!settingsRepository.isSukunDailyNotifEnabled()) return@withContext
        val (hour, minute) = settingsRepository.getSukunDailyNotifTime()
        val zone = ZoneId.systemDefault()
        val tomorrow = LocalDateTime.now(zone).toLocalDate().plusDays(1).atTime(hour, minute)
        scheduleAt(tomorrow, zone)
        Timber.d("Scheduled next-day Daily Sukun alarm for %s", tomorrow)
    }

    private fun scheduleAt(time: LocalDateTime, zone: ZoneId) {
        val manager = alarmManager ?: return
        val millis = time.atZone(zone).toInstant().toEpochMilli()
        val intent = Intent(context, SukunDailyReceiver::class.java)
        val pi = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        AlarmSchedulingUtils.scheduleReliableAlarm(
            context = context,
            alarmManager = manager,
            triggerAtMillis = millis,
            operation = pi,
            showIntentRequestCode = SHOW_INTENT_REQUEST_CODE,
            tag = "DailySukun"
        )
    }

    fun cancel() {
        val manager = alarmManager ?: return
        val intent = Intent(context, SukunDailyReceiver::class.java)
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

    companion object {
        private const val SHOW_INTENT_REQUEST_CODE = 5699

        internal fun computeNextAlarmTime(now: LocalDateTime, hour: Int, minute: Int): LocalDateTime {
            var next = now.toLocalDate().atTime(hour, minute)
            if (!next.isAfter(now)) next = next.plusDays(1)
            return next
        }
    }
}
