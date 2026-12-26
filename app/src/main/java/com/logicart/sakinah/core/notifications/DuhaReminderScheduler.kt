package com.logicart.sakinah.core.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.logicart.sakinah.core.data.prefs.SettingsRepository
import com.logicart.sakinah.core.prayer.PrayerEngine
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import timber.log.Timber
import java.time.LocalDateTime
import java.time.ZoneId
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DuhaReminderScheduler @Inject constructor(
    @ApplicationContext private val context: Context,
    private val settingsRepository: SettingsRepository,
    private val prayerEngine: PrayerEngine
) {
    private val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager
    private val requestCode = 5601

    suspend fun rescheduleAll() = withContext(Dispatchers.IO) {
        cancel()
        if (!settingsRepository.isDuhaReminderEnabled()) return@withContext

        val loc = settingsRepository.getCurrentLocation() ?: return@withContext
        val method = settingsRepository.getCurrentMethod()
        val madhab = settingsRepository.getCurrentMadhab()
        val now = LocalDateTime.now()

        val todayDuha = prayerEngine.calculate(
            latitude = loc.latitude,
            longitude = loc.longitude,
            date = now.toLocalDate(),
            method = method,
            madhab = madhab
        ).duhaStart

        val next = if (todayDuha.isAfter(now)) {
            todayDuha
        } else {
            prayerEngine.calculate(
                latitude = loc.latitude,
                longitude = loc.longitude,
                date = now.toLocalDate().plusDays(1),
                method = method,
                madhab = madhab
            ).duhaStart
        }

        scheduleAt(next)
        Timber.d("Scheduled Duha reminder for %s", next)
    }

    suspend fun scheduleNextDay() = withContext(Dispatchers.IO) {
        if (!settingsRepository.isDuhaReminderEnabled()) return@withContext
        val loc = settingsRepository.getCurrentLocation() ?: return@withContext
        val method = settingsRepository.getCurrentMethod()
        val madhab = settingsRepository.getCurrentMadhab()

        val tomorrowDuha = prayerEngine.calculate(
            latitude = loc.latitude,
            longitude = loc.longitude,
            date = LocalDateTime.now().toLocalDate().plusDays(1),
            method = method,
            madhab = madhab
        ).duhaStart

        scheduleAt(tomorrowDuha)
        Timber.d("Scheduled next-day Duha reminder for %s", tomorrowDuha)
    }

    private fun scheduleAt(time: LocalDateTime) {
        val manager = alarmManager ?: return
        val millis = time.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        val intent = Intent(context, DuhaReminderReceiver::class.java)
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
            tag = "DuhaReminder"
        )
    }

    fun cancel() {
        val manager = alarmManager ?: return
        val intent = Intent(context, DuhaReminderReceiver::class.java)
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
    }
}
