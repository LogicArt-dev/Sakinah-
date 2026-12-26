package com.logicart.sakinah.core.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import com.logicart.sakinah.R
import com.logicart.sakinah.core.audio.AdhanPlayerService
import com.logicart.sakinah.core.audio.QuranRandomRepository
import com.logicart.sakinah.core.audio.RadioPlayerService
import com.logicart.sakinah.core.audio.RuqyahPlayerService
import com.logicart.sakinah.core.audio.ShortAudioPlayer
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
        private const val REQUEST_CODE = 12000
        private const val SHOW_INTENT_REQUEST_CODE = 12099

        fun findNextTriggerMillis(
            nowMillis: Long,
            zone: ZoneId,
            intervalMinutes: Int,
            startHour: Int,
            endHour: Int,
            jitterFactor: Double = 1.0
        ): Long {
            val safeStart = startHour.coerceIn(0, 22)
            val safeEnd = endHour.coerceIn(safeStart + 1, 23)
            val safeInterval = intervalMinutes.coerceIn(3, 60)

            val minDelayMin = (safeInterval * 0.75).toInt().coerceAtLeast(3)
            val maxDelayMin = (safeInterval * 1.25).toInt().coerceAtLeast(minDelayMin)
            val delayMin = (minDelayMin + ((maxDelayMin - minDelayMin) * jitterFactor.coerceIn(0.0, 1.0))).toLong()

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
            val candidate = nowZdt.plusMinutes(delayMin)
            return if (!candidate.isAfter(windowEnd)) {
                candidate.toInstant().toEpochMilli()
            } else {
                today.plusDays(1).atTime(safeStart, 0).atZone(zone).toInstant().toEpochMilli()
            }
        }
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
            var asyncAudioStarted = false
            try {
                val settings = settingsRepository.getQuranRandomSettings()
                if (settings.enabled) {
                    val clips = QuranRandomRepository.loadClips(context)
                    val clip = QuranRandomRepository.pickRandomClip(clips, settings.selectedFilters, Random.Default)
                    val busyAudio = AdhanPlayerService.playbackState.value.isPlaying ||
                        RadioPlayerService.state.value.isPlaying ||
                        RuqyahPlayerService.state.value.isPlaying
                    if (clip != null) {
                        if (settingsRepository.areNotificationsEnabled()) {
                            val isArabic = context.resources.configuration.locales[0]?.language == "ar"
                            val title = if (clip.surah.isNotBlank()) {
                                context.getString(R.string.notif_quran_random_title, clip.surah, clip.ayah)
                            } else {
                                context.getString(R.string.quran_random_title)
                            }
                            val body = if (!isArabic && !clip.textEn.isNullOrBlank()) {
                                "${clip.textAr}\n${clip.textEn}"
                            } else clip.textAr
                            prayerNotifier.notifyQuranRandom(title, body.ifBlank { title })
                        }
                        if (!busyAudio) {
                            val assetPath = "${QuranRandomRepository.AUDIO_DIR}/${clip.file.substringAfterLast('/')}"
                            val volume = settingsRepository.getAdhanVolume()
                            asyncAudioStarted = ShortAudioPlayer.playShortAudio(
                                context = context,
                                assetPath = assetPath,
                                volume = volume,
                                usage = AudioAttributes.USAGE_MEDIA,
                                contentType = AudioAttributes.CONTENT_TYPE_SPEECH,
                                onComplete = { finishOnce() }
                            )
                        }
                    }
                }
                quranRandomScheduler.rescheduleAll()
            } catch (err: Exception) {
                Timber.w(err, "QuranRandomReceiver failed")
            } finally {
                if (!asyncAudioStarted) {
                    finishOnce()
                }
            }
        }
    }
}
