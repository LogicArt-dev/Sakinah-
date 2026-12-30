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
import android.media.AudioDeviceCallback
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
import java.io.IOException
import java.util.concurrent.atomic.AtomicBoolean
import javax.inject.Inject

data class AdhanPlaybackState(
    val isPlaying: Boolean = false,
    val muezzinId: String? = null,
    val isPreview: Boolean = false,
    val isCustomSource: Boolean = false,
    val isPlayingDua: Boolean = false
)

enum class AdhanCompletionAction {
    PLAY_DUA,
    STOP
}

data class AdhanPlaybackMetadata(
    val title: String,
    val artist: String
)

@AndroidEntryPoint
class AdhanPlayerService : Service() {

    @Inject
    lateinit var settingsRepository: SettingsRepository

    @Inject
    lateinit var postActionHandler: AdhanPostActionHandler

    @Inject
    lateinit var audioCoordinator: SakinahAudioCoordinator

    @Inject
    lateinit var audioOutputRouter: AudioOutputRouter

    @Inject
    lateinit var volumeKeySync: VolumeKeySync

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var mediaPlayer: MediaPlayer? = null
    private var mediaSession: MediaSessionCompat? = null
    private var audioDeviceCallback: AudioDeviceCallback? = null
    private var wakeLock: PowerManager.WakeLock? = null
    private var playbackJob: Job? = null
    private var previewStopJob: Job? = null
    private var duaTimeoutJob: Job? = null
    private var overlayManager: AdhanOverlayManager? = null
    private val isPreparingOrPlaying = AtomicBoolean(false)
    private val duaTriggeredForSession = AtomicBoolean(false)
    private val rerouting = AtomicBoolean(false)
    @Volatile
    private var isPlayingDua: Boolean = false
    @Volatile
    private var currentPrayer: PrayerName? = null
    @Volatile
    private var duaEnabledForCurrentAdhan: Boolean = false
    @Volatile
    private var preCachedDuaFile: File? = null
    @Volatile
    private var activeSourceFile: File? = null
    @Volatile
    private var activeContentType: Int = AudioAttributes.CONTENT_TYPE_MUSIC
    @Volatile
    private var activeForceMedia: Boolean = false
    @Volatile
    private var activePreviewMode: Boolean = false
    @Volatile
    private var activeHasHeadset: Boolean = false

    private val audioFocusListener = AudioManager.OnAudioFocusChangeListener { focusChange ->
        if (focusChange == AudioManager.AUDIOFOCUS_LOSS ||
            focusChange == AudioManager.AUDIOFOCUS_LOSS_TRANSIENT
        ) {
            Timber.i("Adhan AudioFocus lost (%d); stopping Adhan cleanly", focusChange)
            serviceScope.launch { stopAndSelf() }
        }
    }

    override fun onCreate() {
        super.onCreate()
        NotificationChannels.createAll(this)
        overlayManager = AdhanOverlayManager(applicationContext)
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP_ADHAN -> {
                Timber.d("AdhanPlayerService received ACTION_STOP_ADHAN")
                val cancelNotifId = intent.getIntExtra(EXTRA_CANCEL_NOTIFICATION_ID, -1)
                if (cancelNotifId > 0) {
                    runCatching { NotificationManagerCompat.from(this).cancel(cancelNotifId) }
                }
                sendBroadcast(Intent(ACTION_VIDEO_STOP_REQUESTED).setPackage(packageName))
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
                val source = intent.getStringExtra(EXTRA_SOURCE) ?: PerPrayerSettings.SOURCE_BUNDLED
                val customFilePath = intent.getStringExtra(EXTRA_CUSTOM_FILE_PATH)
                val customDisplayName = intent.getStringExtra(EXTRA_CUSTOM_DISPLAY_NAME)

                val muezzin = MuezzinRegistry.byId(muezzinId)
                val prayer = prayerNameStr?.let { runCatching { PrayerName.valueOf(it) }.getOrNull() }

                if (AdhanAudioPolicy.isCallActive(this)) {
                    Timber.i("Skipped Adhan due to active call")
                    if (!previewMode) {
                        postSkippedCallNotification()
                    }
                    stopAndSelf()
                    return START_NOT_STICKY
                }

                if (replaceExisting && (mediaPlayer?.isPlaying == true || isPreparingOrPlaying.get())) {
                    stopPlayback(isReplacing = true)
                }

                val isCustom = source == PerPrayerSettings.SOURCE_CUSTOM
                val subtitle = if (isCustom && !customDisplayName.isNullOrBlank()) {
                    customDisplayName
                } else {
                    getString(muezzin.nameRes)
                }

                if (!promoteToForeground(subtitle, prayer)) {
                    postErrorNotification()
                    stopAndSelf()
                    return START_NOT_STICKY
                }

                startAdhanPlayback(
                    previewMode = previewMode,
                    previewDurationMs = previewDurationMs,
                    requestedMuezzin = muezzin,
                    source = source,
                    customFilePath = customFilePath,
                    subtitle = subtitle,
                    prayer = prayer
                )
                return START_NOT_STICKY
            }

            ACTION_PLAY_DUA_AFTER_ADHAN -> {
                val prayerNameStr = intent.getStringExtra(EXTRA_PRAYER_NAME)
                val prayer = prayerNameStr?.let { runCatching { PrayerName.valueOf(it) }.getOrNull() }
                val alreadyHandled = intent.getBooleanExtra(EXTRA_DUA_ALREADY_HANDLED, false)
                if (alreadyHandled || duaTriggeredForSession.get()) {
                    Timber.d("Dua after Adhan already handled for session; ignoring duplicate intent")
                    return START_NOT_STICKY
                }
                if (AdhanAudioPolicy.isCallActive(this)) {
                    Timber.i("Skipped Dua after Adhan due to active call")
                    stopAndSelf()
                    return START_NOT_STICKY
                }
                if (!ShortAudioPlayer.hasAsset(this, DUA_AFTER_ADHAN_ASSET_PATH)) {
                    Timber.w("Dua after Adhan asset missing (%s); finishing cleanly", DUA_AFTER_ADHAN_ASSET_PATH)
                    stopAndSelf()
                    if (prayer != null) {
                        postActionHandler.onAdhanCompleted(prayer)
                    }
                    return START_NOT_STICKY
                }
                if (mediaPlayer?.isPlaying == true || isPreparingOrPlaying.get()) {
                    stopPlayback(isReplacing = true)
                }
                val duaMeta = resolveDuaMetadata(this)
                if (!promoteToForeground(title = duaMeta.title, subtitle = duaMeta.artist, prayer = prayer)) {
                    stopAndSelf()
                    return START_NOT_STICKY
                }
                startStandaloneDuaPlayback(prayer = prayer, duaMeta = duaMeta)
                return START_NOT_STICKY
            }

            else -> {
                stopSelf(startId)
                return START_NOT_STICKY
            }
        }
    }

    private fun ensureMediaSession(): MediaSessionCompat {
        mediaSession?.let { return it }
        return MediaSessionCompat(this, MEDIA_SESSION_TAG).apply {
            setCallback(object : MediaSessionCompat.Callback() {
                override fun onStop() {
                    sendBroadcast(Intent(ACTION_VIDEO_STOP_REQUESTED).setPackage(packageName))
                    stopAndSelf()
                }
            })
            isActive = true
            this@AdhanPlayerService.mediaSession = this
        }
    }

    private fun updateMediaSessionMetadata(
        title: String,
        artist: String,
        durationMs: Long,
        isPlaying: Boolean
    ) {
        val session = ensureMediaSession()
        val safeDuration = durationMs.coerceAtLeast(0L)
        session.setMetadata(
            MediaMetadataCompat.Builder()
                .putString(MediaMetadataCompat.METADATA_KEY_TITLE, title)
                .putString(MediaMetadataCompat.METADATA_KEY_ARTIST, artist)
                .putLong(MediaMetadataCompat.METADATA_KEY_DURATION, safeDuration)
                .build()
        )
        val stateCode = if (isPlaying) PlaybackStateCompat.STATE_PLAYING else PlaybackStateCompat.STATE_STOPPED
        session.setPlaybackState(
            PlaybackStateCompat.Builder()
                .setActions(PlaybackStateCompat.ACTION_STOP)
                .setState(stateCode, 0L, if (isPlaying) 1.0f else 0f)
                .build()
        )
    }

    private fun releaseMediaSession() {
        val session = mediaSession ?: return
        mediaSession = null
        runCatching {
            session.setPlaybackState(
                PlaybackStateCompat.Builder()
                    .setState(PlaybackStateCompat.STATE_STOPPED, 0L, 0f)
                    .build()
            )
            session.isActive = false
            session.release()
        }
    }

    private fun updateNotificationInPlace(title: String, subtitle: String, prayer: PrayerName?) {
        val notification = buildNotification(title = title, subtitle = subtitle, prayer = prayer)
        runCatching {
            NotificationManagerCompat.from(this).notify(NOTIFICATION_ID, notification)
        }.onFailure { err ->
            Timber.w(err, "Failed updating ongoing Adhan/Dua notification in place")
        }
    }

    private fun promoteToForeground(
        subtitle: String,
        prayer: PrayerName?,
        title: String = getString(R.string.adhan_playing_title)
    ): Boolean {
        return try {
            val notification = buildNotification(title = title, subtitle = subtitle, prayer = prayer)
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
        requestedMuezzin: Muezzin,
        source: String,
        customFilePath: String?,
        subtitle: String,
        prayer: PrayerName?
    ) {
        if (mediaPlayer?.isPlaying == true || !isPreparingOrPlaying.compareAndSet(false, true)) {
            Timber.d("Adhan already playing or preparing; ignoring duplicate trigger")
            return
        }

        val mediaChoice = AdhanAudioPolicy.resolveAdhanMediaChoice(
            source = source,
            customFilePath = customFilePath,
            muezzinId = requestedMuezzin.id
        )
        val usingCustomFile = mediaChoice is AdhanMediaChoice.CustomFile

        duaTriggeredForSession.set(false)
        isPlayingDua = false
        currentPrayer = prayer
        duaEnabledForCurrentAdhan = false
        preCachedDuaFile = null

        _playbackState.value = AdhanPlaybackState(
            isPlaying = true,
            muezzinId = if (usingCustomFile) null else requestedMuezzin.id,
            isPreview = previewMode,
            isCustomSource = usingCustomFile,
            isPlayingDua = false
        )

        acquireWakeLock()
        playbackJob?.cancel()
        previewStopJob?.cancel()
        duaTimeoutJob?.cancel()

        playbackJob = serviceScope.launch(Dispatchers.IO) {
            var player: MediaPlayer? = null
            try {
                if (AdhanAudioPolicy.isCallActive(this@AdhanPlayerService)) {
                    Timber.i("Skipped Adhan due to active call")
                    withContext(Dispatchers.Main.immediate) {
                        if (!previewMode) postSkippedCallNotification()
                        stopAndSelf()
                    }
                    return@launch
                }

                audioCoordinator.requestStart(
                    kind = AudioKind.ADHAN,
                    owner = SakinahAudioCoordinator.OWNER_ADHAN_SERVICE
                )

                audioOutputRouter.normalizeAudioMode()
                val useMedia = runCatching { settingsRepository.getAdhanUseMediaUsage() }
                    .getOrDefault(false)
                val hasHeadset = audioOutputRouter.hasHeadsetConnected()
                val audioAttributes = audioOutputRouter.buildAttributes(
                    contentType = AudioAttributes.CONTENT_TYPE_MUSIC,
                    forceMedia = useMedia
                )
                val usage = audioAttributes.usage

                audioCoordinator.requestAudioFocus(
                    kind = AudioKind.ADHAN,
                    owner = SakinahAudioCoordinator.OWNER_ADHAN_SERVICE,
                    usageOverride = usage,
                    contentTypeOverride = AudioAttributes.CONTENT_TYPE_MUSIC,
                    listener = audioFocusListener
                )

                val playableFile: File? = when (mediaChoice) {
                    is AdhanMediaChoice.CustomFile -> mediaChoice.file
                    is AdhanMediaChoice.BundledMuezzin -> {
                        if (mediaChoice.fallbackUsed) {
                            Timber.w(
                                "Custom Adhan file missing or unreadable (%s); falling back to Tobar",
                                customFilePath
                            )
                        }
                        resolvePlayableAdhanFileWithFallback(this@AdhanPlayerService, mediaChoice.muezzin)
                    }
                }

                if (playableFile == null) {
                    Timber.w(
                        "Adhan media missing for requested=%s/%s and fallback=%s",
                        requestedMuezzin.videoAssetPath,
                        requestedMuezzin.assetPath,
                        MuezzinRegistry.TOBAR.videoAssetPath
                    )
                    withContext(Dispatchers.Main.immediate) {
                        postErrorNotification()
                        stopAndSelf()
                    }
                    return@launch
                }

                val adhanDuaEnabled = if (!previewMode && prayer != null) {
                    runCatching { settingsRepository.getPerPrayerSettings(prayer).duaAfterAdhanEnabled }
                        .getOrDefault(false)
                } else {
                    false
                }
                duaEnabledForCurrentAdhan = adhanDuaEnabled
                if (adhanDuaEnabled) {
                    // Pre-cache dua MP3 so transition on completion is instant (zero gap)
                    preCachedDuaFile = ShortAudioPlayer.copyAssetToCache(
                        this@AdhanPlayerService,
                        DUA_AFTER_ADHAN_ASSET_PATH,
                        DUA_AFTER_ADHAN_CACHE_NAME
                    )
                }

                activeSourceFile = playableFile
                activeContentType = AudioAttributes.CONTENT_TYPE_MUSIC
                activeForceMedia = useMedia
                activePreviewMode = previewMode
                activeHasHeadset = hasHeadset

                player = createConfiguredPlayer(
                    sourceFile = playableFile,
                    audioAttributes = audioAttributes,
                    previewMode = previewMode,
                    prayer = prayer,
                    isDua = false
                )
                player.prepare()

                if (!isPreparingOrPlaying.get()) {
                    runCatching { player.release() }
                    return@launch
                }

                mediaPlayer = player
                if (usage == AudioAttributes.USAGE_ALARM) {
                    volumeKeySync.start()
                } else {
                    volumeKeySync.stop()
                }
                registerAudioDeviceCallback()
                val adhanTitle = getString(R.string.adhan_playing_title)
                val adhanDurationMs = runCatching { player.duration.toLong() }.getOrDefault(0L)
                withContext(Dispatchers.Main.immediate) {
                    updateMediaSessionMetadata(
                        title = adhanTitle,
                        artist = subtitle,
                        durationMs = adhanDurationMs,
                        isPlaying = true
                    )
                }
                player.start()
                player.setVolume(PLAYBACK_VOLUME, PLAYBACK_VOLUME)
                Timber.d(
                    "Adhan playback started from=%s (%d bytes). custom=%s, duration=%d, preview=%s, duaAfter=%s, headset=%s, usage=%d",
                    playableFile.absolutePath,
                    playableFile.length(),
                    usingCustomFile,
                    adhanDurationMs,
                    previewMode,
                    adhanDuaEnabled,
                    hasHeadset,
                    usage
                )

                if (!previewMode && AdhanOverlayManager.canDrawOverlays(this@AdhanPlayerService)) {
                    overlayManager?.show(
                        prayer = prayer,
                        subtitle = subtitle,
                        onStopClick = {
                            sendBroadcast(Intent(ACTION_VIDEO_STOP_REQUESTED).setPackage(packageName))
                            stopAndSelf()
                        }
                    )
                }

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

    /**
     * Immediately and seamlessly chains from completed Adhan into dua_after_adhan.mp3
     * inside the SAME foreground service, wake lock, audio focus, coordinator session,
     * NOTIFICATION_ID (9001, onlyAlertOnce), and MediaSessionCompat instance.
     */
    private fun chainToDuaPlayback(
        completedAdhanPlayer: MediaPlayer,
        duaFile: File,
        prayer: PrayerName?
    ) {
        val duaMeta = resolveDuaMetadata(this)
        isPlayingDua = true
        _playbackState.value = _playbackState.value.copy(
            isPlaying = true,
            isPreview = false,
            isPlayingDua = true
        )
        overlayManager?.dismiss()

        var duaPlayer: MediaPlayer? = null
        try {
            audioOutputRouter.normalizeAudioMode()
            val hasHeadset = audioOutputRouter.hasHeadsetConnected()
            val duaAttrs = audioOutputRouter.buildAttributes(
                contentType = AudioAttributes.CONTENT_TYPE_SPEECH,
                forceMedia = activeForceMedia
            )
            activeSourceFile = duaFile
            activeContentType = AudioAttributes.CONTENT_TYPE_SPEECH
            activePreviewMode = false
            activeHasHeadset = hasHeadset

            audioCoordinator.requestAudioFocus(
                kind = AudioKind.ADHAN,
                owner = SakinahAudioCoordinator.OWNER_ADHAN_SERVICE,
                usageOverride = duaAttrs.usage,
                contentTypeOverride = AudioAttributes.CONTENT_TYPE_SPEECH,
                listener = audioFocusListener
            )

            duaPlayer = createConfiguredPlayer(
                sourceFile = duaFile,
                audioAttributes = duaAttrs,
                previewMode = false,
                prayer = prayer,
                isDua = true
            )
            duaPlayer.prepare()

            if (!isPreparingOrPlaying.get()) {
                runCatching { duaPlayer.release() }
                runCatching { completedAdhanPlayer.release() }
                return
            }

            if (duaAttrs.usage == AudioAttributes.USAGE_ALARM) {
                volumeKeySync.start()
            } else {
                volumeKeySync.stop()
            }

            val duaDurationMs = runCatching { duaPlayer.duration.toLong() }.getOrDefault(0L)
            val safetyTimeoutMs = computeDuaSafetyTimeoutMs(duaDurationMs)
            extendWakeLock(safetyTimeoutMs + 5_000L)

            // Update SAME foreground notification and MediaSession metadata in-place (zero gap, no re-alert)
            updateNotificationInPlace(title = duaMeta.title, subtitle = duaMeta.artist, prayer = prayer)
            updateMediaSessionMetadata(
                title = duaMeta.title,
                artist = duaMeta.artist,
                durationMs = duaDurationMs,
                isPlaying = true
            )

            mediaPlayer = duaPlayer
            duaPlayer.start()
            duaPlayer.setVolume(PLAYBACK_VOLUME, PLAYBACK_VOLUME)
            scheduleDuaSafetyTimeout(safetyTimeoutMs, prayer)
            runCatching { completedAdhanPlayer.release() }

            Timber.d(
                "Seamless chain started Dua after Adhan (%s, duration=%dms, timeout=%dms, headset=%s)",
                duaFile.absolutePath,
                duaDurationMs,
                safetyTimeoutMs,
                hasHeadset
            )
        } catch (err: Exception) {
            Timber.e(err, "Failed chaining to Dua after Adhan; stopping cleanly")
            runCatching { duaPlayer?.release() }
            runCatching { completedAdhanPlayer.release() }
            stopAndSelf()
            postActionHandler.onAdhanCompleted(prayer)
        }
    }

    /**
     * Plays Dua after Adhan immediately after VideoAlarmActivity hands off ownership.
     * Reuses the same NOTIFICATION_ID (9001), MediaSession metadata, USAGE_ALARM, and AudioOutputRouter.
     */
    private fun startStandaloneDuaPlayback(
        prayer: PrayerName?,
        duaMeta: AdhanPlaybackMetadata
    ) {
        if (!duaTriggeredForSession.compareAndSet(false, true)) return
        if (!isPreparingOrPlaying.compareAndSet(false, true)) return

        currentPrayer = prayer
        isPlayingDua = true
        _playbackState.value = AdhanPlaybackState(
            isPlaying = true,
            isPreview = false,
            isPlayingDua = true
        )

        acquireWakeLock()
        playbackJob?.cancel()
        previewStopJob?.cancel()
        duaTimeoutJob?.cancel()

        playbackJob = serviceScope.launch(Dispatchers.IO) {
            var player: MediaPlayer? = null
            try {
                if (AdhanAudioPolicy.isCallActive(this@AdhanPlayerService)) {
                    withContext(Dispatchers.Main.immediate) { stopAndSelf() }
                    return@launch
                }

                audioOutputRouter.normalizeAudioMode()
                val useMedia = runCatching { settingsRepository.getAdhanUseMediaUsage() }.getOrDefault(false)
                val hasHeadset = audioOutputRouter.hasHeadsetConnected()
                val duaAttrs = audioOutputRouter.buildAttributes(
                    contentType = AudioAttributes.CONTENT_TYPE_SPEECH,
                    forceMedia = useMedia
                )

                // Keep/claim ADHAN ownership continuously so paused Ruqyah / deferred Salawat stay paused until dua ends
                audioCoordinator.requestStart(
                    kind = AudioKind.ADHAN,
                    owner = SakinahAudioCoordinator.OWNER_ADHAN_SERVICE
                )
                audioCoordinator.requestAudioFocus(
                    kind = AudioKind.ADHAN,
                    owner = SakinahAudioCoordinator.OWNER_ADHAN_SERVICE,
                    usageOverride = duaAttrs.usage,
                    contentTypeOverride = AudioAttributes.CONTENT_TYPE_SPEECH,
                    listener = audioFocusListener
                )

                val duaFile = ShortAudioPlayer.copyAssetToCache(
                    this@AdhanPlayerService,
                    DUA_AFTER_ADHAN_ASSET_PATH,
                    DUA_AFTER_ADHAN_CACHE_NAME
                )
                if (duaFile == null) {
                    Timber.w("Dua after Adhan cache copy failed")
                    withContext(Dispatchers.Main.immediate) {
                        stopAndSelf()
                        postActionHandler.onAdhanCompleted(prayer)
                    }
                    return@launch
                }

                activeSourceFile = duaFile
                activeContentType = AudioAttributes.CONTENT_TYPE_SPEECH
                activeForceMedia = useMedia
                activePreviewMode = false
                activeHasHeadset = hasHeadset

                player = createConfiguredPlayer(
                    sourceFile = duaFile,
                    audioAttributes = duaAttrs,
                    previewMode = false,
                    prayer = prayer,
                    isDua = true
                )
                player.prepare()

                if (!isPreparingOrPlaying.get()) {
                    runCatching { player.release() }
                    return@launch
                }

                mediaPlayer = player
                if (duaAttrs.usage == AudioAttributes.USAGE_ALARM) {
                    volumeKeySync.start()
                } else {
                    volumeKeySync.stop()
                }
                registerAudioDeviceCallback()

                val duaDurationMs = runCatching { player.duration.toLong() }.getOrDefault(0L)
                val safetyTimeoutMs = computeDuaSafetyTimeoutMs(duaDurationMs)
                withContext(Dispatchers.Main.immediate) {
                    extendWakeLock(safetyTimeoutMs + 5_000L)
                    updateNotificationInPlace(title = duaMeta.title, subtitle = duaMeta.artist, prayer = prayer)
                    updateMediaSessionMetadata(
                        title = duaMeta.title,
                        artist = duaMeta.artist,
                        durationMs = duaDurationMs,
                        isPlaying = true
                    )
                    scheduleDuaSafetyTimeout(safetyTimeoutMs, prayer)
                }
                player.start()
                player.setVolume(PLAYBACK_VOLUME, PLAYBACK_VOLUME)
                Timber.d(
                    "Standalone Dua after Adhan started from VideoAlarmActivity handoff (duration=%dms, timeout=%dms, headset=%s)",
                    duaDurationMs,
                    safetyTimeoutMs,
                    hasHeadset
                )
            } catch (err: Exception) {
                Timber.e(err, "Failed starting standalone Dua after Adhan")
                runCatching { player?.release() }
                withContext(Dispatchers.Main.immediate) {
                    stopAndSelf()
                    postActionHandler.onAdhanCompleted(prayer)
                }
            }
        }
    }

    private fun scheduleDuaSafetyTimeout(timeoutMs: Long, prayer: PrayerName?) {
        duaTimeoutJob?.cancel()
        duaTimeoutJob = serviceScope.launch {
            delay(timeoutMs)
            Timber.w("Dua after Adhan safety timeout (%dms) reached; stopping cleanly", timeoutMs)
            stopAndSelf()
            postActionHandler.onAdhanCompleted(prayer)
        }
    }


    private fun resolvePlayableAdhanFileWithFallback(context: Context, requested: Muezzin): File? {
        resolvePlayableAdhanFile(context, requested)?.let { return it }
        if (requested.id != MuezzinRegistry.TOBAR.id) {
            Timber.w("Muezzin media %s missing; falling back to Tobar", requested.id)
            return resolvePlayableAdhanFile(context, MuezzinRegistry.TOBAR)
        }
        return null
    }

    private fun resolvePlayableAdhanFile(context: Context, muezzin: Muezzin): File? {
        val resolved = MuezzinRegistry.resolveMediaSource(context, muezzin) ?: return null
        return MuezzinRegistry.resolveCachedFile(
            context = context,
            assetPath = resolved.assetPath,
            cacheFileName = resolved.cacheFileName
        )
    }

    private fun postSkippedCallNotification() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }
        val accent = PrayerColors.argbForSalawat()
        val largeIcon = PrayerColors.renderBrandedLargeIcon(this, "adhan_call_skip", accent)
        val body = getString(R.string.adhan_skipped_call_body)
        val notification = NotificationCompat.Builder(this, NotificationChannels.CHANNEL_PRE_ADHAN)
            .setSmallIcon(R.drawable.ic_notification_sakinah)
            .setLargeIcon(largeIcon)
            .setColor(accent)
            .setColorized(true)
            .setContentTitle(getString(R.string.adhan_skipped_call_title))
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setSilent(true)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setContentIntent(createOpenAppPendingIntent())
            .build()
        runCatching {
            NotificationManagerCompat.from(this).notify(NOTIFICATION_ID_CALL_SKIPPED, notification)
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

    private fun acquireWakeLock(timeoutMs: Long = WAKE_LOCK_TIMEOUT_MS) {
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
                lock.acquire(timeoutMs)
            }
        } catch (err: Exception) {
            Timber.w(err, "Unable to acquire Adhan wake lock")
        }
    }

    private fun extendWakeLock(timeoutMs: Long) {
        val lock = wakeLock ?: run {
            acquireWakeLock(timeoutMs)
            return
        }
        try {
            lock.acquire(timeoutMs)
        } catch (err: Exception) {
            Timber.w(err, "Unable to extend Adhan wake lock")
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

    private fun createConfiguredPlayer(
        sourceFile: File,
        audioAttributes: AudioAttributes,
        previewMode: Boolean,
        prayer: PrayerName?,
        isDua: Boolean
    ): MediaPlayer {
        return MediaPlayer().apply {
            setAudioAttributes(audioAttributes)
            isLooping = false
            setOnCompletionListener { completedPlayer ->
                if (isDua) {
                    Timber.d("Dua after Adhan playback completed naturally")
                    duaTimeoutJob?.cancel()
                    stopAndSelf()
                    postActionHandler.onAdhanCompleted(prayer)
                } else {
                    Timber.d("Adhan playback completed naturally")
                    val cachedDua = preCachedDuaFile
                    val action = resolveCompletionAction(
                        previewMode = previewMode,
                        duaAfterAdhanEnabled = duaEnabledForCurrentAdhan,
                        duaAssetAvailable = cachedDua != null && cachedDua.exists() && cachedDua.length() > 0L,
                        duaAlreadyPlayed = duaTriggeredForSession.get()
                    )
                    if (action == AdhanCompletionAction.PLAY_DUA && cachedDua != null &&
                        !AdhanAudioPolicy.isCallActive(this@AdhanPlayerService) &&
                        duaTriggeredForSession.compareAndSet(false, true)
                    ) {
                        chainToDuaPlayback(
                            completedAdhanPlayer = completedPlayer,
                            duaFile = cachedDua,
                            prayer = prayer
                        )
                    } else {
                        stopAndSelf()
                        if (!previewMode) {
                            postActionHandler.onAdhanCompleted(prayer)
                        }
                    }
                }
            }
            setOnErrorListener { _, what, extra ->
                Timber.e("MediaPlayer error during Adhan/Dua playback (what=%d, extra=%d)", what, extra)
                if (isDua) {
                    duaTimeoutJob?.cancel()
                    stopAndSelf()
                    postActionHandler.onAdhanCompleted(prayer)
                } else {
                    postErrorNotification()
                    stopAndSelf()
                }
                true
            }
            setDataSource(sourceFile.absolutePath)
            audioOutputRouter.applyRouting(this)
        }
    }

    private fun handleAudioRouteChanged() {
        val current = mediaPlayer ?: return
        val nowHasHeadset = audioOutputRouter.hasHeadsetConnected()
        if (nowHasHeadset == activeHasHeadset) {
            audioOutputRouter.applyRouting(current)
            return
        }
        val sourceFile = activeSourceFile ?: run {
            audioOutputRouter.applyRouting(current)
            return
        }
        if (!isPreparingOrPlaying.get() || !rerouting.compareAndSet(false, true)) return

        val savedPos = runCatching { current.currentPosition }.getOrDefault(0).coerceAtLeast(0)
        val contentType = activeContentType
        val forceMedia = activeForceMedia
        val previewMode = activePreviewMode
        val prayer = currentPrayer
        val playingDuaNow = isPlayingDua

        serviceScope.launch(Dispatchers.IO) {
            try {
                audioOutputRouter.normalizeAudioMode()
                val newHasHeadset = audioOutputRouter.hasHeadsetConnected()
                val newAttrs = audioOutputRouter.buildAttributes(
                    contentType = contentType,
                    forceMedia = forceMedia
                )
                activeHasHeadset = newHasHeadset

                val oldPlayer = mediaPlayer
                mediaPlayer = null
                if (oldPlayer != null) {
                    runCatching { if (oldPlayer.isPlaying) oldPlayer.stop() }
                    runCatching { oldPlayer.reset() }
                    runCatching { oldPlayer.release() }
                }

                if (!isPreparingOrPlaying.get()) return@launch

                audioCoordinator.requestAudioFocus(
                    kind = AudioKind.ADHAN,
                    owner = SakinahAudioCoordinator.OWNER_ADHAN_SERVICE,
                    usageOverride = newAttrs.usage,
                    contentTypeOverride = contentType,
                    listener = audioFocusListener
                )

                val newPlayer = createConfiguredPlayer(
                    sourceFile = sourceFile,
                    audioAttributes = newAttrs,
                    previewMode = previewMode,
                    prayer = prayer,
                    isDua = playingDuaNow
                )
                newPlayer.prepare()
                if (!isPreparingOrPlaying.get()) {
                    runCatching { newPlayer.release() }
                    return@launch
                }
                if (savedPos > 0) {
                    runCatching { newPlayer.seekTo(savedPos) }
                }
                mediaPlayer = newPlayer
                if (newAttrs.usage == AudioAttributes.USAGE_ALARM) {
                    volumeKeySync.start()
                } else {
                    volumeKeySync.stop()
                }
                newPlayer.start()
                newPlayer.setVolume(PLAYBACK_VOLUME, PLAYBACK_VOLUME)
                Timber.i(
                    "AdhanPlayerService hot-switched audio attributes mid-playback: headset=%s, usage=%d, resumeMs=%d",
                    newHasHeadset,
                    newAttrs.usage,
                    savedPos
                )
            } catch (err: Exception) {
                Timber.w(err, "Failed hot-switching AdhanPlayerService audio attributes on route change")
            } finally {
                rerouting.set(false)
            }
        }
    }

    private fun stopPlayback(isReplacing: Boolean = false) {
        isPreparingOrPlaying.set(false)
        isPlayingDua = false
        activeSourceFile = null
        if (!isReplacing) {
            duaTriggeredForSession.set(false)
            duaEnabledForCurrentAdhan = false
            preCachedDuaFile = null
            currentPrayer = null
        }
        _playbackState.value = AdhanPlaybackState()
        previewStopJob?.cancel()
        previewStopJob = null
        duaTimeoutJob?.cancel()
        duaTimeoutJob = null
        playbackJob?.cancel()
        playbackJob = null

        overlayManager?.dismiss()
        unregisterAudioDeviceCallback()
        volumeKeySync.stop()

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

        if (isReplacing) {
            audioCoordinator.abandonAudioFocus(
                kind = AudioKind.ADHAN,
                owner = SakinahAudioCoordinator.OWNER_ADHAN_SERVICE
            )
        } else {
            releaseMediaSession()
            audioCoordinator.onFinished(
                kind = AudioKind.ADHAN,
                owner = SakinahAudioCoordinator.OWNER_ADHAN_SERVICE
            )
        }
        releaseWakeLock()
    }

    private fun registerAudioDeviceCallback() {
        unregisterAudioDeviceCallback()
        audioDeviceCallback = audioOutputRouter.registerListener {
            handleAudioRouteChanged()
        }
    }

    private fun unregisterAudioDeviceCallback() {
        audioOutputRouter.unregisterListener(audioDeviceCallback)
        audioDeviceCallback = null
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

    private fun buildNotification(
        subtitle: String,
        prayer: PrayerName?,
        title: String = getString(R.string.adhan_playing_title)
    ): Notification {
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
            .setContentTitle(title)
            .setContentText(subtitle)
            .setOnlyAlertOnce(true)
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
        overlayManager = null
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        const val ACTION_PLAY_ADHAN = "com.logicart.sakinah.action.PLAY_ADHAN"
        const val ACTION_PLAY_DUA_AFTER_ADHAN = "com.logicart.sakinah.action.PLAY_DUA_AFTER_ADHAN"
        const val ACTION_STOP_ADHAN = "com.logicart.sakinah.action.STOP_ADHAN"
        const val ACTION_VIDEO_STOP_REQUESTED = "com.logicart.sakinah.action.VIDEO_STOP_REQUESTED"
        const val EXTRA_PREVIEW_MODE = "extra_preview_mode"
        const val EXTRA_PREVIEW_DURATION_MS = "extra_preview_duration_ms"
        const val EXTRA_REPLACE_EXISTING = "extra_replace_existing"
        const val EXTRA_MUEZZIN_ID = "extra_muezzin_id"
        const val EXTRA_PRAYER_NAME = "extra_prayer_name"
        const val EXTRA_SOURCE = "extra_source"
        const val EXTRA_CUSTOM_FILE_PATH = "extra_custom_file_path"
        const val EXTRA_CUSTOM_DISPLAY_NAME = "extra_custom_display_name"
        const val EXTRA_CANCEL_NOTIFICATION_ID = "extra_cancel_notification_id"
        const val EXTRA_DUA_ALREADY_HANDLED = "extra_dua_already_handled"
        const val DUA_AFTER_ADHAN_ASSET_PATH = "audio/reminders/dua_after_adhan.mp3"
        const val DUA_AFTER_ADHAN_CACHE_NAME = "dua_after_adhan.mp3"
        const val NOTIFICATION_ID = 9001
        const val NOTIFICATION_ID_ERROR = 9004
        const val NOTIFICATION_ID_CALL_SKIPPED = 9005

        private val _playbackState = MutableStateFlow(AdhanPlaybackState())
        val playbackState: StateFlow<AdhanPlaybackState> = _playbackState.asStateFlow()

        const val PLAYBACK_VOLUME = 1f
        private const val MEDIA_SESSION_TAG = "SakinahAdhan"
        private const val WAKE_LOCK_TAG = "sakinah:adhan_playback"
        private const val WAKE_LOCK_TIMEOUT_MS = 10 * 60 * 1000L
        const val PREVIEW_DURATION_MS = 12_000L
        const val DUA_SAFETY_BUFFER_MS = 10_000L
        const val DEFAULT_DUA_FALLBACK_DURATION_MS = 35_000L
        private const val CONTENT_REQUEST_CODE = 9002
        private const val STOP_REQUEST_CODE = 9003

        fun resolveCompletionAction(
            previewMode: Boolean,
            duaAfterAdhanEnabled: Boolean,
            duaAssetAvailable: Boolean,
            duaAlreadyPlayed: Boolean
        ): AdhanCompletionAction {
            return if (!previewMode && duaAfterAdhanEnabled && duaAssetAvailable && !duaAlreadyPlayed) {
                AdhanCompletionAction.PLAY_DUA
            } else {
                AdhanCompletionAction.STOP
            }
        }

        fun computeDuaSafetyTimeoutMs(durationMs: Long): Long {
            val base = if (durationMs > 0L) durationMs else DEFAULT_DUA_FALLBACK_DURATION_MS
            return base + DUA_SAFETY_BUFFER_MS
        }

        fun resolveDuaMetadata(context: Context): AdhanPlaybackMetadata {
            return AdhanPlaybackMetadata(
                title = context.getString(R.string.dua_after_adhan_title),
                artist = context.getString(R.string.dua_after_adhan_reciter)
            )
        }

        fun startIntent(
            context: Context,
            muezzinId: String = PerPrayerSettings.DEFAULT_MUEZZIN_ID,
            previewMode: Boolean = false,
            prayerName: String? = null,
            previewDurationMs: Long = PREVIEW_DURATION_MS,
            replaceExisting: Boolean = false,
            source: String = PerPrayerSettings.SOURCE_BUNDLED,
            customFilePath: String? = null,
            customDisplayName: String? = null
        ): Intent {
            return Intent(context, AdhanPlayerService::class.java).apply {
                action = ACTION_PLAY_ADHAN
                putExtra(EXTRA_MUEZZIN_ID, muezzinId)
                putExtra(EXTRA_PREVIEW_MODE, previewMode)
                putExtra(EXTRA_PREVIEW_DURATION_MS, previewDurationMs)
                putExtra(EXTRA_REPLACE_EXISTING, replaceExisting)
                putExtra(EXTRA_SOURCE, source)
                if (prayerName != null) {
                    putExtra(EXTRA_PRAYER_NAME, prayerName)
                }
                if (customFilePath != null) {
                    putExtra(EXTRA_CUSTOM_FILE_PATH, customFilePath)
                }
                if (customDisplayName != null) {
                    putExtra(EXTRA_CUSTOM_DISPLAY_NAME, customDisplayName)
                }
            }
        }

        fun startDuaIntent(
            context: Context,
            prayerName: String? = null,
            duaAlreadyHandled: Boolean = false
        ): Intent {
            return Intent(context, AdhanPlayerService::class.java).apply {
                action = ACTION_PLAY_DUA_AFTER_ADHAN
                putExtra(EXTRA_DUA_ALREADY_HANDLED, duaAlreadyHandled)
                if (prayerName != null) {
                    putExtra(EXTRA_PRAYER_NAME, prayerName)
                }
            }
        }

        fun stopIntent(context: Context, cancelNotificationId: Int = -1): Intent {
            return Intent(context, AdhanPlayerService::class.java).apply {
                action = ACTION_STOP_ADHAN
                if (cancelNotificationId > 0) {
                    putExtra(EXTRA_CANCEL_NOTIFICATION_ID, cancelNotificationId)
                }
            }
        }
    }
}
