package com.logicart.sakinah.core.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.logicart.sakinah.core.data.prefs.SettingsRepository
import com.logicart.sakinah.core.prayer.PrayerEngine
import com.logicart.sakinah.core.prayer.PrayerName
import com.logicart.sakinah.main.MainActivity
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import timber.log.Timber
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PrayerAlarmScheduler @Inject constructor(
    @ApplicationContext private val context: Context,
    private val settingsRepository: SettingsRepository,
    private val prayerEngine: PrayerEngine
) {
    private val mutex = Mutex()
    private val alarmManager: AlarmManager?
        get() = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager

    suspend fun rescheduleAll() = mutex.withLock {
        val manager = alarmManager ?: run {
            Timber.w("AlarmManager unavailable; cannot schedule prayer alarms")
            return@withLock
        }

        cancelAllLocked(manager)

        val notificationsEnabled = settingsRepository.areNotificationsEnabled()
        val adhanAudioEnabled = settingsRepository.isAdhanAudioEnabled()
        if (!notificationsEnabled && !adhanAudioEnabled) {
            Timber.d("Both prayer notifications and Adhan audio disabled; alarms cleared")
            return@withLock
        }

        val location = settingsRepository.getCurrentLocation() ?: run {
            Timber.d("User location not set; skipping prayer alarm scheduling")
            return@withLock
        }

        val method = settingsRepository.getCurrentMethod()
        val madhab = settingsRepository.getCurrentMadhab()
        val preAdhanEnabled = settingsRepository.isPreAdhanEnabled()
        val preAdhanMinutes = settingsRepository.getPreAdhanMinutes()

        val zone = ZoneId.systemDefault()
        val now = LocalDateTime.now(zone)
        val today = now.toLocalDate()
        val canExact = ExactAlarmHelper.canScheduleExact(context)

        var scheduledCount = 0
        for (dayOffset in 0 until HORIZON_DAYS) {
            val date: LocalDate = today.plusDays(dayOffset.toLong())
            val times = prayerEngine.calculate(
                latitude = location.latitude,
                longitude = location.longitude,
                date = date,
                method = method,
                madhab = madhab
            )

            val entries = listOf(
                PrayerName.FAJR to times.fajr,
                PrayerName.DHUHR to times.dhuhr,
                PrayerName.ASR to times.asr,
                PrayerName.MAGHRIB to times.maghrib,
                PrayerName.ISHA to times.isha
            )

            for ((prayer, time) in entries) {
                if (time.isAfter(now)) {
                    val triggerAtMillis = time.atZone(zone).toInstant().toEpochMilli()
                    val reqCode = requestCode(dayOffset, prayer, isPreAdhan = false)
                    scheduleSingle(
                        manager = manager,
                        requestCode = reqCode,
                        triggerAtMillis = triggerAtMillis,
                        prayer = prayer,
                        isPreAdhan = false,
                        minutesBefore = 0
                    )
                    scheduledCount++
                }

                if (notificationsEnabled && preAdhanEnabled && preAdhanMinutes > 0) {
                    val preTime = time.minusMinutes(preAdhanMinutes.toLong())
                    if (preTime.isAfter(now)) {
                        val triggerAtMillis = preTime.atZone(zone).toInstant().toEpochMilli()
                        val reqCode = requestCode(dayOffset, prayer, isPreAdhan = true)
                        scheduleSingle(
                            manager = manager,
                            requestCode = reqCode,
                            triggerAtMillis = triggerAtMillis,
                            prayer = prayer,
                            isPreAdhan = true,
                            minutesBefore = preAdhanMinutes
                        )
                        scheduledCount++
                    }
                }
            }
        }

        Timber.d(
            "Scheduled %d prayer/pre-adhan alarms across %d days (exact=%s)",
            scheduledCount,
            HORIZON_DAYS,
            canExact
        )
    }

    suspend fun cancelAll() = mutex.withLock {
        val manager = alarmManager ?: return@withLock
        cancelAllLocked(manager)
    }

    private fun cancelAllLocked(manager: AlarmManager) {
        val baseIntent = Intent(context, PrayerAlarmReceiver::class.java)
        for (reqCode in 0..MAX_CANCEL_REQUEST_CODE) {
            val pending = PendingIntent.getBroadcast(
                context,
                reqCode,
                baseIntent,
                PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
            )
            if (pending != null) {
                manager.cancel(pending)
                pending.cancel()
            }
        }
        // Clean up any legacy 4000-series alarms from earlier builds
        for (dayOffset in 0..1) {
            for (prayer in SCHEDULED_PRAYERS) {
                for (isPreAdhan in listOf(false, true)) {
                    val legacyCode = LEGACY_REQUEST_CODE_BASE +
                        (dayOffset * 100) +
                        (prayer.ordinal * 2) +
                        (if (isPreAdhan) 1 else 0)
                    val pending = PendingIntent.getBroadcast(
                        context,
                        legacyCode,
                        baseIntent,
                        PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
                    )
                    if (pending != null) {
                        manager.cancel(pending)
                        pending.cancel()
                    }
                }
            }
        }
    }

    private fun scheduleSingle(
        manager: AlarmManager,
        requestCode: Int,
        triggerAtMillis: Long,
        prayer: PrayerName,
        isPreAdhan: Boolean,
        minutesBefore: Int
    ) {
        val intent = Intent(context, PrayerAlarmReceiver::class.java).apply {
            putExtra(PrayerAlarmReceiver.EXTRA_PRAYER_NAME, prayer.name)
            putExtra(PrayerAlarmReceiver.EXTRA_IS_PRE_ADHAN, isPreAdhan)
            putExtra(PrayerAlarmReceiver.EXTRA_MINUTES, minutesBefore)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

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
                AlarmManager.AlarmClockInfo(triggerAtMillis, showIntent),
                pendingIntent
            )
            return
        } catch (err: SecurityException) {
            Timber.w(err, "setAlarmClock denied at runtime for %s; falling back to setAndAllowWhileIdle", prayer)
        }

        manager.setAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP,
            triggerAtMillis,
            pendingIntent
        )
    }

    private fun requestCode(dayOffset: Int, prayer: PrayerName, isPreAdhan: Boolean): Int {
        return prayer.ordinal + (dayOffset * 10) + (if (isPreAdhan) 100 else 0)
    }

    companion object {
        const val HORIZON_DAYS = 7
        private const val MAX_CANCEL_REQUEST_CODE = 200
        private const val LEGACY_REQUEST_CODE_BASE = 4000
        private const val SHOW_INTENT_REQUEST_CODE = 4999
        private val SCHEDULED_PRAYERS = listOf(
            PrayerName.FAJR,
            PrayerName.DHUHR,
            PrayerName.ASR,
            PrayerName.MAGHRIB,
            PrayerName.ISHA
        )
    }
}
