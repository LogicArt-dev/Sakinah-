package com.logicart.sakinah.core.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.logicart.sakinah.core.audio.AdhanPlayerService
import com.logicart.sakinah.core.audio.ReminderAudioService
import com.logicart.sakinah.core.audio.SakinahAudioCoordinator
import com.logicart.sakinah.core.audio.ShortAudioPlayer
import com.logicart.sakinah.core.audio.ShortKind
import com.logicart.sakinah.core.data.prefs.SettingsRepository
import com.logicart.sakinah.core.prayer.PrayerEngine
import dagger.hilt.android.AndroidEntryPoint
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import timber.log.Timber
import java.time.LocalDateTime
import java.time.ZoneId
import java.util.concurrent.atomic.AtomicBoolean
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class EidTakbeerScheduler @Inject constructor(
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

        val fitrEnabled = settingsRepository.isEidFitrTakbeerEnabled()
        val adhaEnabled = settingsRepository.isEidAdhaTakbeerEnabled()
        if (!fitrEnabled && !adhaEnabled) return@withLock

        val location = settingsRepository.getCurrentLocation() ?: return@withLock
        val method = settingsRepository.getCurrentMethod()
        val madhab = settingsRepository.getCurrentMadhab()
        val hijriOffset = settingsRepository.getHijriDayOffset()
        val adhaFreq = settingsRepository.getEidAdhaTakbeerFrequency()
        val zone = ZoneId.systemDefault()
        val now = LocalDateTime.now(zone)

        val triggers = EidTakbeerCalculator.computeTriggers(
            today = now.toLocalDate(),
            now = now,
            zone = zone,
            hijriOffset = hijriOffset,
            fitrEnabled = fitrEnabled,
            adhaEnabled = adhaEnabled,
            adhaFrequency = adhaFreq,
            timesProvider = { date ->
                prayerEngine.calculate(
                    latitude = location.latitude,
                    longitude = location.longitude,
                    date = date,
                    method = method,
                    madhab = madhab
                )
            }
        )

        for (trigger in triggers) {
            val intent = Intent(context, EidTakbeerReceiver::class.java).apply {
                putExtra(EXTRA_IS_ADHA, trigger.isAdha)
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
                tag = if (trigger.isAdha) "EidAdhaTakbeer" else "EidFitrTakbeer"
            )
        }
        Timber.d("Scheduled %d Eid Takbeer alarms", triggers.size)
    }

    suspend fun cancelAll() = mutex.withLock {
        val manager = alarmManager ?: return@withLock
        cancelAllLocked(manager)
    }

    private fun cancelAllLocked(manager: AlarmManager) {
        val baseIntent = Intent(context, EidTakbeerReceiver::class.java)
        for (reqCode in EidTakbeerCalculator.REQUEST_CODE_BASE..MAX_REQUEST_CODE) {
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

    companion object {
        const val EXTRA_IS_ADHA = "extra_eid_is_adha"
        private const val MAX_REQUEST_CODE = EidTakbeerCalculator.REQUEST_CODE_BASE + 195
        private const val SHOW_INTENT_REQUEST_CODE = 10299
    }
}

@AndroidEntryPoint
class EidTakbeerReceiver : BroadcastReceiver() {

    @Inject
    lateinit var settingsRepository: SettingsRepository

    @Inject
    lateinit var prayerNotifier: PrayerNotifier

    @Inject
    lateinit var eidTakbeerScheduler: EidTakbeerScheduler

    override fun onReceive(context: Context, intent: Intent) {
        val isAdha = intent.getBooleanExtra(EidTakbeerScheduler.EXTRA_IS_ADHA, false)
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
                val enabled = if (isAdha) {
                    settingsRepository.isEidAdhaTakbeerEnabled()
                } else {
                    settingsRepository.isEidFitrTakbeerEnabled()
                }
                if (enabled) {
                    if (settingsRepository.areNotificationsEnabled()) {
                        prayerNotifier.notifyEidTakbeer(isAdha = isAdha)
                    }
                    val assetPath = ReminderAudioService.resolveAssetPath(
                        type = ReminderAudioService.TYPE_TAKBEER,
                        prayer = if (isAdha) "ADHA" else "FITR"
                    )
                    val audioAllowed = SakinahAudioCoordinator.getIfInitialized()
                        ?.preCheckShortStart(ShortKind.TAKBEER)
                        ?: !AdhanPlayerService.playbackState.value.isPlaying
                    if (audioAllowed && assetPath != null && ShortAudioPlayer.hasAsset(context, assetPath)) {
                        val volume = settingsRepository.getAdhanVolume()
                        asyncAudioStarted = ShortAudioPlayer.playShortAudio(
                            context = context,
                            assetPath = assetPath,
                            volume = volume,
                            shortKind = ShortKind.TAKBEER,
                            onComplete = { finishOnce() }
                        )
                    }
                }
                eidTakbeerScheduler.rescheduleAll()
            } catch (err: Exception) {
                Timber.w(err, "EidTakbeerReceiver failed (isAdha=%s)", isAdha)
            } finally {
                if (!asyncAudioStarted) {
                    finishOnce()
                }
            }
        }
    }
}
