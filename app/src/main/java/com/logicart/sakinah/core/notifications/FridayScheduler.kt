package com.logicart.sakinah.core.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.content.ContextCompat
import com.logicart.sakinah.core.audio.AdhanPlayerService
import com.logicart.sakinah.core.audio.MuezzinRegistry
import com.logicart.sakinah.core.audio.ShortAudioPlayer
import com.logicart.sakinah.core.audio.ShortKind
import com.logicart.sakinah.core.data.prefs.PerPrayerSettings
import com.logicart.sakinah.core.data.prefs.SettingsRepository
import com.logicart.sakinah.core.prayer.PrayerEngine
import com.logicart.sakinah.core.prayer.PrayerName
import dagger.hilt.android.AndroidEntryPoint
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

@Singleton
class FridayScheduler @Inject constructor(
    @dagger.hilt.android.qualifiers.ApplicationContext private val context: Context,
    private val settingsRepository: SettingsRepository,
    private val prayerEngine: PrayerEngine
) {
    private val mutex = Mutex()
    private val alarmManager: AlarmManager?
        get() = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager

    suspend fun rescheduleAll(cancelEndAlarm: Boolean = true) = mutex.withLock {
        val manager = alarmManager ?: return@withLock
        cancelAllLocked(manager, cancelEndAlarm)

        val settings = settingsRepository.getFridaySettings()
        if (!settings.kahfEnabled &&
            !settings.firstAdhanEnabled &&
            !settings.secondAdhanEnabled &&
            !settings.khutbahDndEnabled
        ) {
            return@withLock
        }

        val location = settingsRepository.getCurrentLocation()
        val lat = location?.latitude ?: 30.0444
        val lng = location?.longitude ?: 31.2357
        val method = settingsRepository.getCurrentMethod()
        val madhab = settingsRepository.getCurrentMadhab()

        val zone = ZoneId.systemDefault()
        val now = LocalDateTime.now(zone)
        val fridays = nextFridays(now.toLocalDate(), HORIZON_DAYS)
        var scheduled = 0

        fridays.forEachIndexed { idx, fridayDate ->
            val dhuhrTime = prayerEngine.calculate(lat, lng, fridayDate, method, madhab).dhuhr

            if (settings.kahfEnabled) {
                val kahfTime = fridayDate.atTime(settings.kahfHour, settings.kahfMinute)
                if (kahfTime.isAfter(now)) {
                    scheduleEvent(
                        manager = manager,
                        requestCode = kahfRequestCode(idx),
                        triggerAtMillis = kahfTime.atZone(zone).toInstant().toEpochMilli(),
                        type = TYPE_KAHF,
                        muezzinId = null,
                        showIntentCode = SHOW_INTENT_KAHF
                    )
                    scheduled++
                }
            }

            if (settings.firstAdhanEnabled) {
                val firstAdhanTime = computeBeforeDhuhr(dhuhrTime, settings.firstAdhanMinutesBeforeDhuhr)
                if (firstAdhanTime.isAfter(now)) {
                    scheduleEvent(
                        manager = manager,
                        requestCode = firstAdhanRequestCode(idx),
                        triggerAtMillis = firstAdhanTime.atZone(zone).toInstant().toEpochMilli(),
                        type = TYPE_FIRST_ADHAN,
                        muezzinId = settings.firstAdhanMuezzinId,
                        showIntentCode = SHOW_INTENT_FIRST_ADHAN
                    )
                    scheduled++
                }
            }

            if (settings.secondAdhanEnabled) {
                val secondAdhanTime = computeBeforeDhuhr(dhuhrTime, settings.secondAdhanMinutesBeforeDhuhr)
                if (secondAdhanTime.isAfter(now)) {
                    scheduleEvent(
                        manager = manager,
                        requestCode = secondAdhanRequestCode(idx),
                        triggerAtMillis = secondAdhanTime.atZone(zone).toInstant().toEpochMilli(),
                        type = TYPE_SECOND_ADHAN,
                        muezzinId = settings.secondAdhanMuezzinId,
                        showIntentCode = SHOW_INTENT_SECOND_ADHAN
                    )
                    scheduled++
                }
            }

            if (settings.khutbahDndEnabled && FocusModeHelper.hasPermission(context)) {
                val (dndStart, _) = computeKhutbahWindow(
                    dhuhrTime = dhuhrTime,
                    startOffsetMinutes = settings.khutbahDndStartOffsetMinutes,
                    durationMinutes = settings.khutbahDndDurationMinutes
                )
                if (dndStart.isAfter(now)) {
                    scheduleEvent(
                        manager = manager,
                        requestCode = khutbahStartRequestCode(idx),
                        triggerAtMillis = dndStart.atZone(zone).toInstant().toEpochMilli(),
                        type = TYPE_KHUTBAH_DND_START,
                        muezzinId = null,
                        showIntentCode = SHOW_INTENT_KHUTBAH
                    )
                    scheduled++
                }
            }
        }

        Timber.d("Scheduled %d Friday special alarms", scheduled)
    }

    fun scheduleKhutbahEnd(durationMinutes: Int) {
        val manager = alarmManager ?: return
        val zone = ZoneId.systemDefault()
        val endTime = LocalDateTime.now(zone).plusMinutes(durationMinutes.coerceIn(15, 90).toLong())
        scheduleEvent(
            manager = manager,
            requestCode = KHUTBAH_END_REQUEST_CODE,
            triggerAtMillis = endTime.atZone(zone).toInstant().toEpochMilli(),
            type = TYPE_KHUTBAH_DND_END,
            muezzinId = null,
            showIntentCode = SHOW_INTENT_KHUTBAH_END
        )
    }

    suspend fun cancelAll(cancelEndAlarm: Boolean = true) = mutex.withLock {
        val manager = alarmManager ?: return@withLock
        cancelAllLocked(manager, cancelEndAlarm)
    }

    private fun cancelAllLocked(manager: AlarmManager, cancelEndAlarm: Boolean) {
        val baseIntent = Intent(context, FridayAlarmReceiver::class.java)
        for (idx in 0 until MAX_FRIDAY_OCCURRENCES) {
            cancelCode(manager, baseIntent, kahfRequestCode(idx))
            cancelCode(manager, baseIntent, firstAdhanRequestCode(idx))
            cancelCode(manager, baseIntent, secondAdhanRequestCode(idx))
            cancelCode(manager, baseIntent, khutbahStartRequestCode(idx))
        }
        if (cancelEndAlarm) {
            cancelCode(manager, baseIntent, KHUTBAH_END_REQUEST_CODE)
        }
    }

    private fun cancelCode(manager: AlarmManager, baseIntent: Intent, requestCode: Int) {
        val pi = PendingIntent.getBroadcast(
            context,
            requestCode,
            baseIntent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        pi?.let {
            manager.cancel(it)
            it.cancel()
        }
    }

    private fun scheduleEvent(
        manager: AlarmManager,
        requestCode: Int,
        triggerAtMillis: Long,
        type: String,
        muezzinId: String?,
        showIntentCode: Int
    ) {
        val intent = Intent(context, FridayAlarmReceiver::class.java).apply {
            putExtra(EXTRA_FRIDAY_EVENT_TYPE, type)
            if (muezzinId != null) {
                putExtra(EXTRA_MUEZZIN_ID, muezzinId)
            }
        }
        val pi = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        AlarmSchedulingUtils.scheduleReliableAlarm(
            context = context,
            alarmManager = manager,
            triggerAtMillis = triggerAtMillis,
            operation = pi,
            showIntentRequestCode = showIntentCode,
            tag = "Friday_$type"
        )
    }

    companion object {
        const val HORIZON_DAYS = 14
        private const val MAX_FRIDAY_OCCURRENCES = 3

        const val EXTRA_FRIDAY_EVENT_TYPE = "extra_friday_event_type"
        const val EXTRA_MUEZZIN_ID = "extra_muezzin_id"

        const val TYPE_KAHF = "FRIDAY_KAHF"
        const val TYPE_FIRST_ADHAN = "FRIDAY_FIRST_ADHAN"
        const val TYPE_SECOND_ADHAN = "FRIDAY_SECOND_ADHAN"
        const val TYPE_KHUTBAH_DND_START = "FRIDAY_KHUTBAH_DND_START"
        const val TYPE_KHUTBAH_DND_END = "FRIDAY_KHUTBAH_DND_END"

        private const val KHUTBAH_END_REQUEST_CODE = 7500
        private const val SHOW_INTENT_KAHF = 7901
        private const val SHOW_INTENT_FIRST_ADHAN = 7902
        private const val SHOW_INTENT_SECOND_ADHAN = 7903
        private const val SHOW_INTENT_KHUTBAH = 7904
        private const val SHOW_INTENT_KHUTBAH_END = 7905

        fun kahfRequestCode(index: Int): Int = 7100 + index
        fun firstAdhanRequestCode(index: Int): Int = 7200 + index
        fun secondAdhanRequestCode(index: Int): Int = 7300 + index
        fun khutbahStartRequestCode(index: Int): Int = 7400 + index

        fun nextFridays(fromDate: LocalDate, horizonDays: Int = HORIZON_DAYS): List<LocalDate> {
            return (0L until horizonDays.toLong())
                .map { fromDate.plusDays(it) }
                .filter { it.dayOfWeek == DayOfWeek.FRIDAY }
        }

        fun computeBeforeDhuhr(dhuhrTime: LocalDateTime, minutesBefore: Int): LocalDateTime =
            dhuhrTime.minusMinutes(minutesBefore.coerceAtLeast(1).toLong())

        fun computeKhutbahWindow(
            dhuhrTime: LocalDateTime,
            startOffsetMinutes: Int,
            durationMinutes: Int
        ): Pair<LocalDateTime, LocalDateTime> {
            val start = dhuhrTime.plusMinutes(startOffsetMinutes.coerceAtLeast(0).toLong())
            val end = start.plusMinutes(durationMinutes.coerceIn(15, 90).toLong())
            return start to end
        }
    }
}

@AndroidEntryPoint
class FridayAlarmReceiver : BroadcastReceiver() {

    @Inject
    lateinit var settingsRepository: SettingsRepository

    @Inject
    lateinit var prayerNotifier: PrayerNotifier

    @Inject
    lateinit var fridayScheduler: FridayScheduler

    @Inject
    lateinit var focusModeScheduler: FocusModeScheduler

    override fun onReceive(context: Context, intent: Intent) {
        val type = intent.getStringExtra(FridayScheduler.EXTRA_FRIDAY_EVENT_TYPE) ?: return
        val intentMuezzinId = intent.getStringExtra(FridayScheduler.EXTRA_MUEZZIN_ID)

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
                val settings = settingsRepository.getFridaySettings()
                val notificationsEnabled = settingsRepository.areNotificationsEnabled()

                when (type) {
                    FridayScheduler.TYPE_KAHF -> {
                        if (settings.kahfEnabled) {
                            if (notificationsEnabled) {
                                prayerNotifier.notifyFridayKahf()
                            }
                            if (ShortAudioPlayer.hasAsset(context, KAHF_ASSET_PATH)) {
                                asyncAudioStarted = ShortAudioPlayer.playShortAudio(
                                    context = context,
                                    assetPath = KAHF_ASSET_PATH,
                                    shortKind = ShortKind.OTHER,
                                    onComplete = { finishOnce() }
                                )
                            }
                        }
                        fridayScheduler.rescheduleAll(cancelEndAlarm = false)
                    }

                    FridayScheduler.TYPE_FIRST_ADHAN -> {
                        if (settings.firstAdhanEnabled) {
                            val muezzinId = settings.firstAdhanMuezzinId
                                .ifBlank { intentMuezzinId ?: PerPrayerSettings.DEFAULT_MUEZZIN_ID }
                            val resolved = MuezzinRegistry.byId(muezzinId)
                            startAdhanService(context, resolved.id)
                            if (notificationsEnabled) {
                                prayerNotifier.notifyFridayAdhan(isFirst = true, muezzinId = resolved.id)
                            }
                        }
                        fridayScheduler.rescheduleAll(cancelEndAlarm = false)
                    }

                    FridayScheduler.TYPE_SECOND_ADHAN -> {
                        if (settings.secondAdhanEnabled) {
                            val muezzinId = settings.secondAdhanMuezzinId
                                .ifBlank { intentMuezzinId ?: PerPrayerSettings.DEFAULT_MUEZZIN_ID }
                            val resolved = MuezzinRegistry.byId(muezzinId)
                            startAdhanService(context, resolved.id)
                            if (notificationsEnabled) {
                                prayerNotifier.notifyFridayAdhan(isFirst = false, muezzinId = resolved.id)
                            }
                        }
                        fridayScheduler.rescheduleAll(cancelEndAlarm = false)
                    }

                    FridayScheduler.TYPE_KHUTBAH_DND_START -> {
                        if (settings.khutbahDndEnabled && FocusModeHelper.hasPermission(context)) {
                            val nowMs = System.currentTimeMillis()
                            val currentManagedEnd = maxOf(
                                settingsRepository.getFocusModeEndTimeMs(),
                                settingsRepository.getDndManagedEndEpochMs()
                            )
                            val appDndActive = settingsRepository.isFocusModeActive() ||
                                settingsRepository.isFridayKhutbahDndActive() ||
                                settingsRepository.isRamadanQiyamDndActive()
                            val merge = FocusModeHelper.resolveDndMerge(
                                nowEpochMs = nowMs,
                                currentManagedEndEpochMs = currentManagedEnd,
                                requestedDurationMinutes = settings.khutbahDndDurationMinutes,
                                isAppDndActive = appDndActive,
                                isSystemDndActive = FocusModeHelper.isAnyDndActive(context)
                            )
                            if (!appDndActive && settingsRepository.getFocusModePrevFilter() == null) {
                                settingsRepository.setFocusModePrevFilter(
                                    FocusModeHelper.getCurrentInterruptionFilter(context)
                                )
                            }
                            val activatedOrKept = if (merge.shouldActivateSystemDnd) {
                                FocusModeHelper.activateDnd(context)
                            } else {
                                true
                            }
                            if (activatedOrKept) {
                                settingsRepository.setFocusModeEndTimeMs(merge.mergedEndEpochMs)
                                settingsRepository.setDndManagedEndEpochMs(merge.mergedEndEpochMs)
                                settingsRepository.setFridayKhutbahDndActive(true)
                                fridayScheduler.scheduleKhutbahEnd(settings.khutbahDndDurationMinutes)
                                focusModeScheduler.scheduleEndAt(merge.mergedEndEpochMs)
                                if (merge.wasExtended) {
                                    Timber.i("Khutbah DND merged/extended existing DND until %d", merge.mergedEndEpochMs)
                                } else {
                                    Timber.d("Khutbah DND activated for %d minutes", settings.khutbahDndDurationMinutes)
                                }
                            } else if (!appDndActive) {
                                settingsRepository.setFocusModePrevFilter(null)
                            }
                        }
                        fridayScheduler.rescheduleAll(cancelEndAlarm = false)
                    }

                    FridayScheduler.TYPE_KHUTBAH_DND_END -> {
                        if (settingsRepository.isFridayKhutbahDndActive()) {
                            settingsRepository.setFridayKhutbahDndActive(false)
                            val managedEnd = maxOf(
                                settingsRepository.getFocusModeEndTimeMs(),
                                settingsRepository.getDndManagedEndEpochMs()
                            )
                            val nowMs = System.currentTimeMillis()
                            val otherAppDndActive = settingsRepository.isFocusModeActive() ||
                                settingsRepository.isRamadanQiyamDndActive()
                            if (nowMs >= managedEnd - FocusModeHelper.END_TOLERANCE_MS && !otherAppDndActive) {
                                val prevFilter = settingsRepository.getFocusModePrevFilter()
                                FocusModeHelper.deactivateDnd(context, prevFilter)
                                settingsRepository.clearFocusModeRuntimeState()
                                Timber.d("Khutbah DND deactivated and restored filter=%s", prevFilter)
                            } else {
                                Timber.i("Khutbah DND ended, keeping DND active for merged window until %d", managedEnd)
                            }
                        }
                        fridayScheduler.rescheduleAll(cancelEndAlarm = false)
                    }
                }
            } catch (err: Exception) {
                Timber.w(err, "FridayAlarmReceiver failed for type=%s", type)
            } finally {
                if (!asyncAudioStarted) {
                    finishOnce()
                }
            }
        }
    }

    private fun startAdhanService(context: Context, muezzinId: String) {
        runCatching {
            ContextCompat.startForegroundService(
                context,
                AdhanPlayerService.startIntent(
                    context = context,
                    muezzinId = muezzinId,
                    previewMode = false,
                    prayerName = PrayerName.DHUHR.name
                )
            )
        }.onFailure { err ->
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                Timber.e(err, "Failed starting Friday AdhanPlayerService")
            } else {
                Timber.e(err, "Failed starting Friday AdhanPlayerService")
            }
        }
    }

    companion object {
        const val KAHF_ASSET_PATH = "audio/reminders/friday_kahf.mp3"
    }
}
