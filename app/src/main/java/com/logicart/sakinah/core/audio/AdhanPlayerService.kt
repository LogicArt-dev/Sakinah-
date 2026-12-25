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
import android.media.MediaPlayer
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.logicart.sakinah.R
import com.logicart.sakinah.core.data.prefs.PerPrayerSettings
import com.logicart.sakinah.core.data.prefs.SettingsRepository
import com.logicart.sakinah.core.notifications.NotificationChannels
import com.logicart.sakinah.core.notifications.PrayerColors
import com.logicart.sakinah.core.prayer.PrayerName
import com.logicart.sakinah.main.MainActivity
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import timber.log.Timber
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.util.concurrent.atomic.AtomicBoolean
import javax.inject.Inject

data class AdhanPlaybackState(
    val isPlaying: Boolean = false,
    val muezzinId: String? = null,
    val isPreview: Boolean = false
)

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
                val previewDurationMs = intent.getLongExtra(EXTRA_PREVIEW_DURATION_MS, PREVIEW_DURATION_MS)
                    .coerceIn(1_000L, 60_000L)
                val replaceExisting = intent.getBooleanExtra(EXTRA_REPLACE_EXISTING, false)
                val muezzinId = intent.getStringExtra(EXTRA_MUEZZIN_ID) ?: PerPrayerSettings.DEFAULT_MUEZZIN_ID
                val prayerNameStr = intent.getStringExtra(EXTRA_PRAYER_NAME)
                val muezzin = MuezzinRegistry.byId(muezzinId)
                val prayer = prayerNameStr?.let { runCatching { PrayerName.valueOf(it) }.getOrNull() }
                if (replaceExisting && (mediaPlayer?.isPlaying == true || isPreparingOrPlaying.get())) {
                    stopPlayback()
                }
                if (!promoteToForeground(muezzin, prayer)) {
                    postErrorNotification()
                    stopAndSelf()
                    return START_NOT_STICKY
                }
                startAdhanPlayback(
                    previewMode = previewMode,
                    previewDurationMs = previewDurationMs,
                    requestedMuezzin = muezzin
                )
                return START_NOT_STICKY
            }

            else -> {
                stopSelf(startId)
                return START_NOT_STICKY
            }
        }
    }

    private fun promoteToForeground(muezzin: Muezzin, prayer: PrayerName?): Boolean {
        return try {
            val notification = buildNotification(muezzin, prayer)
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

    private fun startAdhanPlayback(
        previewMode: Boolean,
        previewDurationMs: Long,
        requestedMuezzin: Muezzin
    ) {
        if (mediaPlayer?.isPlaying == true || !isPreparingOrPlaying.compareAndSet(false, true)) {
            Timber.d("Adhan already playing or preparing; ignoring duplicate trigger")
            return
        }

        _playbackState.value = AdhanPlaybackState(
            isPlaying = true,
            muezzinId = requestedMuezzin.id,
            isPreview = previewMode
        )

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

                val cachedFile = resolvePlayableAdhanFileWithFallback(this@AdhanPlayerService, requestedMuezzin)
                if (cachedFile == null) {
                    Timber.w("Adhan audio file missing for requested=%s and fallback=%s", requestedMuezzin.assetPath, MuezzinRegistry.TOBAR.assetPath)
                    withContext(Dispatchers.Main.immediate) {
                        postErrorNotification()
                        stopAndSelf()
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
                        Timber.e("MediaPlayer error during Adhan playback (what=%d, extra=%d)", what, extra)
                        postErrorNotification()
                        stopAndSelf()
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
                        delay(previewDurationMs)
                        Timber.d("Adhan preview duration (%dms) reached; stopping", previewDurationMs)
                        stopAndSelf()
                    }
                }
            } catch (err: IOException) {
                Timber.e(err, "Failed to read/prepare Adhan audio")
                runCatching { player?.release() }
                withContext(Dispatchers.Main.immediate) {
                    postErrorNotification()
                    stopAndSelf()
                }
            } catch (err: Exception) {
                Timber.e(err, "Failed to start Adhan playback")
                runCatching { player?.release() }
                withContext(Dispatchers.Main.immediate) {
                    postErrorNotification()
                    stopAndSelf()
                }
            }
        }
    }

    private fun resolvePlayableAdhanFileWithFallback(context: Context, requested: Muezzin): File? {
        resolvePlayableAdhanFile(context, requested)?.let { return it }
        if (requested.id != MuezzinRegistry.TOBAR.id) {
            Timber.w("Muezzin asset %s missing; falling back to %s", requested.assetPath, MuezzinRegistry.TOBAR.assetPath)
            return resolvePlayableAdhanFile(context, MuezzinRegistry.TOBAR)
        }
        return null
    }

    private fun resolvePlayableAdhanFile(context: Context, muezzin: Muezzin): File? {
        val outFile = File(context.cacheDir, muezzin.cacheFileName)
        if (outFile.exists() && outFile.length() > MIN_VALID_CACHE_BYTES) {
            Timber.d("Reusing cached Adhan file: %s (%d bytes)", outFile.absolutePath, outFile.length())
            return outFile
        }
        val dir = muezzin.assetPath.substringBeforeLast('/', ASSET_DIR)
        val fileName = muezzin.assetPath.substringAfterLast('/')
        val bundledFiles = runCatching { context.assets.list(dir) }.getOrNull().orEmpty()
        if (!bundledFiles.contains(fileName)) {
            return null
        }
        return try {
            context.assets.open(muezzin.assetPath).use { input ->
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
            Timber.w(err, "Unable to copy Adhan asset %s to cache", muezzin.assetPath)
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
        val errorColor = PrayerColors.argbForError()
        val largeIcon = PrayerColors.renderBrandedLargeIcon(
            context = this,
            cacheKey = "adhan_error",
            accentArgb = errorColor
        )
        val body = getString(R.string.adhan_error_body)
        val notification = NotificationCompat.Builder(this, NotificationChannels.CHANNEL_PRAYER)
            .setSmallIcon(R.drawable.ic_notification_sakinah)
            .setLargeIcon(largeIcon)
            .setColor(errorColor)
            .setColorized(true)
            .setContentTitle(getString(R.string.adhan_error_title))
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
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
        _playbackState.value = AdhanPlaybackState()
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

    private fun buildNotification(muezzin: Muezzin, prayer: PrayerName?): Notification {
        val stopPendingIntent = PendingIntent.getService(
            this,
            STOP_REQUEST_CODE,
            stopIntent(this),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val accentColor = prayer?.let { PrayerColors.argbFor(it) } ?: PrayerColors.argbForSalawat()
        val largeIcon = prayer?.let { PrayerColors.renderPrayerLargeIcon(this, it) }
            ?: PrayerColors.renderBrandedLargeIcon(this, "adhan_default", accentColor)

        return NotificationCompat.Builder(this, NotificationChannels.CHANNEL_ADHAN_PLAYBACK)
            .setSmallIcon(R.drawable.ic_notification_sakinah)
            .setLargeIcon(largeIcon)
            .setColor(accentColor)
            .setColorized(true)
            .setContentTitle(getString(R.string.adhan_playing_title))
            .setContentText(getString(muezzin.nameRes))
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
        const val EXTRA_PREVIEW_DURATION_MS = "extra_preview_duration_ms"
        const val EXTRA_REPLACE_EXISTING = "extra_replace_existing"
        const val EXTRA_MUEZZIN_ID = "extra_muezzin_id"
        const val EXTRA_PRAYER_NAME = "extra_prayer_name"
        const val NOTIFICATION_ID = 9001
        const val NOTIFICATION_ID_ERROR = 9004

        private val _playbackState = MutableStateFlow(AdhanPlaybackState())
        val playbackState: StateFlow<AdhanPlaybackState> = _playbackState.asStateFlow()

        private const val ASSET_DIR = "audio"
        private const val MIN_VALID_CACHE_BYTES = 10_000L
        private const val DEFAULT_VOLUME = 0.9f
        private const val WAKE_LOCK_TAG = "sakinah:adhan_playback"
        private const val WAKE_LOCK_TIMEOUT_MS = 10 * 60 * 1000L
        const val PREVIEW_DURATION_MS = 12_000L
        private const val CONTENT_REQUEST_CODE = 9002
        private const val STOP_REQUEST_CODE = 9003

        fun startIntent(
            context: Context,
            muezzinId: String = PerPrayerSettings.DEFAULT_MUEZZIN_ID,
            previewMode: Boolean = false,
            prayerName: String? = null,
            previewDurationMs: Long = PREVIEW_DURATION_MS,
            replaceExisting: Boolean = false
        ): Intent {
            return Intent(context, AdhanPlayerService::class.java).apply {
                action = ACTION_PLAY_ADHAN
                putExtra(EXTRA_MUEZZIN_ID, muezzinId)
                putExtra(EXTRA_PREVIEW_MODE, previewMode)
                putExtra(EXTRA_PREVIEW_DURATION_MS, previewDurationMs)
                putExtra(EXTRA_REPLACE_EXISTING, replaceExisting)
                if (prayerName != null) {
                    putExtra(EXTRA_PRAYER_NAME, prayerName)
                }
            }
        }

        fun stopIntent(context: Context): Intent {
            return Intent(context, AdhanPlayerService::class.java).apply {
                action = ACTION_STOP_ADHAN
            }
        }
    }
}
