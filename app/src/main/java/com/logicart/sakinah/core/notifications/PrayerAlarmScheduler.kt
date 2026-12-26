package com.logicart.sakinah.core.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.logicart.sakinah.core.data.prefs.PerPrayerSettings
import com.logicart.sakinah.core.data.prefs.SettingsRepository
import com.logicart.sakinah.core.prayer.PrayerEngine
import com.logicart.sakinah.core.prayer.PrayerName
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

        val globalNotificationsEnabled = settingsRepository.areNotificationsEnabled()
        val perPrayerMap = PerPrayerSettings.CONFIGURABLE_PRAYERS.associateWith { prayer ->
            settingsRepository.getPerPrayerSettings(prayer)
        }

        val anyActive = perPrayerMap.values.any { config ->
            config.adhanEnabled ||
                config.duaAfterEnabled ||
                config.iqamahEnabled ||
                (globalNotificationsEnabled && config.notificationEnabled) ||
                (globalNotificationsEnabled && config.preReminderEnabled && config.preReminderMinutes > 0)
        }
        if (!anyActive) {
            Timber.d("All per-prayer adhans, notifications, pre-reminders, iqamah, and post-prayer duas disabled; alarms cleared")
            return@withLock
        }

        val location = settingsRepository.getCurrentLocation() ?: run {
            Timber.d("User location not set; skipping prayer alarm scheduling")
            return@withLock
        }

        val method = settingsRepository.getCurrentMethod()
        val madhab = settingsRepository.getCurrentMadhab()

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
                val config = perPrayerMap[prayer] ?: continue
                val shouldSchedulePrayer = config.adhanEnabled ||
                    (globalNotificationsEnabled && config.notificationEnabled)

                if (shouldSchedulePrayer && time.isAfter(now)) {
                    val triggerAtMillis = time.atZone(zone).toInstant().toEpochMilli()
                    val reqCode = requestCode(dayOffset, prayer, isPreAdhan = false)
                    scheduleSingle(
                        manager = manager,
                        requestCode = reqCode,
                        triggerAtMillis = triggerAtMillis,
                        prayer = prayer,
                        isPreAdhan = false,
                        minutesBefore = 0,
                        muezzinId = config.muezzinId
                    )
                    scheduledCount++
                }

                if (globalNotificationsEnabled &&
                    config.preReminderEnabled &&
                    config.preReminderMinutes > 0
                ) {
                    val preTime = time.minusMinutes(config.preReminderMinutes.toLong())
                    if (preTime.isAfter(now)) {
                        val triggerAtMillis = preTime.atZone(zone).toInstant().toEpochMilli()
                        val reqCode = requestCode(dayOffset, prayer, isPreAdhan = true)
                        scheduleSingle(
                            manager = manager,
                            requestCode = reqCode,
                            triggerAtMillis = triggerAtMillis,
                            prayer = prayer,
                            isPreAdhan = true,
                            minutesBefore = config.preReminderMinutes,
                            muezzinId = config.muezzinId
                        )
                        scheduledCount++
                    }
                }

                if (config.duaAfterEnabled) {
                    val duaTime = computePostPrayerDuaTime(time, config.duaAfterDelayMinutes)
                    if (duaTime.isAfter(now)) {
                        val triggerAtMillis = duaTime.atZone(zone).toInstant().toEpochMilli()
                        val duaReqCode = postPrayerDuaRequestCode(dayOffset, prayer)
                        schedulePostPrayerDua(
                            manager = manager,
                            requestCode = duaReqCode,
                            triggerAtMillis = triggerAtMillis,
                            prayer = prayer
                        )
                        scheduledCount++
                    }
                }

                if (config.iqamahEnabled && config.iqamahMinutes > 0) {
                    val iqamahTime = computeIqamahTime(time, config.iqamahMinutes)
                    if (iqamahTime.isAfter(now)) {
                        val triggerAtMillis = iqamahTime.atZone(zone).toInstant().toEpochMilli()
                        val iqamahReqCode = iqamahRequestCode(dayOffset, prayer)
                        scheduleIqamah(
                            manager = manager,
                            requestCode = iqamahReqCode,
                            triggerAtMillis = triggerAtMillis,
                            prayer = prayer
                        )
                        scheduledCount++
                    }
                }
            }
        }

        Timber.d(
            "Scheduled %d per-prayer/pre-reminder/iqamah/post-dua alarms across %d days (exact=%s)",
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
        val duaBaseIntent = Intent(context, PostPrayerDuaReceiver::class.java)
        val iqamahBaseIntent = Intent(context, IqamahReceiver::class.java)
        for (reqCode in 0..MAX_LEGACY_CANCEL_CODE) {
            cancelCodeIfExists(manager, baseIntent, reqCode)
        }
        for (dayOffset in 0 until HORIZON_DAYS) {
            for (prayer in SCHEDULED_PRAYERS) {
                cancelCodeIfExists(manager, baseIntent, requestCode(dayOffset, prayer, isPreAdhan = false))
                cancelCodeIfExists(manager, baseIntent, requestCode(dayOffset, prayer, isPreAdhan = true))
                cancelCodeIfExists(manager, duaBaseIntent, postPrayerDuaRequestCode(dayOffset, prayer))
                cancelCodeIfExists(manager, iqamahBaseIntent, iqamahRequestCode(dayOffset, prayer))
            }
        }
        for (dayOffset in 0..1) {
            for (prayer in SCHEDULED_PRAYERS) {
                for (isPreAdhan in listOf(false, true)) {
                    val legacyCode = LEGACY_REQUEST_CODE_BASE +
                        (dayOffset * 100) +
                        (prayer.ordinal * 2) +
                        (if (isPreAdhan) 1 else 0)
                    cancelCodeIfExists(manager, baseIntent, legacyCode)
                }
            }
        }
    }

    private fun cancelCodeIfExists(manager: AlarmManager, baseIntent: Intent, reqCode: Int) {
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

    private fun scheduleSingle(
        manager: AlarmManager,
        requestCode: Int,
        triggerAtMillis: Long,
        prayer: PrayerName,
        isPreAdhan: Boolean,
        minutesBefore: Int,
        muezzinId: String
    ) {
        val intent = Intent(context, PrayerAlarmReceiver::class.java).apply {
            putExtra(PrayerAlarmReceiver.EXTRA_PRAYER_NAME, prayer.name)
            putExtra(PrayerAlarmReceiver.EXTRA_IS_PRE_ADHAN, isPreAdhan)
            putExtra(PrayerAlarmReceiver.EXTRA_MINUTES, minutesBefore)
            putExtra(PrayerAlarmReceiver.EXTRA_MUEZZIN_ID, muezzinId)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        AlarmSchedulingUtils.scheduleReliableAlarm(
            context = context,
            alarmManager = manager,
            triggerAtMillis = triggerAtMillis,
            operation = pendingIntent,
            showIntentRequestCode = SHOW_INTENT_REQUEST_CODE,
            tag = "Prayer_${prayer.name}_pre=$isPreAdhan"
        )
    }

    private fun schedulePostPrayerDua(
        manager: AlarmManager,
        requestCode: Int,
        triggerAtMillis: Long,
        prayer: PrayerName
    ) {
        val intent = Intent(context, PostPrayerDuaReceiver::class.java).apply {
            putExtra(PostPrayerDuaReceiver.EXTRA_PRAYER_NAME, prayer.name)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        AlarmSchedulingUtils.scheduleReliableAlarm(
            context = context,
            alarmManager = manager,
            triggerAtMillis = triggerAtMillis,
            operation = pendingIntent,
            showIntentRequestCode = SHOW_INTENT_DUA_REQUEST_CODE,
            tag = "PostPrayerDua_${prayer.name}"
        )
    }

    private fun scheduleIqamah(
        manager: AlarmManager,
        requestCode: Int,
        triggerAtMillis: Long,
        prayer: PrayerName
    ) {
        val intent = Intent(context, IqamahReceiver::class.java).apply {
            putExtra(IqamahReceiver.EXTRA_PRAYER_NAME, prayer.name)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        AlarmSchedulingUtils.scheduleReliableAlarm(
            context = context,
            alarmManager = manager,
            triggerAtMillis = triggerAtMillis,
            operation = pendingIntent,
            showIntentRequestCode = SHOW_INTENT_IQAMAH_REQUEST_CODE,
            tag = "Iqamah_${prayer.name}"
        )
    }

    fun requestCode(dayOffset: Int, prayer: PrayerName, isPreAdhan: Boolean): Int {
        return (prayer.ordinal * 100) + (dayOffset * 10) + (if (isPreAdhan) 1 else 0)
    }

    companion object {
        const val HORIZON_DAYS = 7
        private const val MAX_LEGACY_CANCEL_CODE = 200
        private const val LEGACY_REQUEST_CODE_BASE = 4000
        private const val SHOW_INTENT_REQUEST_CODE = 4999
        private const val SHOW_INTENT_DUA_REQUEST_CODE = 4998
        private const val SHOW_INTENT_IQAMAH_REQUEST_CODE = 4997
        private val SCHEDULED_PRAYERS = PerPrayerSettings.CONFIGURABLE_PRAYERS

        fun postPrayerDuaRequestCode(dayOffset: Int, prayer: PrayerName): Int =
            (prayer.ordinal * 1000) + (dayOffset * 10) + 5

        fun iqamahRequestCode(dayOffset: Int, prayer: PrayerName): Int =
            (prayer.ordinal * 1000) + (dayOffset * 10) + 7

        fun computePostPrayerDuaTime(prayerTime: LocalDateTime, delayMinutes: Int): LocalDateTime =
            prayerTime.plusMinutes(delayMinutes.coerceIn(0, 15).toLong())

        fun computeIqamahTime(prayerTime: LocalDateTime, delayMinutes: Int): LocalDateTime =
            prayerTime.plusMinutes(delayMinutes.coerceIn(1, 30).toLong())
    }
}
