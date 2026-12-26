package com.logicart.sakinah.core.audio

import android.app.Notification
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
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
import kotlin.random.Random

data class RadioPlaybackState(
    val tracks: List<RadioTrack> = emptyList(),
    val currentIndex: Int = 0,
    val isPlaying: Boolean = false,
    val isPaused: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val loopEnabled: Boolean = true,
    val shuffleEnabled: Boolean = false,
    val volume: Float = 0.85f,
    val sleepTimerRemainingSec: Int = 0
)

@AndroidEntryPoint
class RadioPlayerService : Service() {

    @Inject
    lateinit var settingsRepository: SettingsRepository

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var mediaPlayer: MediaPlayer? = null
    private var mediaSession: MediaSessionCompat? = null
    private var audioFocusRequest: AudioFocusRequest? = null
    private var wakeLock: PowerManager.WakeLock? = null
    private var progressJob: Job? = null
    private var sleepTimerJob: Job? = null
    private var prepareJob: Job? = null

    private val audioFocusListener = AudioManager.OnAudioFocusChangeListener { change ->
        when (change) {
            AudioManager.AUDIOFOCUS_LOSS -> pausePlayback()
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> pausePlayback()
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> {
                val vol = (_state.value.volume * 0.35f).coerceIn(0f, 1f)
                runCatching { mediaPlayer?.setVolume(vol, vol) }
            }
            AudioManager.AUDIOFOCUS_GAIN -> {
                val vol = _state.value.volume.coerceIn(0f, 1f)
                runCatching { mediaPlayer?.setVolume(vol, vol) }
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
        val action = intent?.action ?: ACTION_PLAY
        when (action) {
            ACTION_STOP -> {
                stopAndSelf()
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
            ACTION_NEXT -> {
                playNext(fromUser = true)
                return START_NOT_STICKY
            }
            ACTION_PREV -> {
                playPrevious()
                return START_NOT_STICKY
            }
            ACTION_SEEK -> {
                val pos = (intent?.getIntExtra(EXTRA_POSITION_MS, 0) ?: 0).coerceAtLeast(0)
                seekTo(pos)
                return START_NOT_STICKY
            }
            ACTION_SET_VOLUME -> {
                val vol = (intent?.getFloatExtra(EXTRA_VOLUME, _state.value.volume) ?: _state.value.volume).coerceIn(0f, 1f)
                _state.value = _state.value.copy(volume = vol)
                runCatching { mediaPlayer?.setVolume(vol, vol) }
                return START_NOT_STICKY
            }
            ACTION_SET_LOOP -> {
                val loop = intent?.getBooleanExtra(EXTRA_ENABLED, _state.value.loopEnabled) ?: _state.value.loopEnabled
                _state.value = _state.value.copy(loopEnabled = loop)
                return START_NOT_STICKY
            }
            ACTION_SET_SHUFFLE -> {
                val shuffle = intent?.getBooleanExtra(EXTRA_ENABLED, _state.value.shuffleEnabled) ?: _state.value.shuffleEnabled
                _state.value = _state.value.copy(shuffleEnabled = shuffle)
                return START_NOT_STICKY
            }
            ACTION_SET_SLEEP_TIMER -> {
                val mins = (intent?.getIntExtra(EXTRA_SLEEP_MINUTES, 0) ?: 0).coerceAtLeast(0)
                configureSleepTimer(mins)
                return START_NOT_STICKY
            }
            ACTION_PLAY -> {
                val tracks = RadioAssetScanner.scanTracks(this)
                if (tracks.isEmpty()) {
                    Timber.i("RadioPlayerService: no radio MP3 tracks found")
                    _state.value = _state.value.copy(tracks = emptyList(), isPlaying = false, isPaused = false)
                    stopAndSelf()
                    return START_NOT_STICKY
                }
                val requestedIdx = (intent?.getIntExtra(EXTRA_TRACK_INDEX, _state.value.currentIndex) ?: _state.value.currentIndex)
                    .coerceIn(0, tracks.lastIndex)
                val sleepMins = (intent?.getIntExtra(EXTRA_SLEEP_MINUTES, 0) ?: 0).coerceAtLeast(0)

                val currentTrack = tracks[requestedIdx]
                if (!promoteToForeground(currentTrack.displayTitle, isPlaying = true)) {
                    stopAndSelf()
                    return START_NOT_STICKY
                }
                serviceScope.launch {
                    val saved = runCatching { settingsRepository.getRadioSettings() }.getOrNull()
                    if (saved != null) {
                        _state.value = _state.value.copy(
                            tracks = tracks,
                            loopEnabled = saved.loopEnabled,
                            shuffleEnabled = saved.shuffleEnabled,
                            volume = saved.volume
                        )
                    } else {
                        _state.value = _state.value.copy(tracks = tracks)
                    }
                    if (sleepMins > 0) {
                        configureSleepTimer(sleepMins)
                    }
                    startTrack(tracks, requestedIdx)
                }
                return START_NOT_STICKY
            }
            else -> return START_NOT_STICKY
        }
    }

    private fun initMediaSession() {
        mediaSession = MediaSessionCompat(this, "SakinahQuranRadio").apply {
            setCallback(object : MediaSessionCompat.Callback() {
                override fun onPlay() { resumeOrStart() }
                override fun onPause() { pausePlayback() }
                override fun onSkipToNext() { playNext(fromUser = true) }
                override fun onSkipToPrevious() { playPrevious() }
                override fun onStop() { stopAndSelf() }
                override fun onSeekTo(pos: Long) { seekTo(pos.toInt()) }
            })
            isActive = true
        }
    }

    private fun promoteToForeground(trackTitle: String, isPlaying: Boolean): Boolean {
        return try {
            val notification = buildNotification(trackTitle, isPlaying)
            val serviceType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
            } else 0
            ServiceCompat.startForeground(this, NOTIFICATION_ID, notification, serviceType)
            true
        } catch (err: Exception) {
            Timber.e(err, "Failed starting RadioPlayerService foreground")
            false
        }
    }

    private fun startTrack(tracks: List<RadioTrack>, index: Int) {
        if (index !in tracks.indices) return
        val track = tracks[index]
        _state.value = _state.value.copy(
            tracks = tracks,
            currentIndex = index,
            isPlaying = false,
            isPaused = false,
            positionMs = 0L
        )
        acquireWakeLock()

        prepareJob?.cancel()
        prepareJob = serviceScope.launch(Dispatchers.IO) {
            try {
                val cachedFile = copyTrackToCache(this@RadioPlayerService, track) ?: run {
                    withContext(Dispatchers.Main.immediate) { stopAndSelf() }
                    return@launch
                }
                val attrs = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build()
                requestAudioFocus(attrs)

                val volume = _state.value.volume.coerceIn(0f, 1f)
                val player = MediaPlayer().apply {
                    setAudioAttributes(attrs)
                    isLooping = false
                    setVolume(volume, volume)
                    setOnCompletionListener {
                        serviceScope.launch { onTrackCompleted() }
                    }
                    setOnErrorListener { _, what, extra ->
                        Timber.w("Radio MediaPlayer error what=%d extra=%d", what, extra)
                        serviceScope.launch { playNext(fromUser = false) }
                        true
                    }
                    setDataSource(cachedFile.absolutePath)
                    prepare()
                }

                withContext(Dispatchers.Main.immediate) {
                    releasePlayerOnly()
                    mediaPlayer = player
                    player.start()
                    _state.value = _state.value.copy(
                        isPlaying = true,
                        isPaused = false,
                        positionMs = 0L,
                        durationMs = player.duration.toLong().coerceAtLeast(0L)
                    )
                    updateSessionAndNotification(track.displayTitle, isPlaying = true)
                    startProgressTicker()
                }
            } catch (err: Exception) {
                Timber.w(err, "Failed preparing radio track %s", track.assetPath)
                withContext(Dispatchers.Main.immediate) { stopAndSelf() }
            }
        }
    }

    private fun onTrackCompleted() {
        val current = _state.value
        val tracks = current.tracks
        if (tracks.isEmpty()) {
            stopAndSelf()
            return
        }
        if (tracks.size == 1) {
            if (current.loopEnabled) {
                startTrack(tracks, 0)
            } else {
                stopAndSelf()
            }
            return
        }
        val nextIndex = pickNextIndex(current.currentIndex, tracks.size, current.shuffleEnabled)
        if (nextIndex == null || (!current.loopEnabled && !current.shuffleEnabled && current.currentIndex == tracks.lastIndex)) {
            stopAndSelf()
        } else {
            startTrack(tracks, nextIndex)
        }
    }

    private fun pickNextIndex(currentIndex: Int, size: Int, shuffle: Boolean): Int? {
        if (size <= 0) return null
        if (size == 1) return 0
        return if (shuffle) {
            val candidates = (0 until size).filter { it != currentIndex }
            candidates[Random.nextInt(candidates.size)]
        } else {
            (currentIndex + 1) % size
        }
    }

    private fun playNext(fromUser: Boolean) {
        val current = _state.value
        val tracks = current.tracks.ifEmpty { RadioAssetScanner.scanTracks(this) }
        if (tracks.isEmpty()) {
            stopAndSelf()
            return
        }
        val nextIdx = pickNextIndex(current.currentIndex, tracks.size, current.shuffleEnabled) ?: 0
        if (!fromUser && !current.loopEnabled && !current.shuffleEnabled && current.currentIndex == tracks.lastIndex) {
            stopAndSelf()
            return
        }
        startTrack(tracks, nextIdx)
    }

    private fun playPrevious() {
        val current = _state.value
        val tracks = current.tracks.ifEmpty { RadioAssetScanner.scanTracks(this) }
        if (tracks.isEmpty()) {
            stopAndSelf()
            return
        }
        val prevIdx = if (current.currentIndex <= 0) tracks.lastIndex else current.currentIndex - 1
        startTrack(tracks, prevIdx)
    }

    private fun pausePlayback() {
        val player = mediaPlayer ?: return
        if (runCatching { player.isPlaying }.getOrDefault(false)) {
            runCatching { player.pause() }
            val title = currentTrackTitle()
            _state.value = _state.value.copy(
                isPlaying = false,
                isPaused = true,
                positionMs = runCatching { player.currentPosition.toLong() }.getOrDefault(_state.value.positionMs)
            )
            updateSessionAndNotification(title, isPlaying = false)
        }
    }

    private fun resumeOrStart() {
        val player = mediaPlayer
        if (player != null && _state.value.isPaused) {
            runCatching { player.start() }
            val title = currentTrackTitle()
            _state.value = _state.value.copy(isPlaying = true, isPaused = false)
            updateSessionAndNotification(title, isPlaying = true)
            startProgressTicker()
            return
        }
        val tracks = _state.value.tracks.ifEmpty { RadioAssetScanner.scanTracks(this) }
        if (tracks.isEmpty()) {
            stopAndSelf()
            return
        }
        val idx = _state.value.currentIndex.coerceIn(0, tracks.lastIndex)
        if (!promoteToForeground(tracks[idx].displayTitle, isPlaying = true)) {
            stopAndSelf()
            return
        }
        startTrack(tracks, idx)
    }

    private fun seekTo(posMs: Int) {
        val player = mediaPlayer ?: return
        runCatching { player.seekTo(posMs.coerceAtLeast(0)) }
        _state.value = _state.value.copy(positionMs = posMs.toLong())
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
                Timber.i("Quran Radio sleep timer finished; stopping")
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
                    updateMediaSessionState()
                }
                delay(500L)
            }
        }
    }

    private fun updateSessionAndNotification(trackTitle: String, isPlaying: Boolean) {
        mediaSession?.setMetadata(
            MediaMetadataCompat.Builder()
                .putString(MediaMetadataCompat.METADATA_KEY_TITLE, trackTitle)
                .putString(MediaMetadataCompat.METADATA_KEY_ARTIST, getString(R.string.radio_title))
                .putLong(MediaMetadataCompat.METADATA_KEY_DURATION, _state.value.durationMs)
                .build()
        )
        updateMediaSessionState()
        runCatching {
            NotificationManagerCompat.from(this).notify(
                NOTIFICATION_ID,
                buildNotification(trackTitle, isPlaying)
            )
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
            PlaybackStateCompat.ACTION_SKIP_TO_NEXT or
            PlaybackStateCompat.ACTION_SKIP_TO_PREVIOUS or
            PlaybackStateCompat.ACTION_SEEK_TO or
            PlaybackStateCompat.ACTION_STOP
        mediaSession?.setPlaybackState(
            PlaybackStateCompat.Builder()
                .setActions(actions)
                .setState(stateCode, cur.positionMs, if (cur.isPlaying) 1f else 0f)
                .build()
        )
    }

    private fun buildNotification(trackTitle: String, isPlaying: Boolean): Notification {
        val openPending = PendingIntent.getActivity(
            this,
            9302,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val prevPending = PendingIntent.getService(
            this,
            9303,
            Intent(this, RadioPlayerService::class.java).apply { action = ACTION_PREV },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val playPausePending = PendingIntent.getService(
            this,
            9304,
            Intent(this, RadioPlayerService::class.java).apply {
                action = if (isPlaying) ACTION_PAUSE else ACTION_RESUME
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val nextPending = PendingIntent.getService(
            this,
            9305,
            Intent(this, RadioPlayerService::class.java).apply { action = ACTION_NEXT },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val stopPending = PendingIntent.getService(
            this,
            9306,
            Intent(this, RadioPlayerService::class.java).apply { action = ACTION_STOP },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val accentColor = PrayerColors.argbForSalawat()
        val largeIcon = PrayerColors.renderBrandedLargeIcon(this, "quran_radio", accentColor)

        return NotificationCompat.Builder(this, NotificationChannels.CHANNEL_MEDIA_PLAYBACK)
            .setSmallIcon(R.drawable.ic_notification_sakinah)
            .setLargeIcon(largeIcon)
            .setColor(accentColor)
            .setContentTitle(getString(R.string.radio_title))
            .setContentText(trackTitle)
            .setOngoing(isPlaying)
            .setSilent(true)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setContentIntent(openPending)
            .addAction(android.R.drawable.ic_media_previous, getString(R.string.radio_prev), prevPending)
            .addAction(
                if (isPlaying) android.R.drawable.ic_media_pause else android.R.drawable.ic_media_play,
                getString(if (isPlaying) R.string.radio_pause else R.string.radio_play),
                playPausePending
            )
            .addAction(android.R.drawable.ic_media_next, getString(R.string.radio_next), nextPending)
            .addAction(android.R.drawable.ic_menu_close_clear_cancel, getString(R.string.radio_stop), stopPending)
            .setStyle(
                MediaStyle()
                    .setMediaSession(mediaSession?.sessionToken)
                    .setShowActionsInCompactView(0, 1, 2)
            )
            .build()
    }

    private fun currentTrackTitle(): String {
        val cur = _state.value
        return cur.tracks.getOrNull(cur.currentIndex)?.displayTitle ?: getString(R.string.radio_title)
    }

    private fun copyTrackToCache(context: Context, track: RadioTrack): File? {
        val cacheDir = File(context.cacheDir, CACHE_SUBDIR)
        if (!cacheDir.exists()) cacheDir.mkdirs()
        val outFile = File(cacheDir, track.fileName)
        if (outFile.exists() && outFile.length() > 0L) return outFile
        return try {
            context.assets.open(track.assetPath).use { input ->
                FileOutputStream(outFile).use { output ->
                    val buf = ByteArray(8 * 1024)
                    var read: Int
                    while (input.read(buf).also { read = it } != -1) {
                        output.write(buf, 0, read)
                    }
                    output.flush()
                }
            }
            outFile.takeIf { it.length() > 0L }
        } catch (err: Exception) {
            Timber.w(err, "Unable to copy radio asset %s", track.assetPath)
            runCatching { if (outFile.exists()) outFile.delete() }
            null
        }
    }

    private fun requestAudioFocus(attrs: AudioAttributes) {
        val am = getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
                .setAudioAttributes(attrs)
                .setOnAudioFocusChangeListener(audioFocusListener)
                .build()
            audioFocusRequest = req
            runCatching { am.requestAudioFocus(req) }
        } else {
            @Suppress("DEPRECATION")
            runCatching {
                am.requestAudioFocus(audioFocusListener, AudioManager.STREAM_MUSIC, AudioManager.AUDIOFOCUS_GAIN)
            }
        }
    }

    private fun abandonAudioFocus() {
        val am = getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val req = audioFocusRequest
            audioFocusRequest = null
            if (req != null) runCatching { am.abandonAudioFocusRequest(req) }
        } else {
            @Suppress("DEPRECATION")
            runCatching { am.abandonAudioFocus(audioFocusListener) }
        }
    }

    private fun acquireWakeLock() {
        val pm = getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return
        val lock = wakeLock ?: pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "sakinah:quran_radio").apply {
            setReferenceCounted(false)
            wakeLock = this
        }
        runCatching { if (!lock.isHeld) lock.acquire(2 * 60 * 60 * 1000L) }
    }

    private fun releasePlayerOnly() {
        val player = mediaPlayer
        mediaPlayer = null
        if (player != null) {
            runCatching { if (player.isPlaying) player.stop() }
            runCatching { player.reset() }
            runCatching { player.release() }
        }
    }

    private fun stopAndSelf() {
        progressJob?.cancel()
        sleepTimerJob?.cancel()
        prepareJob?.cancel()
        releasePlayerOnly()
        abandonAudioFocus()
        wakeLock?.let { runCatching { if (it.isHeld) it.release() } }
        wakeLock = null
        _state.value = _state.value.copy(
            isPlaying = false,
            isPaused = false,
            positionMs = 0L,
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
        abandonAudioFocus()
        wakeLock?.let { runCatching { if (it.isHeld) it.release() } }
        wakeLock = null
        mediaSession?.release()
        mediaSession = null
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        const val ACTION_PLAY = "com.logicart.sakinah.radio.PLAY"
        const val ACTION_PAUSE = "com.logicart.sakinah.radio.PAUSE"
        const val ACTION_RESUME = "com.logicart.sakinah.radio.RESUME"
        const val ACTION_NEXT = "com.logicart.sakinah.radio.NEXT"
        const val ACTION_PREV = "com.logicart.sakinah.radio.PREV"
        const val ACTION_STOP = "com.logicart.sakinah.radio.STOP"
        const val ACTION_SEEK = "com.logicart.sakinah.radio.SEEK"
        const val ACTION_SET_VOLUME = "com.logicart.sakinah.radio.VOLUME"
        const val ACTION_SET_LOOP = "com.logicart.sakinah.radio.LOOP"
        const val ACTION_SET_SHUFFLE = "com.logicart.sakinah.radio.SHUFFLE"
        const val ACTION_SET_SLEEP_TIMER = "com.logicart.sakinah.radio.SLEEP"

        const val EXTRA_TRACK_INDEX = "extra_track_index"
        const val EXTRA_POSITION_MS = "extra_position_ms"
        const val EXTRA_VOLUME = "extra_volume"
        const val EXTRA_ENABLED = "extra_enabled"
        const val EXTRA_SLEEP_MINUTES = "extra_sleep_minutes"

        const val NOTIFICATION_ID = 9301
        private const val CACHE_SUBDIR = "radio_cache"

        private val _state = MutableStateFlow(RadioPlaybackState())
        val state: StateFlow<RadioPlaybackState> = _state.asStateFlow()

        fun refreshTracks(context: Context) {
            val scanned = RadioAssetScanner.scanTracks(context)
            _state.value = _state.value.copy(
                tracks = scanned,
                currentIndex = _state.value.currentIndex.coerceIn(0, (scanned.size - 1).coerceAtLeast(0))
            )
        }

        fun playIntent(context: Context, trackIndex: Int = 0, sleepMinutes: Int = 0): Intent =
            Intent(context, RadioPlayerService::class.java).apply {
                action = ACTION_PLAY
                putExtra(EXTRA_TRACK_INDEX, trackIndex)
                putExtra(EXTRA_SLEEP_MINUTES, sleepMinutes)
            }

        fun commandIntent(context: Context, actionName: String): Intent =
            Intent(context, RadioPlayerService::class.java).apply { action = actionName }
    }
}
