package com.logicart.sakinah.core.notifications

import android.app.AlarmManager
import android.app.ForegroundServiceStartNotAllowedException
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.os.Build
import androidx.core.content.ContextCompat
import com.logicart.sakinah.R
import com.logicart.sakinah.core.audio.AdhanAudioPolicy
import com.logicart.sakinah.core.audio.AdhanPlayerService
import com.logicart.sakinah.core.audio.QuranRandomRepository
import com.logicart.sakinah.core.audio.RadioPlayerService
import com.logicart.sakinah.core.audio.ReminderAudioService
import com.logicart.sakinah.core.audio.RuqyahPlayerService
import com.logicart.sakinah.core.data.prefs.SettingsRepository
import dagger.hilt.android.AndroidEntryPoint
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import timber.log.Timber
import java.time.Instant
import java.time.ZoneId
import java.util.concurrent.atomic.AtomicBoolean
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.random.Random

@Singleton
class QuranRandomScheduler @Inject constructor(
    @ApplicationContext private val context: Context,
    private val settingsRepository: SettingsRepository
) {
    private val mutex = Mutex()
    private val alarmManager: AlarmManager?
        get() = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager

    suspend fun rescheduleAll() = mutex.withLock {
        val manager = alarmManager ?: return@withLock
        cancelLocked(manager)

        val settings = settingsRepository.getQuranRandomSettings()
        if (!settings.enabled) return@withLock

        val clips = QuranRandomRepository.loadClips(context)
        if (clips.isEmpty()) {
            Timber.d("Random Quran index/clips missing; clearing alarms")
            return@withLock
        }

        val zone = ZoneId.systemDefault()
        val triggerMillis = findNextTriggerMillis(
            nowMillis = System.currentTimeMillis(),
            zone = zone,
            intervalMinutes = settings.intervalMinutes,
            startHour = settings.startHour,
            endHour = settings.endHour
        )
        val pending = createPendingIntent()
        AlarmSchedulingUtils.scheduleReliableAlarm(
            context = context,
            alarmManager = manager,
            triggerAtMillis = triggerMillis,
            operation = pending,
            showIntentRequestCode = SHOW_INTENT_REQUEST_CODE,
            tag = "QuranRandom"
        )
        Timber.d("Scheduled next Random Quran audio notification at %d", triggerMillis)
    }

    suspend fun cancel() = mutex.withLock {
        val manager = alarmManager ?: return@withLock
        cancelLocked(manager)
    }

    private fun cancelLocked(manager: AlarmManager) {
        val existing = PendingIntent.getBroadcast(
            context,
            REQUEST_CODE,
            Intent(context, QuranRandomReceiver::class.java),
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (existing != null) {
            manager.cancel(existing)
            existing.cancel()
        }
    }

    private fun createPendingIntent(): PendingIntent {
        return PendingIntent.getBroadcast(
            context,
            REQUEST_CODE,
            Intent(context, QuranRandomReceiver::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    companion object {
        const val REQUEST_CODE = 6500
        private const val SHOW_INTENT_REQUEST_CODE = 6599
        private const val QURAN_CLIP_TIMEOUT_MS = 60_000L

        fun findNextTriggerMillis(
            nowMillis: Long,
            zone: ZoneId,
            intervalMinutes: Int,
            startHour: Int,
            endHour: Int
        ): Long {
            val safeStart = startHour.coerceIn(0, 22)
            val safeEnd = endHour.coerceIn(safeStart + 1, 23)
            val safeInterval = intervalMinutes.coerceIn(3, 60).toLong()

            val nowZdt = Instant.ofEpochMilli(nowMillis).atZone(zone)
            val today = nowZdt.toLocalDate()
            val windowStart = today.atTime(safeStart, 0).atZone(zone)
            val windowEnd = today.atTime(safeEnd, 0).atZone(zone)

            if (nowZdt.isBefore(windowStart)) {
                return windowStart.toInstant().toEpochMilli()
            }
            if (!nowZdt.isBefore(windowEnd)) {
                return today.plusDays(1).atTime(safeStart, 0).atZone(zone).toInstant().toEpochMilli()
            }
            val candidate = nowZdt.plusMinutes(safeInterval)
            return if (!candidate.isAfter(windowEnd)) {
                candidate.toInstant().toEpochMilli()
            } else {
                today.plusDays(1).atTime(safeStart, 0).atZone(zone).toInstant().toEpochMilli()
            }
        }

        internal fun clipTimeoutMs(): Long = QURAN_CLIP_TIMEOUT_MS
    }
}

@AndroidEntryPoint
class QuranRandomReceiver : BroadcastReceiver() {

    @Inject
    lateinit var settingsRepository: SettingsRepository

    @Inject
    lateinit var prayerNotifier: PrayerNotifier

    @Inject
    lateinit var quranRandomScheduler: QuranRandomScheduler

    override fun onReceive(context: Context, intent: Intent) {
        val pendingResult = goAsync()
        val finished = AtomicBoolean(false)
        fun finishOnce() {
            if (finished.compareAndSet(false, true)) {
                runCatching { pendingResult.finish() }
            }
        }

        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val settings = settingsRepository.getQuranRandomSettings()
                if (settings.enabled) {
                    val clips = QuranRandomRepository.loadClips(context)
                    val clip = QuranRandomRepository.pickRandomClip(clips, settings.selectedFilters, Random.Default)
                    val busyAudio = AdhanPlayerService.playbackState.value.isPlaying ||
                        RadioPlayerService.state.value.isPlaying ||
                        RuqyahPlayerService.state.value.isPlaying ||
                        AdhanAudioPolicy.isCallActive(context)
                    if (clip != null) {
                        val isArabic = context.resources.configuration.locales[0]?.language == "ar"
                        val title = if (clip.surah.isNotBlank() && clip.ayah > 0) {
                            context.getString(R.string.notif_quran_random_title, clip.surah, clip.ayah)
                        } else {
                            context.getString(R.string.notif_quran_random_fallback_title)
                        }
                        val body = if (!isArabic && !clip.textEn.isNullOrBlank()) {
                            "${clip.textAr}\n${clip.textEn}".trim()
                        } else {
                            clip.textAr
                        }.ifBlank { title }

                        if (settingsRepository.areNotificationsEnabled()) {
                            prayerNotifier.notifyQuranRandom(title, body)
                        }
                        if (!busyAudio) {
                            val assetPath = "${QuranRandomRepository.AUDIO_DIR}/${clip.file.substringAfterLast('/')}"
                            val serviceIntent = ReminderAudioService.playAssetIntent(
                                context = context,
                                assetPath = assetPath,
                                title = title,
                                body = body,
                                color = PrayerColors.argbForDailyDhikr(),
                                tag = "quran_random",
                                suppressAlertNotification = true,
                                timeoutMs = QuranRandomScheduler.clipTimeoutMs(),
                                audioUsage = AudioAttributes.USAGE_MEDIA
                            )
                            try {
                                ContextCompat.startForegroundService(context, serviceIntent)
                            } catch (err: Exception) {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                                    err is ForegroundServiceStartNotAllowedException
                                ) {
                                    Timber.w(err, "Foreground service start blocked for random Quran clip")
                                } else {
                                    Timber.w(err, "Failed starting ReminderAudioService for random Quran clip")
                                }
                            }
                        }
                    }
                }
                quranRandomScheduler.rescheduleAll()
            } catch (err: Exception) {
                Timber.w(err, "QuranRandomReceiver failed")
            } finally {
                finishOnce()
            }
        }
    }
}
