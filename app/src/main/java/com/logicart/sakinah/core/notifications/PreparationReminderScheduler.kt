package com.logicart.sakinah.core.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.logicart.sakinah.core.data.prefs.SettingsRepository
import com.logicart.sakinah.core.prayer.PrayerEngine
import com.logicart.sakinah.core.prayer.PrayerTimesData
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
class PreparationReminderScheduler @Inject constructor(
    @ApplicationContext private val context: Context,
    private val settingsRepository: SettingsRepository,
    private val prayerEngine: PrayerEngine
) {
    private val mutex = Mutex()
    private val alarmManager: AlarmManager?
        get() = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager

    suspend fun rescheduleAll() = mutex.withLock {
        val manager = alarmManager ?: return@withLock
        cancelAllLocked(manager)

        if (!settingsRepository.isPrepRemindersEnabled()) {
            Timber.d("Preparation reminders disabled; alarms cleared")
            return@withLock
        }

        val location = settingsRepository.getCurrentLocation() ?: run {
            Timber.d("User location not set; skipping preparation reminder scheduling")
            return@withLock
        }

        val method = settingsRepository.getCurrentMethod()
        val madhab = settingsRepository.getCurrentMadhab()
        val config = PrepConfig(
            enabled = true,
            fajr = settingsRepository.isPrepFajrEnabled(),
            dhuhr = settingsRepository.isPrepDhuhrEnabled(),
            asr = settingsRepository.isPrepAsrEnabled(),
            maghrib = settingsRepository.isPrepMaghribEnabled(),
            isha = settingsRepository.isPrepIshaEnabled(),
            qiyam = settingsRepository.isPrepQiyamEnabled(),
            leadMinutes = settingsRepository.getPrepLeadMinutes(),
            qiyamLeadMinutes = settingsRepository.getPrepQiyamLeadMinutes()
        )

        val zone = ZoneId.systemDefault()
        val now = LocalDateTime.now(zone)
        val today = now.toLocalDate()

        val triggers = computeTriggers(
            today = today,
            now = now,
            zone = zone,
            timesProvider = { date ->
                prayerEngine.calculate(
                    latitude = location.latitude,
                    longitude = location.longitude,
                    date = date,
                    method = method,
                    madhab = madhab
                )
            },
            config = config,
            horizonDays = HORIZON_DAYS
        )

        val showIntent = PendingIntent.getActivity(
            context,
            SHOW_INTENT_REQUEST_CODE,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        for (trigger in triggers) {
            val intent = Intent(context, PreparationReminderReceiver::class.java).apply {
                putExtra(PreparationReminderReceiver.EXTRA_PRAYER, trigger.prayer.name)
            }
            val pendingIntent = PendingIntent.getBroadcast(
                context,
                trigger.requestCode,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            try {
                manager.setAlarmClock(
                    AlarmManager.AlarmClockInfo(trigger.triggerMillis, showIntent),
                    pendingIntent
                )
            } catch (err: SecurityException) {
                Timber.w(err, "setAlarmClock denied for Prep %s; falling back", trigger.prayer)
                manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, trigger.triggerMillis, pendingIntent)
            }
        }

        Timber.d("Scheduled %d preparation reminder alarms across %d days", triggers.size, HORIZON_DAYS)
    }

    suspend fun cancelAll() = mutex.withLock {
        val manager = alarmManager ?: return@withLock
        cancelAllLocked(manager)
    }

    private fun cancelAllLocked(manager: AlarmManager) {
        val baseIntent = Intent(context, PreparationReminderReceiver::class.java)
        for (reqCode in REQUEST_CODE_BASE..MAX_REQUEST_CODE) {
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
    }

    enum class PrepPrayer(val code: Int) {
        FAJR(0),
        DHUHR(1),
        ASR(2),
        MAGHRIB(3),
        ISHA(4),
        QIYAM(6)
    }

    data class PrepConfig(
        val enabled: Boolean,
        val fajr: Boolean,
        val dhuhr: Boolean,
        val asr: Boolean,
        val maghrib: Boolean,
        val isha: Boolean,
        val qiyam: Boolean,
        val leadMinutes: Int,
        val qiyamLeadMinutes: Int
    )

    data class ScheduledPrepTrigger(
        val prayer: PrepPrayer,
        val dayOffset: Int,
        val requestCode: Int,
        val triggerMillis: Long
    )

    companion object {
        const val HORIZON_DAYS = 7
        const val REQUEST_CODE_BASE = 7000
        private const val MAX_REQUEST_CODE = 7070
        private const val SHOW_INTENT_REQUEST_CODE = 7099

        fun computeTriggers(
            today: LocalDate,
            now: LocalDateTime,
            zone: ZoneId,
            timesProvider: (LocalDate) -> PrayerTimesData,
            config: PrepConfig,
            horizonDays: Int = HORIZON_DAYS
        ): List<ScheduledPrepTrigger> {
            if (!config.enabled) return emptyList()

            val results = mutableListOf<ScheduledPrepTrigger>()
            for (dayOffset in 0 until horizonDays) {
                val date = today.plusDays(dayOffset.toLong())
                val times = timesProvider(date)

                val candidates = listOf(
                    Triple(PrepPrayer.FAJR, config.fajr, times.fajr.minusMinutes(config.leadMinutes.toLong())),
                    Triple(PrepPrayer.DHUHR, config.dhuhr, times.dhuhr.minusMinutes(config.leadMinutes.toLong())),
                    Triple(PrepPrayer.ASR, config.asr, times.asr.minusMinutes(config.leadMinutes.toLong())),
                    Triple(PrepPrayer.MAGHRIB, config.maghrib, times.maghrib.minusMinutes(config.leadMinutes.toLong())),
                    Triple(PrepPrayer.ISHA, config.isha, times.isha.minusMinutes(config.leadMinutes.toLong())),
                    Triple(PrepPrayer.QIYAM, config.qiyam, times.fajr.minusMinutes(config.qiyamLeadMinutes.toLong()))
                )

                for ((prayer, isPrayerEnabled, triggerTime) in candidates) {
                    if (isPrayerEnabled && triggerTime.isAfter(now)) {
                        val reqCode = REQUEST_CODE_BASE + (dayOffset * 10) + prayer.code
                        val triggerMillis = triggerTime.atZone(zone).toInstant().toEpochMilli()
                        results.add(
                            ScheduledPrepTrigger(
                                prayer = prayer,
                                dayOffset = dayOffset,
                                requestCode = reqCode,
                                triggerMillis = triggerMillis
                            )
                        )
                    }
                }
            }
            return results
        }
    }
}
