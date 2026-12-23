package com.logicart.sakinah.core.audio

import android.app.Notification
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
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
import java.io.IOException
import java.util.concurrent.atomic.AtomicBoolean
import javax.inject.Inject

@AndroidEntryPoint
class AdhanPlayerService : Service() {

    @Inject
    lateinit var settingsRepository: SettingsRepository

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var mediaPlayer: MediaPlayer? = null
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
                val volume = settingsRepository.getAdhanVolume().coerceIn(0f, 1f)
                val useMedia = settingsRepository.getAdhanUseMediaUsage()
                val usage = if (useMedia) AudioAttributes.USAGE_MEDIA else AudioAttributes.USAGE_ALARM
                // DND may block this on some devices — Phase 2D addresses this via Focus Mode (INTERRUPTION_FILTER_ALARMS)
                val audioAttributes = AudioAttributes.Builder()
                    .setUsage(usage)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build()

                val afd = try {
                    assets.openFd(ASSET_PATH)
                } catch (e: Exception) {
                    Timber.e(e, "Failed to open tobar_adhan.mp3 asset at %s", ASSET_PATH)
                    stopAndSelf()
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
                        Timber.e("MediaPlayer error: what=$what, extra=$extra")
                        stopAndSelf()
                        true
                    }
                }

                afd.use { descriptor ->
                    player.setDataSource(descriptor.fileDescriptor, descriptor.startOffset, descriptor.length)
                }

                player.prepare()

                if (!isPreparingOrPlaying.get()) {
                    runCatching { player.release() }
                    return@launch
                }

                mediaPlayer = player
                player.start()
                Timber.d(
                    "Adhan playback started. isPlaying=%s, duration=%d, preview=%s, volume=%.2f, useMedia=%s",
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
                Timber.e(err, "Failed to open/read Adhan asset at %s", ASSET_PATH)
                runCatching { player?.release() }
                stopAndSelf()
            } catch (err: Exception) {
                Timber.e(err, "Failed to start Adhan playback")
                runCatching { player?.release() }
                stopAndSelf()
            }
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

        releaseWakeLock()
    }

    private fun stopAndSelf() {
        stopPlayback()
        runCatching {
            ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        }
        stopSelf()
    }

    private fun buildNotification(): Notification {
        val openAppIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPendingIntent = PendingIntent.getActivity(
            this,
            CONTENT_REQUEST_CODE,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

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
            .setContentIntent(contentPendingIntent)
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

        private const val ASSET_PATH = "audio/tobar_adhan.mp3"
        private const val WAKE_LOCK_TAG = "sakinah:adhan_playback"
        private const val WAKE_LOCK_TIMEOUT_MS = 5 * 60 * 1000L
        private const val PREVIEW_DURATION_MS = 5_000L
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
