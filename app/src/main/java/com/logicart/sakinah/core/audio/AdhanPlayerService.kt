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
import android.media.MediaPlayer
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
import kotlinx.coroutines.withContext
import timber.log.Timber
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean
import javax.inject.Inject

@AndroidEntryPoint
class AdhanPlayerService : Service() {

    @Inject
    lateinit var settingsRepository: SettingsRepository

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var mediaPlayer: MediaPlayer? = null
    private var fallbackTts: TextToSpeech? = null
    private var fallbackRingtone: Ringtone? = null
    private var fallbackToneGenerator: ToneGenerator? = null
    private var wakeLock: PowerManager.WakeLock? = null
    private var playbackJob: Job? = null
    private var previewStopJob: Job? = null
    private val isPreparingOrPlaying = AtomicBoolean(false)

    override fun onCreate() {
        super.onCreate()
        NotificationChannels.createAll(this)
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP_ADHAN -> {
                Timber.d("AdhanPlayerService received ACTION_STOP_ADHAN")
                stopAndSelf()
                return START_NOT_STICKY
            }

            ACTION_PLAY_ADHAN -> {
                val previewMode = intent.getBooleanExtra(EXTRA_PREVIEW_MODE, false)
                if (!promoteToForeground()) {
                    postErrorNotification()
                    stopAndSelf()
                    return START_NOT_STICKY
                }
                startAdhanPlayback(previewMode)
                return START_NOT_STICKY
            }

            else -> {
                stopSelf(startId)
                return START_NOT_STICKY
            }
        }
    }

    private fun promoteToForeground(): Boolean {
        return try {
            val notification = buildNotification()
            val serviceType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
            } else {
                0
            }
            ServiceCompat.startForeground(this, NOTIFICATION_ID, notification, serviceType)
            true
        } catch (err: Exception) {
            Timber.e(err, "Failed to enter foreground for Adhan playback")
            false
        }
    }

    private fun startAdhanPlayback(previewMode: Boolean) {
        if (mediaPlayer?.isPlaying == true || !isPreparingOrPlaying.compareAndSet(false, true)) {
            Timber.d("Adhan already playing or preparing; ignoring duplicate trigger")
            return
        }

        acquireWakeLock()
        playbackJob?.cancel()
        previewStopJob?.cancel()

        playbackJob = serviceScope.launch(Dispatchers.IO) {
            var player: MediaPlayer? = null
            try {
                val volume = runCatching { settingsRepository.getAdhanVolume() }
                    .getOrDefault(DEFAULT_VOLUME)
                    .coerceIn(0f, 1f)
                val useMedia = runCatching { settingsRepository.getAdhanUseMediaUsage() }
                    .getOrDefault(false)
                val usage = if (useMedia) AudioAttributes.USAGE_MEDIA else AudioAttributes.USAGE_ALARM
                val audioAttributes = AudioAttributes.Builder()
                    .setUsage(usage)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build()

                val cachedFile = resolvePlayableAdhanFile(this@AdhanPlayerService)
                if (cachedFile == null) {
                    Timber.i("Bundled %s not present; switching to offline Adhan TTS/chime fallback", ASSET_PATH)
                    withContext(Dispatchers.Main.immediate) {
                        startFallbackAdhanAudio(previewMode, usage)
                    }
                    return@launch
                }

                player = MediaPlayer().apply {
                    setAudioAttributes(audioAttributes)
                    isLooping = false
                    setVolume(volume, volume)
                    setOnCompletionListener {
                        Timber.d("Adhan playback completed naturally")
                        stopAndSelf()
                    }
                    setOnErrorListener { _, what, extra ->
                        Timber.w("MediaPlayer error (what=%d, extra=%d); switching to fallback", what, extra)
                        serviceScope.launch {
                            startFallbackAdhanAudio(previewMode, usage)
                        }
                        true
                    }
                }

                player.setDataSource(cachedFile.absolutePath)
                player.prepare()

                if (!isPreparingOrPlaying.get()) {
                    runCatching { player.release() }
                    return@launch
                }

                mediaPlayer = player
                player.start()
                Timber.d(
                    "Adhan playback started from cache=%s (%d bytes). isPlaying=%s, duration=%d, preview=%s, volume=%.2f, useMedia=%s",
                    cachedFile.absolutePath,
                    cachedFile.length(),
                    player.isPlaying,
                    player.duration,
                    previewMode,
                    volume,
                    useMedia
                )

                if (previewMode) {
                    previewStopJob = serviceScope.launch {
                        delay(PREVIEW_DURATION_MS)
                        Timber.d("Adhan preview duration reached; stopping")
                        stopAndSelf()
                    }
                }
            } catch (err: IOException) {
                Timber.w(err, "Failed to read/prepare Adhan audio; switching to fallback")
                runCatching { player?.release() }
                withContext(Dispatchers.Main.immediate) {
                    startFallbackAdhanAudio(previewMode, AudioAttributes.USAGE_ALARM)
                }
            } catch (err: Exception) {
                Timber.w(err, "Failed to start Adhan playback; switching to fallback")
                runCatching { player?.release() }
                withContext(Dispatchers.Main.immediate) {
                    startFallbackAdhanAudio(previewMode, AudioAttributes.USAGE_ALARM)
                }
            }
        }
    }

    private fun startFallbackAdhanAudio(previewMode: Boolean, usage: Int) {
        if (!isPreparingOrPlaying.get()) return
        val maxDurationMs = if (previewMode) PREVIEW_DURATION_MS else FALLBACK_MAX_DURATION_MS
        previewStopJob?.cancel()
        previewStopJob = serviceScope.launch {
            delay(maxDurationMs)
            Timber.d("Fallback Adhan duration reached; stopping")
            stopAndSelf()
        }

        val spokenAdhan = getString(R.string.adhan_fallback_tts)
        try {
            var engine: TextToSpeech? = null
            engine = TextToSpeech(this) { status ->
                val currentTts = engine
                if (!isPreparingOrPlaying.get()) {
                    runCatching { currentTts?.shutdown() }
                    return@TextToSpeech
                }
                if (status != TextToSpeech.SUCCESS || currentTts == null) {
                    Timber.i("TTS unavailable for fallback Adhan (status=%d); playing alarm chime", status)
                    playFallbackChime(usage)
                    return@TextToSpeech
                }

                val localeCandidates = listOf(
                    Locale.forLanguageTag("ar-SA"),
                    Locale.forLanguageTag("ar")
                )
                val chosenLocale = localeCandidates.firstOrNull { locale ->
                    val avail = currentTts.isLanguageAvailable(locale)
                    avail != TextToSpeech.LANG_MISSING_DATA && avail != TextToSpeech.LANG_NOT_SUPPORTED
                }

                if (chosenLocale == null) {
                    Timber.i("Arabic TTS unavailable; playing alarm chime fallback")
                    runCatching { currentTts.shutdown() }
                    fallbackTts = null
                    playFallbackChime(usage)
                    return@TextToSpeech
                }

                currentTts.language = chosenLocale
                currentTts.setSpeechRate(0.85f)
                currentTts.setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(usage)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
                currentTts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {
                        Timber.d("Fallback Adhan TTS started")
                    }

                    override fun onDone(utteranceId: String?) {
                        Timber.d("Fallback Adhan TTS completed")
                        serviceScope.launch { stopAndSelf() }
                    }

                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        serviceScope.launch { playFallbackChime(usage) }
                    }

                    override fun onError(utteranceId: String?, errorCode: Int) {
                        serviceScope.launch { playFallbackChime(usage) }
                    }
                })

                val res = currentTts.speak(spokenAdhan, TextToSpeech.QUEUE_FLUSH, null, FALLBACK_UTTERANCE_ID)
                if (res == TextToSpeech.ERROR) {
                    playFallbackChime(usage)
                }
            }
            fallbackTts = engine
        } catch (err: Exception) {
            Timber.w(err, "Fallback Adhan TTS failed; using chime")
            playFallbackChime(usage)
        }
    }

    private fun playFallbackChime(usage: Int) {
        if (!isPreparingOrPlaying.get()) return
        serviceScope.launch {
            try {
                val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                    ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
                val ringtone = uri?.let { RingtoneManager.getRingtone(this@AdhanPlayerService, it) }
                if (ringtone != null) {
                    ringtone.audioAttributes = AudioAttributes.Builder()
                        .setUsage(usage)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                    fallbackRingtone = ringtone
                    ringtone.play()
                    delay(CHIME_DURATION_MS)
                } else {
                    val generator = ToneGenerator(AudioManager.STREAM_ALARM, 85)
                    fallbackToneGenerator = generator
                    generator.startTone(ToneGenerator.TONE_PROP_BEEP2, 1500)
                    delay(CHIME_DURATION_MS)
                }
            } catch (err: Exception) {
                Timber.w(err, "Fallback chime playback failed")
            } finally {
                stopAndSelf()
            }
        }
    }

    private fun resolvePlayableAdhanFile(context: Context): File? {
        val outFile = File(context.cacheDir, CACHE_FILE_NAME)
        if (outFile.exists() && outFile.length() > MIN_VALID_CACHE_BYTES) {
            Timber.d("Reusing cached Adhan file: %s (%d bytes)", outFile.absolutePath, outFile.length())
            return outFile
        }
        val bundledFiles = runCatching { context.assets.list(ASSET_DIR) }.getOrNull().orEmpty()
        if (!bundledFiles.contains(CACHE_FILE_NAME)) {
            return null
        }
        return try {
            context.assets.open(ASSET_PATH).use { input ->
                FileOutputStream(outFile).use { output ->
                    val buffer = ByteArray(8 * 1024)
                    var read: Int
                    while (input.read(buffer).also { read = it } != -1) {
                        output.write(buffer, 0, read)
                    }
                    output.flush()
                }
            }
            if (outFile.length() > MIN_VALID_CACHE_BYTES) {
                Timber.d("Copied Adhan asset to cache: %s (%d bytes)", outFile.absolutePath, outFile.length())
                outFile
            } else {
                runCatching { outFile.delete() }
                null
            }
        } catch (err: Exception) {
            Timber.w(err, "Unable to copy Adhan asset %s to cache", ASSET_PATH)
            runCatching { if (outFile.exists()) outFile.delete() }
            null
        }
    }

    private fun postErrorNotification() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }
        val notification = NotificationCompat.Builder(this, NotificationChannels.CHANNEL_PRAYER)
            .setSmallIcon(R.drawable.ic_notification_sakinah)
            .setContentTitle(getString(R.string.adhan_error_title))
            .setContentText(getString(R.string.adhan_error_body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(createOpenAppPendingIntent())
            .build()
        runCatching {
            NotificationManagerCompat.from(this).notify(NOTIFICATION_ID_ERROR, notification)
        }.onFailure { err ->
            Timber.w(err, "Failed posting Adhan error notification")
        }
    }

    private fun acquireWakeLock() {
        val powerManager = getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return
        val lock = wakeLock ?: powerManager.newWakeLock(
            PowerManager.PARTIAL_WAKE_LOCK,
            WAKE_LOCK_TAG
        ).apply {
            setReferenceCounted(false)
            wakeLock = this
        }
        try {
            if (!lock.isHeld) {
                lock.acquire(WAKE_LOCK_TIMEOUT_MS)
            }
        } catch (err: Exception) {
            Timber.w(err, "Unable to acquire Adhan wake lock")
        }
    }

    private fun releaseWakeLock() {
        val lock = wakeLock ?: return
        try {
            if (lock.isHeld) {
                lock.release()
            }
        } catch (err: Exception) {
            Timber.w(err, "Error releasing Adhan wake lock")
        } finally {
            wakeLock = null
        }
    }

    private fun stopPlayback() {
        isPreparingOrPlaying.set(false)
        previewStopJob?.cancel()
        previewStopJob = null
        playbackJob?.cancel()
        playbackJob = null

        val player = mediaPlayer
        mediaPlayer = null
        if (player != null) {
            runCatching {
                if (player.isPlaying) {
                    player.stop()
                }
            }
            runCatching { player.reset() }
            runCatching { player.release() }
        }

        val tts = fallbackTts
        fallbackTts = null
        if (tts != null) {
            runCatching { tts.stop() }
            runCatching { tts.shutdown() }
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

        releaseWakeLock()
    }

    private fun stopAndSelf() {
        stopPlayback()
        runCatching {
            ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        }
        stopSelf()
    }

    private fun createOpenAppPendingIntent(): PendingIntent {
        val openAppIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        return PendingIntent.getActivity(
            this,
            CONTENT_REQUEST_CODE,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun buildNotification(): Notification {
        val stopPendingIntent = PendingIntent.getService(
            this,
            STOP_REQUEST_CODE,
            stopIntent(this),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, NotificationChannels.CHANNEL_ADHAN_PLAYBACK)
            .setSmallIcon(R.drawable.ic_notification_sakinah)
            .setContentTitle(getString(R.string.adhan_playing_title))
            .setContentText(getString(R.string.adhan_playing_body))
            .setOngoing(true)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_TRANSPORT)
            .setContentIntent(createOpenAppPendingIntent())
            .addAction(0, getString(R.string.adhan_stop_action), stopPendingIntent)
            .build()
    }

    override fun onDestroy() {
        stopPlayback()
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        const val ACTION_PLAY_ADHAN = "com.logicart.sakinah.action.PLAY_ADHAN"
        const val ACTION_STOP_ADHAN = "com.logicart.sakinah.action.STOP_ADHAN"
        const val EXTRA_PREVIEW_MODE = "extra_preview_mode"
        const val NOTIFICATION_ID = 9001
        const val NOTIFICATION_ID_ERROR = 9004

        private const val ASSET_DIR = "audio"
        private const val CACHE_FILE_NAME = "tobar_adhan.mp3"
        private const val ASSET_PATH = "$ASSET_DIR/$CACHE_FILE_NAME"
        private const val MIN_VALID_CACHE_BYTES = 10_000L
        private const val DEFAULT_VOLUME = 0.9f
        private const val WAKE_LOCK_TAG = "sakinah:adhan_playback"
        private const val WAKE_LOCK_TIMEOUT_MS = 10 * 60 * 1000L
        private const val PREVIEW_DURATION_MS = 8_000L
        private const val FALLBACK_MAX_DURATION_MS = 20_000L
        private const val CHIME_DURATION_MS = 3_000L
        private const val FALLBACK_UTTERANCE_ID = "sakinah_adhan_fallback"
        private const val CONTENT_REQUEST_CODE = 9002
        private const val STOP_REQUEST_CODE = 9003

        fun startIntent(context: Context, previewMode: Boolean = false): Intent {
            return Intent(context, AdhanPlayerService::class.java).apply {
                action = ACTION_PLAY_ADHAN
                putExtra(EXTRA_PREVIEW_MODE, previewMode)
            }
        }

        fun stopIntent(context: Context): Intent {
            return Intent(context, AdhanPlayerService::class.java).apply {
                action = ACTION_STOP_ADHAN
            }
        }
    }
}
