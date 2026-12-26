package com.logicart.sakinah.core.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.logicart.sakinah.core.data.prefs.SettingsRepository
import com.logicart.sakinah.core.prayer.PrayerEngine
import com.logicart.sakinah.core.prayer.PrayerName
import com.logicart.sakinah.core.prayer.PrayerTimesData
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.first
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

        val location = settingsRepository.getCurrentLocation() ?: run {
            Timber.d("User location not set; skipping preparation reminder scheduling")
            return@withLock
        }

        val perPrayer = settingsRepository.allPerPrayerSettingsFlow().first()
        val qiyamEnabled = settingsRepository.isPrepQiyamEnabled()
        val qiyamLead = settingsRepository.getPrepQiyamLeadMinutes()
        val defaultLead = settingsRepository.getPrepLeadMinutes()

        val fajrCfg = perPrayer[PrayerName.FAJR]
        val dhuhrCfg = perPrayer[PrayerName.DHUHR]
        val asrCfg = perPrayer[PrayerName.ASR]
        val maghribCfg = perPrayer[PrayerName.MAGHRIB]
        val ishaCfg = perPrayer[PrayerName.ISHA]

        val anyEnabled = qiyamEnabled ||
            (fajrCfg?.preReminderEnabled == true) ||
            (dhuhrCfg?.preReminderEnabled == true) ||
            (asrCfg?.preReminderEnabled == true) ||
            (maghribCfg?.preReminderEnabled == true) ||
            (ishaCfg?.preReminderEnabled == true)

        if (!anyEnabled) {
            Timber.d("All preparation reminders disabled; alarms cleared")
            return@withLock
        }

        val method = settingsRepository.getCurrentMethod()
        val madhab = settingsRepository.getCurrentMadhab()
        val config = PrepConfig(
            enabled = true,
            fajr = fajrCfg?.preReminderEnabled == true,
            dhuhr = dhuhrCfg?.preReminderEnabled == true,
            asr = asrCfg?.preReminderEnabled == true,
            maghrib = maghribCfg?.preReminderEnabled == true,
            isha = ishaCfg?.preReminderEnabled == true,
            qiyam = qiyamEnabled,
            leadMinutes = defaultLead,
            qiyamLeadMinutes = qiyamLead,
            leadMinutesByPrayer = mapOf(
                PrepPrayer.FAJR to (fajrCfg?.preReminderMinutes ?: defaultLead).coerceIn(1, 120),
                PrepPrayer.DHUHR to (dhuhrCfg?.preReminderMinutes ?: defaultLead).coerceIn(1, 120),
                PrepPrayer.ASR to (asrCfg?.preReminderMinutes ?: defaultLead).coerceIn(1, 120),
                PrepPrayer.MAGHRIB to (maghribCfg?.preReminderMinutes ?: defaultLead).coerceIn(1, 120),
                PrepPrayer.ISHA to (ishaCfg?.preReminderMinutes ?: defaultLead).coerceIn(1, 120),
                PrepPrayer.QIYAM to qiyamLead.coerceIn(5, 180)
            )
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

        for (trigger in triggers) {
            val intent = Intent(context, PreparationReminderReceiver::class.java).apply {
                putExtra(PreparationReminderReceiver.EXTRA_PRAYER, trigger.prayer.name)
                putExtra(PreparationReminderReceiver.EXTRA_MINUTES_BEFORE, trigger.minutesBefore)
                putExtra(PreparationReminderReceiver.EXTRA_TARGET_TIME_MS, trigger.prayerTimeMillis)
            }
            val pendingIntent = PendingIntent.getBroadcast(
                context,
                trigger.requestCode,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            AlarmSchedulingUtils.scheduleReliableAlarm(
                context = context,
                alarmManager = manager,
                triggerAtMillis = trigger.triggerMillis,
                operation = pendingIntent,
                showIntentRequestCode = SHOW_INTENT_REQUEST_CODE,
                tag = "Prep_${trigger.prayer.name}_d${trigger.dayOffset}"
            )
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
        val qiyamLeadMinutes: Int,
        val leadMinutesByPrayer: Map<PrepPrayer, Int> = emptyMap()
    )

    data class ScheduledPrepTrigger(
        val prayer: PrepPrayer,
        val dayOffset: Int,
        val requestCode: Int,
        val triggerMillis: Long,
        val minutesBefore: Int = 15,
        val prayerTimeMillis: Long = triggerMillis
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

                val fajrLead = config.leadMinutesByPrayer[PrepPrayer.FAJR] ?: config.leadMinutes
                val dhuhrLead = config.leadMinutesByPrayer[PrepPrayer.DHUHR] ?: config.leadMinutes
                val asrLead = config.leadMinutesByPrayer[PrepPrayer.ASR] ?: config.leadMinutes
                val maghribLead = config.leadMinutesByPrayer[PrepPrayer.MAGHRIB] ?: config.leadMinutes
                val ishaLead = config.leadMinutesByPrayer[PrepPrayer.ISHA] ?: config.leadMinutes
                val qiyamLead = config.leadMinutesByPrayer[PrepPrayer.QIYAM] ?: config.qiyamLeadMinutes

                val candidates = listOf(
                    Candidate(PrepPrayer.FAJR, config.fajr, times.fajr, fajrLead),
                    Candidate(PrepPrayer.DHUHR, config.dhuhr, times.dhuhr, dhuhrLead),
                    Candidate(PrepPrayer.ASR, config.asr, times.asr, asrLead),
                    Candidate(PrepPrayer.MAGHRIB, config.maghrib, times.maghrib, maghribLead),
                    Candidate(PrepPrayer.ISHA, config.isha, times.isha, ishaLead),
                    Candidate(PrepPrayer.QIYAM, config.qiyam, times.fajr, qiyamLead)
                )

                for (c in candidates) {
                    val triggerTime = c.prayerTime.minusMinutes(c.leadMinutes.toLong())
                    if (c.enabled && triggerTime.isAfter(now)) {
                        val reqCode = REQUEST_CODE_BASE + (dayOffset * 10) + c.prayer.code
                        val triggerMillis = triggerTime.atZone(zone).toInstant().toEpochMilli()
                        val prayerMillis = c.prayerTime.atZone(zone).toInstant().toEpochMilli()
                        results.add(
                            ScheduledPrepTrigger(
                                prayer = c.prayer,
                                dayOffset = dayOffset,
                                requestCode = reqCode,
                                triggerMillis = triggerMillis,
                                minutesBefore = c.leadMinutes,
                                prayerTimeMillis = prayerMillis
                            )
                        )
                    }
                }
            }
            return results
        }

        private data class Candidate(
            val prayer: PrepPrayer,
            val enabled: Boolean,
            val prayerTime: LocalDateTime,
            val leadMinutes: Int
        )
    }
}
