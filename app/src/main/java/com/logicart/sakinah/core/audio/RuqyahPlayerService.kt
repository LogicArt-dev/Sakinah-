package com.logicart.sakinah.core.audio

import android.app.Notification
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.AudioDeviceCallback
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.PlaybackParams
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.support.v4.media.MediaMetadataCompat
import android.support.v4.media.session.MediaSessionCompat
import android.support.v4.media.session.PlaybackStateCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.ServiceCompat
import androidx.media.app.NotificationCompat.MediaStyle
import com.logicart.sakinah.R
import com.logicart.sakinah.core.data.prefs.SettingsRepository
import com.logicart.sakinah.core.notifications.NotificationChannels
import com.logicart.sakinah.core.notifications.PrayerColors
import com.logicart.sakinah.core.packs.PackIds
import com.logicart.sakinah.core.packs.PackStorage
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
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import timber.log.Timber
import java.io.File
import java.io.FileOutputStream
import javax.inject.Inject

data class RuqyahPlaybackState(
    val isPlaying: Boolean = false,
    val isPaused: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val speed: Float = 1.0f,
    val loopEnabled: Boolean = false,
    val sleepTimerRemainingSec: Int = 0,
    val assetAvailable: Boolean = true
)

@AndroidEntryPoint
class RuqyahPlayerService : Service() {

    @Inject
    lateinit var settingsRepository: SettingsRepository

    @Inject
    lateinit var audioCoordinator: SakinahAudioCoordinator

    @Inject
    lateinit var audioOutputRouter: AudioOutputRouter

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var mediaPlayer: MediaPlayer? = null
    private var mediaSession: MediaSessionCompat? = null
    private var audioDeviceCallback: AudioDeviceCallback? = null
    private var wakeLock: PowerManager.WakeLock? = null
    private var progressJob: Job? = null
    private var sleepTimerJob: Job? = null
    private var prepareJob: Job? = null
    private var ticksSinceSave = 0

    private val audioFocusListener = AudioManager.OnAudioFocusChangeListener { change ->
        when (change) {
            AudioManager.AUDIOFOCUS_LOSS, AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> pausePlayback()
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> {
                runCatching { mediaPlayer?.setVolume(0.35f, 0.35f) }
            }
            AudioManager.AUDIOFOCUS_GAIN -> {
                runCatching { mediaPlayer?.setVolume(1.0f, 1.0f) }
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        NotificationChannels.createAll(this)
        initMediaSession()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action ?: ACTION_PLAY) {
            ACTION_STOP -> {
                savePositionAsync()
                stopAndSelf(userStopped = true)
                return START_NOT_STICKY
            }
            ACTION_PAUSE -> {
                pausePlayback()
                return START_NOT_STICKY
            }
            ACTION_RESUME -> {
                resumeOrStart()
                return START_NOT_STICKY
            }
            ACTION_SEEK -> {
                val pos = intent?.getIntExtra(EXTRA_POSITION_MS, 0)?.coerceAtLeast(0) ?: 0
                seekTo(pos)
                return START_NOT_STICKY
            }
            ACTION_SET_SPEED -> {
                val speed = (intent?.getFloatExtra(EXTRA_SPEED, 1.0f) ?: 1.0f).coerceIn(0.75f, 1.5f)
                applyPlaybackSpeed(speed)
                return START_NOT_STICKY
            }
            ACTION_SET_LOOP -> {
                val loop = intent?.getBooleanExtra(EXTRA_ENABLED, false) ?: false
                _state.value = _state.value.copy(loopEnabled = loop)
                runCatching { mediaPlayer?.isLooping = loop }
                serviceScope.launch(Dispatchers.IO) {
                    runCatching { settingsRepository.setRuqyahLoopEnabled(loop) }
                }
                return START_NOT_STICKY
            }
            ACTION_SET_SLEEP_TIMER -> {
                val mins = (intent?.getIntExtra(EXTRA_SLEEP_MINUTES, 0) ?: 0).coerceAtLeast(0)
                configureSleepTimer(mins)
                return START_NOT_STICKY
            }
            ACTION_PLAY -> {
                if (!hasRuqyahAsset(this)) {
                    _state.value = _state.value.copy(assetAvailable = false, isPlaying = false)
                    postMissingPackNotification()
                    stopAndSelf()
                    return START_NOT_STICKY
                }
                val decision = audioCoordinator.requestStart(
                    kind = AudioKind.RUQYAH,
                    owner = SakinahAudioCoordinator.OWNER_RUQYAH
                )
                if (decision == StartDecision.SUPPRESS) {
                    Timber.i("Ruqyah ACTION_PLAY blocked because Adhan is active")
                    stopAndSelf()
                    return START_NOT_STICKY
                }
                if (!promoteToForeground(isPlaying = true)) {
                    stopAndSelf()
                    return START_NOT_STICKY
                }
                startPlayback()
                return START_NOT_STICKY
            }
            else -> return START_NOT_STICKY
        }
    }

    private fun initMediaSession() {
        mediaSession = MediaSessionCompat(this, "SakinahRuqyah").apply {
            setCallback(object : MediaSessionCompat.Callback() {
                override fun onPlay() { resumeOrStart() }
                override fun onPause() { pausePlayback() }
                override fun onStop() {
                    savePositionAsync()
                    stopAndSelf()
                }
                override fun onSeekTo(pos: Long) { seekTo(pos.toInt()) }
            })
            isActive = true
        }
    }

    private fun promoteToForeground(isPlaying: Boolean): Boolean {
        return try {
            val notification = buildNotification(isPlaying)
            val serviceType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
            } else 0
            ServiceCompat.startForeground(this, NOTIFICATION_ID, notification, serviceType)
            true
        } catch (err: Exception) {
            Timber.e(err, "Failed starting RuqyahPlayerService foreground")
            false
        }
    }

    private fun startPlayback() {
        acquireWakeLock()
        prepareJob?.cancel()
        prepareJob = serviceScope.launch(Dispatchers.IO) {
            try {
                val saved = runCatching { settingsRepository.getRuqyahSettings() }.getOrNull()
                val cachedFile = copyAssetToCache(this@RuqyahPlayerService) ?: run {
                    _state.value = _state.value.copy(assetAvailable = false)
                    withContext(Dispatchers.Main.immediate) { stopAndSelf() }
                    return@launch
                }

                audioOutputRouter.normalizeAudioMode()
                val attrs = audioOutputRouter.buildAttributes(
                    contentType = AudioAttributes.CONTENT_TYPE_SPEECH,
                    forceMedia = true
                )
                audioCoordinator.requestAudioFocus(
                    kind = AudioKind.RUQYAH,
                    owner = SakinahAudioCoordinator.OWNER_RUQYAH,
                    usageOverride = AudioAttributes.USAGE_MEDIA,
                    contentTypeOverride = AudioAttributes.CONTENT_TYPE_SPEECH,
                    listener = audioFocusListener
                )

                val initialLoop = saved?.loopEnabled ?: _state.value.loopEnabled
                val initialSpeed = (saved?.playbackSpeed ?: _state.value.speed).coerceIn(0.75f, 1.5f)
                val resumePosMs = (saved?.lastPositionMs ?: 0L).coerceAtLeast(0L)

                val player = MediaPlayer().apply {
                    setAudioAttributes(attrs)
                    isLooping = initialLoop
                    setOnCompletionListener {
                        serviceScope.launch {
                            runCatching { settingsRepository.setRuqyahLastPositionMs(0L) }
                            _state.value = _state.value.copy(positionMs = 0L)
                            stopAndSelf()
                        }
                    }
                    setOnErrorListener { _, what, extra ->
                        Timber.w("Ruqyah MediaPlayer error what=%d extra=%d", what, extra)
                        serviceScope.launch { stopAndSelf() }
                        true
                    }
                    setDataSource(cachedFile.absolutePath)
                    audioOutputRouter.applyRouting(this)
                    prepare()
                }

                val durMs = player.duration.toLong().coerceAtLeast(0L)
                val safeResume = if (durMs > 10_000L && resumePosMs in 1_000L until (durMs - 3_000L)) {
                    resumePosMs.toInt()
                } else 0
                if (safeResume > 0) {
                    runCatching { player.seekTo(safeResume) }
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && initialSpeed != 1.0f) {
                    runCatching {
                        player.playbackParams = PlaybackParams().setSpeed(initialSpeed)
                    }
                }

                withContext(Dispatchers.Main.immediate) {
                    releasePlayerOnly()
                    mediaPlayer = player
                    registerAudioDeviceCallback()
                    player.start()
                    player.setVolume(1.0f, 1.0f)
                    _state.value = _state.value.copy(
                        isPlaying = true,
                        isPaused = false,
                        positionMs = safeResume.toLong(),
                        durationMs = durMs,
                        speed = initialSpeed,
                        loopEnabled = initialLoop,
                        assetAvailable = true
                    )
                    updateSessionAndNotification(isPlaying = true)
                    startProgressTicker()
                }
            } catch (err: Exception) {
                Timber.w(err, "Failed starting Ruqyah playback")
                withContext(Dispatchers.Main.immediate) { stopAndSelf() }
            }
        }
    }

    private fun pausePlayback() {
        val player = mediaPlayer ?: return
        if (runCatching { player.isPlaying }.getOrDefault(false)) {
            runCatching { player.pause() }
            val pos = runCatching { player.currentPosition.toLong() }.getOrDefault(_state.value.positionMs)
            _state.value = _state.value.copy(isPlaying = false, isPaused = true, positionMs = pos)
            savePositionAsync(pos)
            updateSessionAndNotification(isPlaying = false)
            audioCoordinator.onRuqyahPaused(owner = SakinahAudioCoordinator.OWNER_RUQYAH)
        }
    }

    private fun resumeOrStart() {
        val player = mediaPlayer
        val decision = audioCoordinator.requestStart(
            kind = AudioKind.RUQYAH,
            owner = SakinahAudioCoordinator.OWNER_RUQYAH
        )
        if (decision == StartDecision.SUPPRESS) {
            Timber.i("Ruqyah ACTION_RESUME blocked because Adhan is active")
            if (player != null && _state.value.isPaused) {
                promoteToForeground(isPlaying = false)
                return
            }
            stopAndSelf()
            return
        }
        if (player != null && _state.value.isPaused) {
            promoteToForeground(isPlaying = true)
            audioOutputRouter.normalizeAudioMode()
            audioOutputRouter.applyRouting(player)
            registerAudioDeviceCallback()
            audioCoordinator.requestAudioFocus(
                kind = AudioKind.RUQYAH,
                owner = SakinahAudioCoordinator.OWNER_RUQYAH,
                usageOverride = AudioAttributes.USAGE_MEDIA,
                contentTypeOverride = AudioAttributes.CONTENT_TYPE_SPEECH,
                listener = audioFocusListener
            )
            runCatching { player.start() }
            runCatching { player.setVolume(1.0f, 1.0f) }
            _state.value = _state.value.copy(isPlaying = true, isPaused = false)
            updateSessionAndNotification(isPlaying = true)
            startProgressTicker()
            return
        }
        if (!hasRuqyahAsset(this)) {
            _state.value = _state.value.copy(assetAvailable = false)
            postMissingPackNotification()
            stopAndSelf()
            return
        }
        if (!promoteToForeground(isPlaying = true)) {
            stopAndSelf()
            return
        }
        startPlayback()
    }

    private fun seekTo(posMs: Int) {
        val player = mediaPlayer ?: return
        runCatching { player.seekTo(posMs.coerceAtLeast(0)) }
        _state.value = _state.value.copy(positionMs = posMs.toLong())
        savePositionAsync(posMs.toLong())
        updateMediaSessionState()
    }

    private fun applyPlaybackSpeed(speed: Float) {
        val safeSpeed = speed.coerceIn(0.75f, 1.5f)
        _state.value = _state.value.copy(speed = safeSpeed)
        val player = mediaPlayer
        if (player != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            val wasPlaying = runCatching { player.isPlaying }.getOrDefault(false)
            runCatching {
                player.playbackParams = PlaybackParams().setSpeed(safeSpeed)
                if (!wasPlaying && _state.value.isPaused) {
                    player.pause()
                }
            }
        }
        serviceScope.launch(Dispatchers.IO) {
            runCatching { settingsRepository.setRuqyahPlaybackSpeed(safeSpeed) }
        }
        updateMediaSessionState()
    }

    private fun configureSleepTimer(minutes: Int) {
        sleepTimerJob?.cancel()
        if (minutes <= 0) {
            _state.value = _state.value.copy(sleepTimerRemainingSec = 0)
            return
        }
        var remaining = minutes * 60
        _state.value = _state.value.copy(sleepTimerRemainingSec = remaining)
        sleepTimerJob = serviceScope.launch {
            while (isActive && remaining > 0) {
                delay(1_000L)
                remaining--
                _state.value = _state.value.copy(sleepTimerRemainingSec = remaining)
            }
            if (isActive) {
                savePositionAsync()
                stopAndSelf()
            }
        }
    }

    private fun startProgressTicker() {
        progressJob?.cancel()
        progressJob = serviceScope.launch {
            while (isActive) {
                val player = mediaPlayer
                if (player != null && runCatching { player.isPlaying }.getOrDefault(false)) {
                    val pos = runCatching { player.currentPosition.toLong() }.getOrDefault(0L)
                    val dur = runCatching { player.duration.toLong() }.getOrDefault(0L)
                    _state.value = _state.value.copy(
                        positionMs = pos.coerceAtLeast(0L),
                        durationMs = dur.coerceAtLeast(0L)
                    )
                    ticksSinceSave++
                    if (ticksSinceSave >= 10) {
                        ticksSinceSave = 0
                        savePositionAsync(pos)
                    }
                    updateMediaSessionState()
                }
                delay(500L)
            }
        }
    }

    private fun savePositionAsync(posMs: Long = _state.value.positionMs) {
        serviceScope.launch(Dispatchers.IO) {
            runCatching { settingsRepository.setRuqyahLastPositionMs(posMs) }
        }
    }

    private fun updateSessionAndNotification(isPlaying: Boolean) {
        mediaSession?.setMetadata(
            MediaMetadataCompat.Builder()
                .putString(MediaMetadataCompat.METADATA_KEY_TITLE, getString(R.string.ruqyah_title))
                .putString(MediaMetadataCompat.METADATA_KEY_ARTIST, getString(R.string.ruqyah_reciter_name))
                .putLong(MediaMetadataCompat.METADATA_KEY_DURATION, _state.value.durationMs)
                .build()
        )
        updateMediaSessionState()
        runCatching {
            NotificationManagerCompat.from(this).notify(NOTIFICATION_ID, buildNotification(isPlaying))
        }
    }

    private fun updateMediaSessionState() {
        val cur = _state.value
        val stateCode = when {
            cur.isPlaying -> PlaybackStateCompat.STATE_PLAYING
            cur.isPaused -> PlaybackStateCompat.STATE_PAUSED
            else -> PlaybackStateCompat.STATE_STOPPED
        }
        val actions = PlaybackStateCompat.ACTION_PLAY or
            PlaybackStateCompat.ACTION_PAUSE or
            PlaybackStateCompat.ACTION_PLAY_PAUSE or
            PlaybackStateCompat.ACTION_SEEK_TO or
            PlaybackStateCompat.ACTION_STOP
        mediaSession?.setPlaybackState(
            PlaybackStateCompat.Builder()
                .setActions(actions)
                .setState(stateCode, cur.positionMs, if (cur.isPlaying) cur.speed else 0f)
                .build()
        )
    }

    private fun buildNotification(isPlaying: Boolean): Notification {
        val openPending = PendingIntent.getActivity(
            this,
            9402,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val playPausePending = PendingIntent.getService(
            this,
            9403,
            Intent(this, RuqyahPlayerService::class.java).apply {
                action = if (isPlaying) ACTION_PAUSE else ACTION_RESUME
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val stopPending = PendingIntent.getService(
            this,
            9404,
            Intent(this, RuqyahPlayerService::class.java).apply { action = ACTION_STOP },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val accentColor = PrayerColors.argbForQiyam()
        val largeIcon = PrayerColors.renderBrandedLargeIcon(this, "ruqyah_maher", accentColor)

        return NotificationCompat.Builder(this, NotificationChannels.CHANNEL_MEDIA_PLAYBACK)
            .setSmallIcon(R.drawable.ic_notification_sakinah)
            .setLargeIcon(largeIcon)
            .setColor(accentColor)
            .setContentTitle(getString(R.string.ruqyah_title))
            .setContentText(getString(R.string.ruqyah_reciter_name))
            .setOngoing(isPlaying)
            .setSilent(true)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setContentIntent(openPending)
            .addAction(
                if (isPlaying) android.R.drawable.ic_media_pause else android.R.drawable.ic_media_play,
                getString(if (isPlaying) R.string.ruqyah_pause else R.string.ruqyah_play),
                playPausePending
            )
            .addAction(android.R.drawable.ic_menu_close_clear_cancel, getString(R.string.ruqyah_stop), stopPending)
            .setStyle(
                MediaStyle()
                    .setMediaSession(mediaSession?.sessionToken)
                    .setShowActionsInCompactView(0, 1)
            )
            .build()
    }

    private fun copyAssetToCache(context: Context): File? {
        PackStorage.packFile(context, PackIds.RUQYAH_MAHER, RUQYAH_ASSET_PATH)?.let { packFile ->
            if (packFile.length() > 0L) return packFile
        }
        val cacheDir = File(context.cacheDir, CACHE_SUBDIR)
        if (!cacheDir.exists()) cacheDir.mkdirs()
        val outFile = File(cacheDir, RUQYAH_CACHE_FILE)
        if (outFile.exists() && outFile.length() > 0L) return outFile
        return try {
            context.assets.open(RUQYAH_ASSET_PATH).use { input ->
                FileOutputStream(outFile).use { output ->
                    val buf = ByteArray(16 * 1024)
                    var read: Int
                    while (input.read(buf).also { read = it } != -1) {
                        output.write(buf, 0, read)
                    }
                    output.flush()
                }
            }
            outFile.takeIf { it.length() > 0L }
        } catch (err: Exception) {
            Timber.w(err, "Unable to copy Ruqyah asset to cache")
            runCatching { if (outFile.exists()) outFile.delete() }
            null
        }
    }

    private fun postMissingPackNotification() {
        val openPending = PendingIntent.getActivity(
            this,
            9405,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(com.logicart.sakinah.core.notifications.SukunDailyNotifier.EXTRA_NAVIGATE_ROUTE, "ruqyah")
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(this, NotificationChannels.CHANNEL_MEDIA_PLAYBACK)
            .setSmallIcon(R.drawable.ic_notification_sakinah)
            .setContentTitle(getString(R.string.pack_ruqyah_notif_download_title))
            .setContentText(getString(R.string.pack_ruqyah_notif_download_body))
            .setAutoCancel(true)
            .setContentIntent(openPending)
            .build()
        runCatching {
            NotificationManagerCompat.from(this).notify(9405, notification)
        }
    }

    private fun acquireWakeLock() {
        val pm = getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return
        val lock = wakeLock ?: pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "sakinah:ruqyah").apply {
            setReferenceCounted(false)
            wakeLock = this
        }
        runCatching { if (!lock.isHeld) lock.acquire(2 * 60 * 60 * 1000L) }
    }

    private fun registerAudioDeviceCallback() {
        unregisterAudioDeviceCallback()
        audioDeviceCallback = audioOutputRouter.registerListener {
            val current = mediaPlayer ?: return@registerListener
            audioOutputRouter.applyRouting(current)
        }
    }

    private fun unregisterAudioDeviceCallback() {
        audioOutputRouter.unregisterListener(audioDeviceCallback)
        audioDeviceCallback = null
    }

    private fun releasePlayerOnly() {
        unregisterAudioDeviceCallback()
        val player = mediaPlayer
        mediaPlayer = null
        if (player != null) {
            runCatching { if (player.isPlaying) player.stop() }
            runCatching { player.reset() }
            runCatching { player.release() }
        }
    }

    private fun stopAndSelf(userStopped: Boolean = false) {
        progressJob?.cancel()
        sleepTimerJob?.cancel()
        prepareJob?.cancel()
        releasePlayerOnly()
        audioCoordinator.onFinished(
            kind = AudioKind.RUQYAH,
            owner = SakinahAudioCoordinator.OWNER_RUQYAH,
            userStopped = userStopped
        )
        wakeLock?.let { runCatching { if (it.isHeld) it.release() } }
        wakeLock = null
        _state.value = _state.value.copy(
            isPlaying = false,
            isPaused = false,
            sleepTimerRemainingSec = 0
        )
        updateMediaSessionState()
        runCatching { ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE) }
        stopSelf()
    }

    override fun onDestroy() {
        progressJob?.cancel()
        sleepTimerJob?.cancel()
        prepareJob?.cancel()
        releasePlayerOnly()
        audioCoordinator.onFinished(
            kind = AudioKind.RUQYAH,
            owner = SakinahAudioCoordinator.OWNER_RUQYAH
        )
        wakeLock?.let { runCatching { if (it.isHeld) it.release() } }
        wakeLock = null
        mediaSession?.release()
        mediaSession = null
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        const val RUQYAH_ASSET_PATH = "audio/ruqyah/ruqyah_maher.mp3"
        private const val RUQYAH_CACHE_FILE = "ruqyah_maher.mp3"
        private const val CACHE_SUBDIR = "ruqyah_cache"
        const val NOTIFICATION_ID = 9401

        const val ACTION_PLAY = "com.logicart.sakinah.ruqyah.PLAY"
        const val ACTION_PAUSE = "com.logicart.sakinah.ruqyah.PAUSE"
        const val ACTION_RESUME = "com.logicart.sakinah.ruqyah.RESUME"
        const val ACTION_STOP = "com.logicart.sakinah.ruqyah.STOP"
        const val ACTION_SEEK = "com.logicart.sakinah.ruqyah.SEEK"
        const val ACTION_SET_SPEED = "com.logicart.sakinah.ruqyah.SPEED"
        const val ACTION_SET_LOOP = "com.logicart.sakinah.ruqyah.LOOP"
        const val ACTION_SET_SLEEP_TIMER = "com.logicart.sakinah.ruqyah.SLEEP"

        const val EXTRA_POSITION_MS = "extra_position_ms"
        const val EXTRA_SPEED = "extra_speed"
        const val EXTRA_ENABLED = "extra_enabled"
        const val EXTRA_SLEEP_MINUTES = "extra_sleep_minutes"

        private val _state = MutableStateFlow(RuqyahPlaybackState())
        val state: StateFlow<RuqyahPlaybackState> = _state.asStateFlow()

        fun hasRuqyahAsset(context: Context): Boolean {
            if (PackStorage.packFile(context, PackIds.RUQYAH_MAHER, RUQYAH_ASSET_PATH) != null) {
                return true
            }
            return runCatching { context.assets.open(RUQYAH_ASSET_PATH).use { true } }.getOrDefault(false)
        }

        fun checkAsset(context: Context) {
            _state.value = _state.value.copy(assetAvailable = hasRuqyahAsset(context))
        }

        fun commandIntent(context: Context, actionName: String): Intent =
            Intent(context, RuqyahPlayerService::class.java).apply { action = actionName }
    }
}
