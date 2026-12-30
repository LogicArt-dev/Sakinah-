package com.logicart.sakinah.core.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.logicart.sakinah.core.data.prefs.SettingsRepository
import com.logicart.sakinah.core.prayer.PrayerEngine
import com.logicart.sakinah.core.prayer.PrayerTimesData
import com.logicart.sakinah.core.utils.IslamicDateHelper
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
class RamadanScheduler @Inject constructor(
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

        val auto = true
        val manualForce = false
        val hijriOffset = 0
        val imsakEnabled = settingsRepository.isRamadanImsakEnabled()
        val imsakMinutesBefore = settingsRepository.getRamadanImsakMinutesBefore()
        val iftarEnabled = settingsRepository.isRamadanIftarNotifEnabled() ||
            settingsRepository.isRamadanIftarCannonEnabled()
        val iftarDuaEnabled = settingsRepository.isRamadanIftarDuaEnabled()
        val iftarCannonEnabled = settingsRepository.isRamadanIftarCannonEnabled()
        val qiyamEnabled = settingsRepository.isRamadanQiyamEnabled()
        val qiyamAfterIshaMinutes = settingsRepository.getRamadanQiyamAfterIshaMinutes()
        val qiyamDndEnabled = settingsRepository.isRamadanQiyamDndEnabled() &&
            FocusModeHelper.hasPermission(context)
        val qiyamDndOffsetMinutes = settingsRepository.getRamadanQiyamDndOffsetMinutes()
        val tawashihFajrEnabled = settingsRepository.isRamadanTawashihFajrEnabled()
        val tawashihMaghribEnabled = settingsRepository.isRamadanTawashihMaghribEnabled()
        val tawashihAfterAdhan = settingsRepository.isRamadanTawashihAfterAdhan()
        val fajrAdhanOn = settingsRepository.getPerPrayerSettings(com.logicart.sakinah.core.prayer.PrayerName.FAJR).adhanEnabled
        val maghribAdhanOn = settingsRepository.getPerPrayerSettings(com.logicart.sakinah.core.prayer.PrayerName.MAGHRIB).adhanEnabled
        val suhoorAlertEnabled = settingsRepository.isSuhoorAlertEnabled()
        val suhoorMinutesBefore = settingsRepository.getSuhoorAlertMinutes()
        val iftarAlertEnabled = settingsRepository.isIftarAlertEnabled()
        val iftarAlertMinutesBefore = settingsRepository.getIftarAlertMinutes()

        if (!imsakEnabled && !iftarEnabled && !iftarDuaEnabled && !qiyamEnabled &&
            !qiyamDndEnabled && !tawashihFajrEnabled && !tawashihMaghribEnabled &&
            !suhoorAlertEnabled && !iftarAlertEnabled
        ) {
            Timber.d("All Ramadan events disabled; skipping Ramadan alarm scheduling")
            return@withLock
        }

        val location = settingsRepository.getCurrentLocation() ?: run {
            Timber.d("User location not set; skipping Ramadan alarm scheduling")
            return@withLock
        }

        val method = settingsRepository.getCurrentMethod()
        val madhab = settingsRepository.getCurrentMadhab()
        val zone = ZoneId.systemDefault()
        val now = LocalDateTime.now(zone)
        val today = now.toLocalDate()

        val config = RamadanScheduleConfig(
            auto = auto,
            manualForce = manualForce,
            hijriOffset = hijriOffset,
            imsakEnabled = imsakEnabled,
            imsakMinutesBefore = imsakMinutesBefore,
            iftarEnabled = iftarEnabled,
            iftarDuaEnabled = iftarDuaEnabled,
            iftarCannonEnabled = iftarCannonEnabled,
            maghribAdhanEnabled = maghribAdhanOn,
            fajrAdhanEnabled = fajrAdhanOn,
            qiyamEnabled = qiyamEnabled,
            qiyamAfterIshaMinutes = qiyamAfterIshaMinutes,
            qiyamDndEnabled = qiyamDndEnabled,
            qiyamDndOffsetMinutes = qiyamDndOffsetMinutes,
            tawashihFajrEnabled = tawashihFajrEnabled,
            tawashihMaghribEnabled = tawashihMaghribEnabled,
            tawashihAfterAdhan = tawashihAfterAdhan,
            suhoorAlertEnabled = suhoorAlertEnabled,
            suhoorMinutesBefore = suhoorMinutesBefore,
            iftarAlertEnabled = iftarAlertEnabled,
            iftarAlertMinutesBefore = iftarAlertMinutesBefore
        )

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

        if (triggers.isEmpty()) {
            Timber.d("No upcoming Ramadan triggers in the next %d days", HORIZON_DAYS)
            return@withLock
        }

        for (trigger in triggers) {
            val intent = Intent(context, RamadanAlarmReceiver::class.java).apply {
                putExtra(RamadanAlarmReceiver.EXTRA_EVENT, trigger.event.name)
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
                tag = "Ramadan_${trigger.event.name}"
            )
        }

        Timber.d("Scheduled %d Ramadan alarms across %d days", triggers.size, HORIZON_DAYS)
    }

    fun scheduleQiyamDndEnd(durationMinutes: Int) {
        val manager = alarmManager ?: return
        val zone = ZoneId.systemDefault()
        val endTime = LocalDateTime.now(zone).plusMinutes(durationMinutes.coerceIn(30, 120).toLong())
        val intent = Intent(context, RamadanAlarmReceiver::class.java).apply {
            putExtra(RamadanAlarmReceiver.EXTRA_EVENT, EXTRA_QIYAM_DND_END)
        }
        val pi = PendingIntent.getBroadcast(
            context,
            QIYAM_DND_END_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        AlarmSchedulingUtils.scheduleReliableAlarm(
            context = context,
            alarmManager = manager,
            triggerAtMillis = endTime.atZone(zone).toInstant().toEpochMilli(),
            operation = pi,
            showIntentRequestCode = SHOW_INTENT_REQUEST_CODE,
            tag = "Ramadan_QiyamDndEnd"
        )
    }

    suspend fun cancelAll() = mutex.withLock {
        val manager = alarmManager ?: return@withLock
        cancelAllLocked(manager)
    }

    private fun cancelAllLocked(manager: AlarmManager) {
        val baseIntent = Intent(context, RamadanAlarmReceiver::class.java)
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
        val dndEndPending = PendingIntent.getBroadcast(
            context,
            QIYAM_DND_END_REQUEST_CODE,
            baseIntent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (dndEndPending != null) {
            manager.cancel(dndEndPending)
            dndEndPending.cancel()
        }
    }

    enum class RamadanEventType(val code: Int) {
        IMSAK(0),
        IFTAR(1),
        QIYAM(2),
        IFTAR_DUA(3),
        QIYAM_DND_START(4),
        TAWASHIH_FAJR(5),
        TAWASHIH_MAGHRIB(6),
        SUHOOR_ALERT(7),
        IFTAR_ALERT(8)
    }

    data class RamadanScheduleConfig(
        val auto: Boolean,
        val manualForce: Boolean,
        val hijriOffset: Int,
        val imsakEnabled: Boolean,
        val imsakMinutesBefore: Int,
        val iftarEnabled: Boolean,
        val iftarDuaEnabled: Boolean = false,
        val iftarCannonEnabled: Boolean = false,
        val maghribAdhanEnabled: Boolean = true,
        val fajrAdhanEnabled: Boolean = true,
        val qiyamEnabled: Boolean,
        val qiyamAfterIshaMinutes: Int,
        val qiyamDndEnabled: Boolean = false,
        val qiyamDndOffsetMinutes: Int = 30,
        val tawashihFajrEnabled: Boolean = false,
        val tawashihMaghribEnabled: Boolean = false,
        val tawashihAfterAdhan: Boolean = true,
        val suhoorAlertEnabled: Boolean = false,
        val suhoorMinutesBefore: Int = 30,
        val iftarAlertEnabled: Boolean = false,
        val iftarAlertMinutesBefore: Int = 10
    )

    data class ScheduledRamadanTrigger(
        val event: RamadanEventType,
        val dayOffset: Int,
        val requestCode: Int,
        val triggerMillis: Long
    )

    companion object {
        const val HORIZON_DAYS = 7
        const val REQUEST_CODE_BASE = 8000
        private const val MAX_REQUEST_CODE = 8080
        private const val QIYAM_DND_END_REQUEST_CODE = 8095
        private const val SHOW_INTENT_REQUEST_CODE = 8099
        const val EXTRA_QIYAM_DND_END = "QIYAM_DND_END"

        fun computeDayEventTimes(
            times: PrayerTimesData,
            imsakMinutesBefore: Int,
            qiyamAfterIshaMinutes: Int,
            qiyamDndOffsetMinutes: Int = 30,
            iftarCannonEnabled: Boolean = false,
            maghribAdhanEnabled: Boolean = true,
            fajrAdhanEnabled: Boolean = true,
            tawashihAfterAdhan: Boolean = true,
            iftarDuaEnabled: Boolean = true,
            suhoorMinutesBefore: Int = 30,
            iftarAlertMinutesBefore: Int = 10
        ): Map<RamadanEventType, LocalDateTime> {
            val iftarDuaDelaySec = when {
                maghribAdhanEnabled -> 240L
                iftarCannonEnabled -> 35L
                else -> 5L
            }
            val tawashihFajrTime = if (!tawashihAfterAdhan) {
                times.fajr.minusMinutes(10)
            } else {
                times.fajr.plusSeconds(5)
            }
            val tawashihMaghribTime = if (!tawashihAfterAdhan) {
                times.maghrib.minusMinutes(10)
            } else {
                times.maghrib.plusSeconds(if (iftarDuaEnabled) 15L else 5L)
            }
            return mapOf(
                RamadanEventType.IMSAK to times.fajr.minusMinutes(imsakMinutesBefore.coerceIn(5, 30).toLong()),
                RamadanEventType.IFTAR to times.maghrib,
                RamadanEventType.QIYAM to times.isha.plusMinutes(qiyamAfterIshaMinutes.coerceIn(15, 60).toLong()),
                RamadanEventType.IFTAR_DUA to times.maghrib.plusSeconds(iftarDuaDelaySec),
                RamadanEventType.QIYAM_DND_START to times.isha.plusMinutes(qiyamDndOffsetMinutes.coerceIn(15, 60).toLong()),
                RamadanEventType.TAWASHIH_FAJR to tawashihFajrTime,
                RamadanEventType.TAWASHIH_MAGHRIB to tawashihMaghribTime,
                RamadanEventType.SUHOOR_ALERT to times.fajr.minusMinutes(suhoorMinutesBefore.coerceIn(10, 90).toLong()),
                RamadanEventType.IFTAR_ALERT to times.maghrib.minusMinutes(iftarAlertMinutesBefore.coerceIn(5, 45).toLong())
            )
        }

        fun computeTriggers(
            today: LocalDate,
            now: LocalDateTime,
            zone: ZoneId,
            timesProvider: (LocalDate) -> PrayerTimesData,
            config: RamadanScheduleConfig,
            horizonDays: Int = HORIZON_DAYS
        ): List<ScheduledRamadanTrigger> {
            val results = mutableListOf<ScheduledRamadanTrigger>()
            for (dayOffset in 0 until horizonDays) {
                val date = today.plusDays(dayOffset.toLong())
                val isRamadanDay = IslamicDateHelper.isRamadan(date, config.hijriOffset)
                if (!isRamadanDay) continue

                val times = timesProvider(date)
                val eventTimes = computeDayEventTimes(
                    times = times,
                    imsakMinutesBefore = config.imsakMinutesBefore,
                    qiyamAfterIshaMinutes = config.qiyamAfterIshaMinutes,
                    qiyamDndOffsetMinutes = config.qiyamDndOffsetMinutes,
                    iftarCannonEnabled = config.iftarCannonEnabled,
                    maghribAdhanEnabled = config.maghribAdhanEnabled,
                    fajrAdhanEnabled = config.fajrAdhanEnabled,
                    tawashihAfterAdhan = config.tawashihAfterAdhan,
                    iftarDuaEnabled = config.iftarDuaEnabled,
                    suhoorMinutesBefore = config.suhoorMinutesBefore,
                    iftarAlertMinutesBefore = config.iftarAlertMinutesBefore
                )
                val scheduleTawashihFajr = config.tawashihFajrEnabled &&
                    (!config.tawashihAfterAdhan || !config.fajrAdhanEnabled)
                val scheduleTawashihMaghrib = config.tawashihMaghribEnabled &&
                    (!config.tawashihAfterAdhan || !config.maghribAdhanEnabled)
                val checks = listOf(
                    RamadanEventType.IMSAK to config.imsakEnabled,
                    RamadanEventType.IFTAR to config.iftarEnabled,
                    RamadanEventType.QIYAM to config.qiyamEnabled,
                    RamadanEventType.IFTAR_DUA to config.iftarDuaEnabled,
                    RamadanEventType.QIYAM_DND_START to config.qiyamDndEnabled,
                    RamadanEventType.TAWASHIH_FAJR to scheduleTawashihFajr,
                    RamadanEventType.TAWASHIH_MAGHRIB to scheduleTawashihMaghrib,
                    RamadanEventType.SUHOOR_ALERT to config.suhoorAlertEnabled,
                    RamadanEventType.IFTAR_ALERT to config.iftarAlertEnabled
                )
                for ((eventType, enabled) in checks) {
                    val triggerTime = eventTimes[eventType] ?: continue
                    if (enabled && triggerTime.isAfter(now)) {
                        val reqCode = REQUEST_CODE_BASE + (dayOffset * 10) + eventType.code
                        val triggerMillis = triggerTime.atZone(zone).toInstant().toEpochMilli()
                        results.add(
                            ScheduledRamadanTrigger(
                                event = eventType,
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
