package com.logicart.sakinah.core.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.logicart.sakinah.R
import com.logicart.sakinah.core.audio.AdhanPlayerService
import com.logicart.sakinah.core.audio.ReminderAudioService
import com.logicart.sakinah.core.audio.SakinahAudioCoordinator
import com.logicart.sakinah.core.audio.ShortAudioPlayer
import com.logicart.sakinah.core.audio.ShortKind
import com.logicart.sakinah.core.data.db.FastingLogDao
import com.logicart.sakinah.core.data.db.FastingLogEntity
import com.logicart.sakinah.core.data.prefs.SettingsRepository
import com.logicart.sakinah.core.data.prefs.VoluntaryFastType
import com.logicart.sakinah.core.fasting.VoluntaryFastingEngine
import com.logicart.sakinah.core.utils.IslamicDateHelper
import dagger.hilt.android.AndroidEntryPoint
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import timber.log.Timber
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.util.concurrent.atomic.AtomicBoolean
import javax.inject.Inject
import javax.inject.Singleton

data class ScheduledFastTrigger(
    val fastDate: LocalDate,
    val primaryType: VoluntaryFastType,
    val requestCode: Int,
    val triggerMillis: Long
)

@Singleton
class VoluntaryFastingScheduler @Inject constructor(
    @ApplicationContext private val context: Context,
    private val settingsRepository: SettingsRepository
) {
    private val mutex = Mutex()
    private val alarmManager: AlarmManager?
        get() = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager

    suspend fun rescheduleAll() = mutex.withLock {
        val manager = alarmManager ?: return@withLock
        cancelAllLocked(manager)

        val settings = settingsRepository.getVoluntaryFastingSettings()
        val zone = ZoneId.systemDefault()
        val now = LocalDateTime.now(zone)

        if (settings.enabledTypes.isNotEmpty()) {
            val hijriOffset = settingsRepository.getHijriDayOffset()
            val triggers = computeTriggers(
                now = now,
                zone = zone,
                hijriOffset = hijriOffset,
                enabledTypes = settings.enabledTypes,
                reminderHour = settings.reminderHour,
                reminderMinute = settings.reminderMinute
            )

            for (trigger in triggers) {
                val intent = Intent(context, VoluntaryFastingReceiver::class.java).apply {
                    putExtra(EXTRA_MODE, MODE_VOLUNTARY)
                    putExtra(EXTRA_FAST_TYPE, trigger.primaryType.name)
                    putExtra(EXTRA_FAST_DATE_ISO, trigger.fastDate.toString())
                }
                val pi = PendingIntent.getBroadcast(
                    context,
                    trigger.requestCode,
                    intent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                AlarmSchedulingUtils.scheduleReliableAlarm(
                    context = context,
                    alarmManager = manager,
                    triggerAtMillis = trigger.triggerMillis,
                    operation = pi,
                    showIntentRequestCode = SHOW_INTENT_REQUEST_CODE,
                    tag = "VoluntaryFast_${trigger.primaryType.name}"
                )
            }
            Timber.d("Scheduled %d voluntary fasting reminders", triggers.size)
        }

        if (settingsRepository.isQadaReminderEnabled()) {
            val dayOfWeek = settingsRepository.getQadaReminderDayOfWeek()
            val qadaMillis = computeNextQadaTriggerMillis(
                now = now,
                zone = zone,
                dayOfWeek = dayOfWeek,
                hour = settings.reminderHour,
                minute = settings.reminderMinute
            )
            val qadaIntent = Intent(context, VoluntaryFastingReceiver::class.java).apply {
                putExtra(EXTRA_MODE, MODE_QADA)
            }
            val qadaPi = PendingIntent.getBroadcast(
                context,
                QADA_REQUEST_CODE,
                qadaIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            AlarmSchedulingUtils.scheduleReliableAlarm(
                context = context,
                alarmManager = manager,
                triggerAtMillis = qadaMillis,
                operation = qadaPi,
                showIntentRequestCode = QADA_SHOW_INTENT_REQUEST_CODE,
                tag = "QadaFastReminder"
            )
            Timber.d("Scheduled weekly Qada reminder for dayOfWeek=%d at %d", dayOfWeek, qadaMillis)
        }
    }

    suspend fun cancelAll() = mutex.withLock {
        val manager = alarmManager ?: return@withLock
        cancelAllLocked(manager)
    }

    private fun cancelAllLocked(manager: AlarmManager) {
        val baseIntent = Intent(context, VoluntaryFastingReceiver::class.java)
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
        val qadaExisting = PendingIntent.getBroadcast(
            context,
            QADA_REQUEST_CODE,
            baseIntent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        qadaExisting?.let {
            manager.cancel(it)
            it.cancel()
        }
    }

    companion object {
        const val HORIZON_DAYS = 14
        const val REQUEST_CODE_BASE = 11000
        private const val MAX_REQUEST_CODE = 11200
        private const val SHOW_INTENT_REQUEST_CODE = 11299
        const val QADA_REQUEST_CODE = 11250
        private const val QADA_SHOW_INTENT_REQUEST_CODE = 11298
        const val EXTRA_MODE = "extra_mode"
        const val MODE_VOLUNTARY = "VOLUNTARY"
        const val MODE_QADA = "QADA"
        const val EXTRA_FAST_TYPE = "extra_fast_type"
        const val EXTRA_FAST_DATE_ISO = "extra_fast_date_iso"

        fun computeNextQadaTriggerMillis(
            now: LocalDateTime,
            zone: ZoneId,
            dayOfWeek: Int,
            hour: Int,
            minute: Int
        ): Long {
            val targetDow = DayOfWeek.of(dayOfWeek.coerceIn(1, 7))
            val safeHour = hour.coerceIn(0, 23)
            val safeMinute = minute.coerceIn(0, 59)
            var candidate = now.toLocalDate().atTime(safeHour, safeMinute)
            var daysAhead = (targetDow.value - candidate.dayOfWeek.value + 7) % 7
            if (daysAhead == 0 && !candidate.isAfter(now)) {
                daysAhead = 7
            }
            candidate = candidate.plusDays(daysAhead.toLong())
            return candidate.atZone(zone).toInstant().toEpochMilli()
        }

        fun computeTriggers(
            now: LocalDateTime,
            zone: ZoneId,
            hijriOffset: Int,
            enabledTypes: Set<VoluntaryFastType>,
            reminderHour: Int,
            reminderMinute: Int,
            horizonDays: Int = HORIZON_DAYS
        ): List<ScheduledFastTrigger> {
            if (enabledTypes.isEmpty()) return emptyList()
            val today = now.toLocalDate()
            val results = mutableListOf<ScheduledFastTrigger>()
            var nextCode = REQUEST_CODE_BASE
            for (dayOffset in 1..horizonDays) {
                val fastDate = today.plusDays(dayOffset.toLong())
                val matched = VoluntaryFastingEngine.matchingFastTypes(
                    date = fastDate,
                    hijriOffset = hijriOffset,
                    enabledTypes = enabledTypes
                )
                val primary = VoluntaryFastingEngine.pickHighestPriorityType(matched) ?: continue
                val reminderDateTime = fastDate.minusDays(1)
                    .atTime(reminderHour.coerceIn(0, 23), reminderMinute.coerceIn(0, 59))
                if (reminderDateTime.isAfter(now) && nextCode <= MAX_REQUEST_CODE) {
                    results.add(
                        ScheduledFastTrigger(
                            fastDate = fastDate,
                            primaryType = primary,
                            requestCode = nextCode++,
                            triggerMillis = reminderDateTime.atZone(zone).toInstant().toEpochMilli()
                        )
                    )
                }
            }
            return results
        }
    }
}

@AndroidEntryPoint
class VoluntaryFastingReceiver : BroadcastReceiver() {

    @Inject
    lateinit var settingsRepository: SettingsRepository

    @Inject
    lateinit var prayerNotifier: PrayerNotifier

    @Inject
    lateinit var voluntaryFastingScheduler: VoluntaryFastingScheduler

    @Inject
    lateinit var fastingLogDao: FastingLogDao

    override fun onReceive(context: Context, intent: Intent) {
        val mode = intent.getStringExtra(VoluntaryFastingScheduler.EXTRA_MODE) ?: VoluntaryFastingScheduler.MODE_VOLUNTARY

        if (mode == VoluntaryFastingScheduler.MODE_QADA) {
            val pendingResult = goAsync()
            CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                try {
                    if (settingsRepository.isQadaReminderEnabled()) {
                        val owedTotal = settingsRepository.getQadaOwedByYear().values.sum()
                        val completedQada = fastingLogDao.getAll().count { it.type == FastingLogEntity.TYPE_QADA }
                        val remaining = (owedTotal - completedQada).coerceAtLeast(0)
                        if (owedTotal == 0 || remaining > 0) {
                            prayerNotifier.notifyQadaFastingReminder(remaining)
                        }
                    }
                    voluntaryFastingScheduler.rescheduleAll()
                } catch (err: Exception) {
                    Timber.w(err, "VoluntaryFastingReceiver Qada handling failed")
                } finally {
                    pendingResult.finish()
                }
            }
            return
        }

        val typeRaw = intent.getStringExtra(VoluntaryFastingScheduler.EXTRA_FAST_TYPE) ?: return
        val fastType = runCatching { VoluntaryFastType.valueOf(typeRaw) }.getOrNull() ?: return
        val dateRaw = intent.getStringExtra(VoluntaryFastingScheduler.EXTRA_FAST_DATE_ISO)
        val fastDate = dateRaw?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
            ?: LocalDate.now().plusDays(1)

        val pendingResult = goAsync()
        val finished = AtomicBoolean(false)
        fun finishOnce() {
            if (finished.compareAndSet(false, true)) {
                runCatching { pendingResult.finish() }
            }
        }

        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            var asyncAudioStarted = false
            try {
                val settings = settingsRepository.getVoluntaryFastingSettings()
                val hijriOffset = settingsRepository.getHijriDayOffset()
                val stillValid = fastType in settings.enabledTypes &&
                    VoluntaryFastingEngine.matchesType(fastDate, hijriOffset, fastType)
                if (stillValid) {
                    if (settingsRepository.areNotificationsEnabled()) {
                        val isArabic = context.resources.configuration.locales[0]?.language == "ar"
                        val title = context.getString(fastType.titleRes())
                        val hijriLabel = IslamicDateHelper.formatHijri(fastDate, hijriOffset, isArabic)
                        val body = context.getString(R.string.notif_voluntary_fast_body, title, hijriLabel)
                        prayerNotifier.notifyVoluntaryFast(fastTitle = title, dateLabel = body)
                    }
                    val assetPath = ReminderAudioService.resolveAssetPath(
                        type = ReminderAudioService.TYPE_FAST,
                        prayer = fastType.audioKey
                    )
                    val audioAllowed = SakinahAudioCoordinator.getIfInitialized()
                        ?.preCheckShortStart(ShortKind.OTHER)
                        ?: !AdhanPlayerService.playbackState.value.isPlaying
                    if (audioAllowed && assetPath != null && ShortAudioPlayer.hasAsset(context, assetPath)) {
                        asyncAudioStarted = ShortAudioPlayer.playShortAudio(
                            context = context,
                            assetPath = assetPath,
                            shortKind = ShortKind.OTHER,
                            onComplete = { finishOnce() }
                        )
                    }
                }
                voluntaryFastingScheduler.rescheduleAll()
            } catch (err: Exception) {
                Timber.w(err, "VoluntaryFastingReceiver failed for %s", fastType)
            } finally {
                if (!asyncAudioStarted) {
                    finishOnce()
                }
            }
        }
    }

    private fun VoluntaryFastType.titleRes(): Int = when (this) {
        VoluntaryFastType.SHAWWAL_SIX -> R.string.fast_shawwal_title
        VoluntaryFastType.TASUA_ASHURA -> R.string.fast_tasua_ashura_title
        VoluntaryFastType.MONDAY_THURSDAY -> R.string.fast_mon_thu_title
        VoluntaryFastType.DAWUD -> R.string.fast_dawud_title
        VoluntaryFastType.DHUL_HIJJAH_NINE -> R.string.fast_dhul_hijjah_nine_title
        VoluntaryFastType.ARAFAH -> R.string.fast_arafah_title
        VoluntaryFastType.WHITE_DAYS -> R.string.fast_white_days_title
    }
}
