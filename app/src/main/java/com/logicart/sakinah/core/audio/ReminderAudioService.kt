package com.logicart.sakinah.core.audio

import android.Manifest
import android.app.Notification
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.Ringtone
import android.media.RingtoneManager
import android.media.ToneGenerator
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.logicart.sakinah.R
import com.logicart.sakinah.core.data.prefs.SettingsRepository
import com.logicart.sakinah.core.notifications.NotificationChannels
import com.logicart.sakinah.main.MainActivity
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import timber.log.Timber
import java.time.DayOfWeek
import java.time.LocalDate
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean
import javax.inject.Inject

@AndroidEntryPoint
class ReminderAudioService : Service() {

    @Inject
    lateinit var settingsRepository: SettingsRepository

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var tts: TextToSpeech? = null
    private var fallbackRingtone: Ringtone? = null
    private var fallbackToneGenerator: ToneGenerator? = null
    private var wakeLock: PowerManager.WakeLock? = null
    private var timeoutJob: Job? = null
    private var executionJob: Job? = null
    private val isActive = AtomicBoolean(false)

    override fun onCreate() {
        super.onCreate()
        NotificationChannels.createAll(this)
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action != ACTION_PLAY_REMINDER) {
            stopSelf(startId)
            return START_NOT_STICKY
        }

        val type = intent.getStringExtra(EXTRA_TYPE) ?: TYPE_SALAWAT
        val prayer = intent.getStringExtra(EXTRA_PRAYER)
        val isFriday = LocalDate.now().dayOfWeek == DayOfWeek.FRIDAY
        val title = resolveNotificationTitle(this, type, prayer, isFriday)
        val spokenText = resolveReminderText(this, type, prayer, isFriday)

        if (!promoteToForeground(title, spokenText)) {
            stopAndSelf()
            return START_NOT_STICKY
        }

        playReminder(title, spokenText, type, prayer)
        return START_NOT_STICKY
    }

    private fun promoteToForeground(title: String, body: String): Boolean {
        return try {
            val notification = buildNotification(title, body, ongoing = true)
            val serviceType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
            } else {
                0
            }
            ServiceCompat.startForeground(this, NOTIFICATION_ID, notification, serviceType)
            true
        } catch (err: Exception) {
            Timber.e(err, "Failed to start ReminderAudioService foreground")
            false
        }
    }

    private fun playReminder(title: String, spokenText: String, type: String, prayer: String?) {
        if (!isActive.compareAndSet(false, true)) {
            Timber.d("ReminderAudioService already active; ignoring duplicate trigger")
            return
        }

        acquireWakeLock()
        postAlertNotification(title, spokenText)

        timeoutJob?.cancel()
        timeoutJob = serviceScope.launch {
            delay(SAFETY_TIMEOUT_MS)
            Timber.d("ReminderAudioService safety timeout reached; stopping")
            stopAndSelf()
        }

        executionJob?.cancel()
        executionJob = serviceScope.launch {
            val audioEnabled = runCatching { settingsRepository.isReminderAudioEnabled() }
                .getOrDefault(true)
            Timber.d(
                "ReminderAudioService triggered: type=%s prayer=%s audioEnabled=%s",
                type,
                prayer,
                audioEnabled
            )
            if (!audioEnabled) {
                delay(300L)
                stopAndSelf()
                return@launch
            }
            speakArabicOrChime(spokenText)
        }
    }

    private fun speakArabicOrChime(spokenText: String) {
        try {
            var engine: TextToSpeech? = null
            engine = TextToSpeech(this) { status ->
                val currentTts = engine
                if (!isActive.get()) {
                    runCatching { currentTts?.shutdown() }
                    return@TextToSpeech
                }
                if (status != TextToSpeech.SUCCESS || currentTts == null) {
                    Timber.w("TTS initialization failed (status=%d); using chime fallback", status)
                    playFallbackChime()
                    return@TextToSpeech
                }

                val localeCandidates = listOf(
                    Locale.forLanguageTag("ar-SA"),
                    Locale.forLanguageTag("ar")
                )
                var chosenLocale: Locale? = null
                for (candidate in localeCandidates) {
                    val res = currentTts.isLanguageAvailable(candidate)
                    if (res != TextToSpeech.LANG_MISSING_DATA && res != TextToSpeech.LANG_NOT_SUPPORTED) {
                        chosenLocale = candidate
                        break
                    }
                }

                if (chosenLocale == null) {
                    Timber.w("Arabic TTS not supported on device; using chime fallback")
                    runCatching { currentTts.shutdown() }
                    tts = null
                    playFallbackChime()
                    return@TextToSpeech
                }

                currentTts.language = chosenLocale
                currentTts.setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
                currentTts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {
                        Timber.d("Reminder TTS started: %s", utteranceId)
                    }

                    override fun onDone(utteranceId: String?) {
                        Timber.d("Reminder TTS finished: %s", utteranceId)
                        serviceScope.launch { stopAndSelf() }
                    }

                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        Timber.w("Reminder TTS error (legacy callback)")
                        serviceScope.launch { playFallbackChime() }
                    }

                    override fun onError(utteranceId: String?, errorCode: Int) {
                        Timber.w("Reminder TTS error code=%d", errorCode)
                        serviceScope.launch { playFallbackChime() }
                    }
                })

                val speakResult = currentTts.speak(
                    spokenText,
                    TextToSpeech.QUEUE_FLUSH,
                    null,
                    UTTERANCE_ID
                )
                if (speakResult == TextToSpeech.ERROR) {
                    Timber.w("TextToSpeech.speak returned ERROR; using chime fallback")
                    playFallbackChime()
                }
            }
            tts = engine
        } catch (err: Exception) {
            Timber.e(err, "TTS setup threw exception; using chime fallback")
            playFallbackChime()
        }
    }

    private fun playFallbackChime() {
        serviceScope.launch {
            try {
                val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
                val ringtone = RingtoneManager.getRingtone(this@ReminderAudioService, uri)
                if (ringtone != null) {
                    ringtone.audioAttributes = AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                    fallbackRingtone = ringtone
                    ringtone.play()
                    delay(CHIME_DURATION_MS)
                } else {
                    val generator = ToneGenerator(AudioManager.STREAM_ALARM, 80)
                    fallbackToneGenerator = generator
                    generator.startTone(ToneGenerator.TONE_PROP_BEEP2, 1200)
                    delay(CHIME_DURATION_MS)
                }
            } catch (err: Exception) {
                Timber.w(err, "Fallback chime failed")
            } finally {
                stopAndSelf()
            }
        }
    }

    private fun postAlertNotification(title: String, body: String) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }
        val alert = buildNotification(title, body, ongoing = false)
        runCatching {
            NotificationManagerCompat.from(this).notify(NOTIFICATION_ID_ALERT, alert)
        }.onFailure { err ->
            Timber.w(err, "Failed posting reminder alert notification")
        }
    }

    private fun buildNotification(title: String, body: String, ongoing: Boolean): Notification {
        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingOpen = PendingIntent.getActivity(
            this,
            CONTENT_REQUEST_CODE,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, NotificationChannels.CHANNEL_AUDIO_REMINDERS)
            .setSmallIcon(R.drawable.ic_notification_sakinah)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setOngoing(ongoing)
            .setAutoCancel(!ongoing)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setContentIntent(pendingOpen)
            .build()
    }

    private fun acquireWakeLock() {
        val pm = getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return
        val lock = wakeLock ?: pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, WAKE_LOCK_TAG).apply {
            setReferenceCounted(false)
            wakeLock = this
        }
        runCatching {
            if (!lock.isHeld) lock.acquire(WAKE_LOCK_TIMEOUT_MS)
        }.onFailure { Timber.w(it, "Unable to acquire reminder wake lock") }
    }

    private fun releaseResources() {
        isActive.set(false)
        timeoutJob?.cancel()
        timeoutJob = null
        executionJob?.cancel()
        executionJob = null

        val currentTts = tts
        tts = null
        if (currentTts != null) {
            runCatching { currentTts.stop() }
            runCatching { currentTts.shutdown() }
        }

        val ringtone = fallbackRingtone
        fallbackRingtone = null
        if (ringtone != null) {
            runCatching { if (ringtone.isPlaying) ringtone.stop() }
        }

        val tone = fallbackToneGenerator
        fallbackToneGenerator = null
        if (tone != null) {
            runCatching { tone.release() }
        }

        val lock = wakeLock
        wakeLock = null
        if (lock != null) {
            runCatching { if (lock.isHeld) lock.release() }
        }
    }

    private fun stopAndSelf() {
        releaseResources()
        runCatching {
            ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        }
        stopSelf()
    }

    override fun onDestroy() {
        releaseResources()
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        const val ACTION_PLAY_REMINDER = "com.logicart.sakinah.action.PLAY_REMINDER"
        const val EXTRA_TYPE = "extra_type"
        const val EXTRA_PRAYER = "extra_prayer"
        const val TYPE_SALAWAT = "SALAWAT"
        const val TYPE_PREP = "PREP"

        const val NOTIFICATION_ID = 9201
        const val NOTIFICATION_ID_ALERT = 9202

        private const val CONTENT_REQUEST_CODE = 9203
        private const val UTTERANCE_ID = "sakinah_reminder_utterance"
        private const val WAKE_LOCK_TAG = "sakinah:audio_reminder"
        private const val WAKE_LOCK_TIMEOUT_MS = 30_000L
        private const val SAFETY_TIMEOUT_MS = 10_000L
        private const val CHIME_DURATION_MS = 2_000L

        fun startIntent(context: Context, type: String, prayer: String? = null): Intent {
            return Intent(context, ReminderAudioService::class.java).apply {
                action = ACTION_PLAY_REMINDER
                putExtra(EXTRA_TYPE, type)
                if (prayer != null) {
                    putExtra(EXTRA_PRAYER, prayer)
                }
            }
        }

        fun resolveNotificationTitle(
            context: Context,
            type: String,
            prayer: String?,
            isFriday: Boolean = LocalDate.now().dayOfWeek == DayOfWeek.FRIDAY
        ): String {
            return when {
                type == TYPE_SALAWAT -> context.getString(R.string.reminder_salawat_title)
                prayer == "DHUHR" && isFriday -> context.getString(R.string.reminder_prep_jumuah_title)
                else -> context.getString(R.string.reminder_prep_title)
            }
        }

        fun resolveReminderText(
            context: Context,
            type: String,
            prayer: String?,
            isFriday: Boolean = LocalDate.now().dayOfWeek == DayOfWeek.FRIDAY
        ): String {
            if (type == TYPE_SALAWAT) {
                return context.getString(R.string.reminder_salawat_tts)
            }
            return when (prayer) {
                "FAJR" -> context.getString(R.string.reminder_prep_fajr)
                "DHUHR" -> if (isFriday) {
                    context.getString(R.string.reminder_prep_jumuah)
                } else {
                    context.getString(R.string.reminder_prep_dhuhr)
                }
                "ASR" -> context.getString(R.string.reminder_prep_asr)
                "MAGHRIB" -> context.getString(R.string.reminder_prep_maghrib)
                "ISHA" -> context.getString(R.string.reminder_prep_isha)
                "QIYAM" -> context.getString(R.string.reminder_prep_qiyam)
                else -> context.getString(R.string.reminder_prep_generic)
            }
        }
    }
}
