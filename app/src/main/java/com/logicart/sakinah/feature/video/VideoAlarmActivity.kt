package com.logicart.sakinah.feature.video

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioAttributes
import android.media.AudioDeviceCallback
import android.media.AudioManager
import android.media.MediaPlayer
import android.os.Build
import android.os.Bundle
import android.view.Gravity
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.VideoView
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.VolumeOff
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.logicart.sakinah.R
import com.logicart.sakinah.core.audio.AdhanPhraseItem
import com.logicart.sakinah.core.audio.AdhanPhraseTimeline
import com.logicart.sakinah.core.audio.AdhanPlayerService
import com.logicart.sakinah.core.audio.AudioKind
import com.logicart.sakinah.core.audio.AudioOutputRouter
import com.logicart.sakinah.core.audio.Muezzin
import com.logicart.sakinah.core.audio.MuezzinRegistry
import com.logicart.sakinah.core.audio.SakinahAudioCoordinator
import com.logicart.sakinah.core.data.prefs.SettingsRepository
import com.logicart.sakinah.core.design.CairoFamily
import com.logicart.sakinah.core.design.LogicBlack
import com.logicart.sakinah.core.design.PureWhite
import com.logicart.sakinah.core.design.QuranFontFamily
import com.logicart.sakinah.core.design.SakinahTheme
import com.logicart.sakinah.core.design.SakinahThemeExt
import com.logicart.sakinah.core.design.ThemeMode
import com.logicart.sakinah.core.notifications.PrayerColors
import com.logicart.sakinah.core.prayer.PrayerName
import com.logicart.sakinah.core.utils.IslamicDateHelper
import com.logicart.sakinah.core.audio.VolumeKeySync
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import androidx.lifecycle.lifecycleScope
import com.logicart.sakinah.core.audio.AdhanAudioPolicy
import com.logicart.sakinah.core.audio.ShortAudioPlayer
import kotlinx.coroutines.launch
import timber.log.Timber
import java.io.File
import java.util.concurrent.atomic.AtomicBoolean
import javax.inject.Inject

@AndroidEntryPoint
class VideoAlarmActivity : AppCompatActivity() {

    @Inject
    lateinit var settingsRepository: SettingsRepository

    @Inject
    lateinit var audioCoordinator: SakinahAudioCoordinator

    @Inject
    lateinit var audioOutputRouter: AudioOutputRouter

    @Inject
    lateinit var volumeKeySync: VolumeKeySync

    private var activeVideoView: VideoView? = null
    private var activeMediaPlayer: MediaPlayer? = null
    private var audioDeviceCallback: AudioDeviceCallback? = null
    private var stopReceiverRegistered = false
    private val completionHandled = AtomicBoolean(false)
    @Volatile
    private var handedOffToDua = false
    @Volatile
    private var duaAfterAdhanEnabled = false
    @Volatile
    private var currentHasHeadset = false
    @Volatile
    private var currentVideoPath: String? = null
    @Volatile
    private var pendingSeekMs: Int = 0

    private val audioFocusListener = AudioManager.OnAudioFocusChangeListener { change ->
        if (change == AudioManager.AUDIOFOCUS_LOSS ||
            change == AudioManager.AUDIOFOCUS_LOSS_TRANSIENT
        ) {
            Timber.i("VideoAlarmActivity lost AudioFocus (%d); finishing cleanly", change)
            releaseVideoAndFinish()
        }
    }

    private val stopBroadcastReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == AdhanPlayerService.ACTION_VIDEO_STOP_REQUESTED) {
                Timber.d("VideoAlarmActivity received stop broadcast; closing")
                releaseVideoAndFinish()
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        audioOutputRouter.normalizeAudioMode()
        val initialHasHeadset = audioOutputRouter.hasHeadsetConnected()
        currentHasHeadset = initialHasHeadset
        updateStreamAndVolumeSync(initialHasHeadset)
        configureLockScreenAndImmersive()
        enableEdgeToEdge()

        val muezzinId = intent.getStringExtra(EXTRA_MUEZZIN_ID)
        val muezzin = MuezzinRegistry.byId(muezzinId)
        val prayer = intent.getStringExtra(EXTRA_PRAYER_NAME)
            ?.let { raw -> runCatching { PrayerName.valueOf(raw) }.getOrNull() }
            ?: PrayerName.FAJR
        val videoAssetPath = intent.getStringExtra(EXTRA_VIDEO_ASSET_PATH)
            ?: muezzin.videoAssetPath
        val videoCacheName = intent.getStringExtra(EXTRA_VIDEO_CACHE_NAME)
            ?: muezzin.videoCacheFileName
        val phraseJsonPath = intent.getStringExtra(EXTRA_PHRASE_JSON_PATH)
            ?: muezzin.phraseJsonPath
        val notificationId = intent.getIntExtra(EXTRA_NOTIFICATION_ID, -1)

        // Transfer ADHAN priority ownership before stopping background AdhanPlayerService so Ruqyah/Salawat stay paused
        audioCoordinator.requestStart(
            kind = AudioKind.ADHAN,
            owner = SakinahAudioCoordinator.OWNER_VIDEO_ADHAN
        )
        val initialUsage = if (initialHasHeadset) {
            AudioAttributes.USAGE_MEDIA
        } else {
            AudioAttributes.USAGE_ALARM
        }
        audioCoordinator.requestAudioFocus(
            kind = AudioKind.ADHAN,
            owner = SakinahAudioCoordinator.OWNER_VIDEO_ADHAN,
            usageOverride = initialUsage,
            contentTypeOverride = AudioAttributes.CONTENT_TYPE_MUSIC,
            listener = audioFocusListener
        )

        // Ensure background service audio stops immediately when fullscreen video launches (no double audio)
        runCatching { stopService(Intent(this, AdhanPlayerService::class.java)) }
        if (notificationId > 0) {
            runCatching { NotificationManagerCompat.from(this).cancel(notificationId) }
        }

        registerStopReceiver()

        // Preload per-prayer Dua-after-Adhan flag and warm cache so video->dua handoff has zero delay
        lifecycleScope.launch(Dispatchers.IO) {
            val enabled = runCatching {
                settingsRepository.getPerPrayerSettings(prayer).duaAfterAdhanEnabled
            }.getOrDefault(false)
            duaAfterAdhanEnabled = enabled
            if (enabled) {
                ShortAudioPlayer.copyAssetToCache(
                    this@VideoAlarmActivity,
                    AdhanPlayerService.DUA_AFTER_ADHAN_ASSET_PATH,
                    AdhanPlayerService.DUA_AFTER_ADHAN_CACHE_NAME
                )
            }
        }

        setContent {
            val themeMode by settingsRepository.themeMode.collectAsStateWithLifecycle(initialValue = ThemeMode.ART)
            var cachedVideoFile by remember { mutableStateOf<File?>(null) }
            var phrases by remember { mutableStateOf<List<AdhanPhraseItem>>(emptyList()) }
            var isMuted by remember { mutableStateOf(false) }

            val view = LocalView.current
            SideEffect {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = false
                controller.isAppearanceLightNavigationBars = false
            }

            LaunchedEffect(videoAssetPath, videoCacheName, phraseJsonPath) {
                val result = withContext(Dispatchers.IO) {
                    val file = MuezzinRegistry.resolveCachedFile(
                        context = this@VideoAlarmActivity,
                        assetPath = videoAssetPath,
                        cacheFileName = videoCacheName
                    )
                    val loadedPhrases = if (file != null) {
                        AdhanPhraseTimeline.loadFromAssets(this@VideoAlarmActivity, phraseJsonPath)
                    } else {
                        emptyList()
                    }
                    file to loadedPhrases
                }
                if (result.first == null) {
                    Timber.w("Adhan video asset missing (%s); finishing VideoAlarmActivity", videoAssetPath)
                    releaseVideoAndFinish()
                    return@LaunchedEffect
                }
                phrases = result.second
                currentVideoPath = result.first?.absolutePath
                cachedVideoFile = result.first
            }

            LaunchedEffect(isMuted, activeMediaPlayer) {
                val vol = if (isMuted) 0f else PLAYBACK_VOLUME
                runCatching { activeMediaPlayer?.setVolume(vol, vol) }
            }

            SakinahTheme(mode = themeMode) {
                VideoAlarmScreen(
                    prayer = prayer,
                    muezzin = muezzin,
                    cachedVideoFile = cachedVideoFile,
                    phrases = phrases,
                    isMuted = isMuted,
                    initialAudioAttributes = audioOutputRouter.buildAttributes(
                        contentType = AudioAttributes.CONTENT_TYPE_MUSIC
                    ),
                    onToggleMute = { isMuted = !isMuted },
                    onClose = { releaseVideoAndFinish() },
                    onVideoViewBound = { vv -> activeVideoView = vv },
                    onMediaPlayerPrepared = { mp ->
                        activeMediaPlayer = mp
                        applyPreferredOutputDevice(mp)
                        val resumeMs = pendingSeekMs
                        if (resumeMs > 0) {
                            pendingSeekMs = 0
                            runCatching { activeVideoView?.seekTo(resumeMs) }
                        }
                        val vol = if (isMuted) 0f else PLAYBACK_VOLUME
                        runCatching { mp.setVolume(vol, vol) }
                        registerAudioDeviceCallback()
                    },
                    onVideoCompleted = { handleVideoCompleted(prayer) },
                    onVideoError = { releaseVideoAndFinish() }
                )
            }
        }
    }

    private fun configureLockScreenAndImmersive() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
            )
        }
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    }

    private fun registerStopReceiver() {
        if (stopReceiverRegistered) return
        val filter = IntentFilter(AdhanPlayerService.ACTION_VIDEO_STOP_REQUESTED)
        ContextCompat.registerReceiver(
            this,
            stopBroadcastReceiver,
            filter,
            ContextCompat.RECEIVER_NOT_EXPORTED
        )
        stopReceiverRegistered = true
    }

    private fun updateStreamAndVolumeSync(hasHeadset: Boolean) {
        if (hasHeadset) {
            volumeControlStream = AudioManager.STREAM_MUSIC
            volumeKeySync.stop()
        } else {
            volumeControlStream = AudioManager.STREAM_ALARM
            volumeKeySync.start()
        }
    }

    private fun applyPreferredOutputDevice(mp: MediaPlayer) {
        audioOutputRouter.applyRouting(mp)
    }

    private fun registerAudioDeviceCallback() {
        unregisterAudioDeviceCallback()
        audioDeviceCallback = audioOutputRouter.registerListener {
            val nowHasHeadset = audioOutputRouter.hasHeadsetConnected()
            if (nowHasHeadset == currentHasHeadset) {
                val mp = activeMediaPlayer ?: return@registerListener
                applyPreferredOutputDevice(mp)
                return@registerListener
            }

            currentHasHeadset = nowHasHeadset
            updateStreamAndVolumeSync(nowHasHeadset)
            audioOutputRouter.normalizeAudioMode()
            val newAttrs = audioOutputRouter.buildAttributes(
                contentType = AudioAttributes.CONTENT_TYPE_MUSIC
            )
            audioCoordinator.requestAudioFocus(
                kind = AudioKind.ADHAN,
                owner = SakinahAudioCoordinator.OWNER_VIDEO_ADHAN,
                usageOverride = newAttrs.usage,
                contentTypeOverride = AudioAttributes.CONTENT_TYPE_MUSIC,
                listener = audioFocusListener
            )

            val vv = activeVideoView
            val videoPath = currentVideoPath
            if (vv != null && videoPath != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                pendingSeekMs = runCatching { vv.currentPosition }.getOrDefault(0).coerceAtLeast(0)
                runCatching {
                    vv.setAudioAttributes(newAttrs)
                    vv.setVideoPath(videoPath)
                }
            } else {
                activeMediaPlayer?.let { applyPreferredOutputDevice(it) }
            }
        }
    }

    private fun unregisterAudioDeviceCallback() {
        audioOutputRouter.unregisterListener(audioDeviceCallback)
        audioDeviceCallback = null
    }

    private fun handleVideoCompleted(prayer: PrayerName) {
        if (!completionHandled.compareAndSet(false, true)) return
        val shouldPlayDua = duaAfterAdhanEnabled &&
            !AdhanAudioPolicy.isCallActive(this) &&
            ShortAudioPlayer.hasAsset(this, AdhanPlayerService.DUA_AFTER_ADHAN_ASSET_PATH)

        if (shouldPlayDua) {
            handedOffToDua = true
            // Transfer ADHAN priority ownership before finishing so Ruqyah/Salawat remain paused continuously
            audioCoordinator.requestStart(
                kind = AudioKind.ADHAN,
                owner = SakinahAudioCoordinator.OWNER_ADHAN_SERVICE
            )
            val started = runCatching {
                ContextCompat.startForegroundService(
                    this,
                    AdhanPlayerService.startDuaIntent(
                        context = this,
                        prayerName = prayer.name,
                        duaAlreadyHandled = false
                    )
                )
            }.isSuccess
            if (started) {
                unregisterAudioDeviceCallback()
                volumeKeySync.stop()
                runCatching { activeVideoView?.stopPlayback() }
                activeVideoView = null
                activeMediaPlayer = null
                if (!isFinishing) {
                    finish()
                }
                return
            } else {
                Timber.w("Failed handing off video completion to Dua after Adhan service")
                handedOffToDua = false
                audioCoordinator.onFinished(
                    kind = AudioKind.ADHAN,
                    owner = SakinahAudioCoordinator.OWNER_ADHAN_SERVICE
                )
            }
        }
        releaseVideoAndFinish()
    }

    private fun releaseVideoAndFinish() {
        completionHandled.set(true)
        unregisterAudioDeviceCallback()
        volumeKeySync.stop()
        runCatching { activeVideoView?.stopPlayback() }
        activeVideoView = null
        activeMediaPlayer = null
        if (!handedOffToDua) {
            audioCoordinator.onFinished(
                kind = AudioKind.ADHAN,
                owner = SakinahAudioCoordinator.OWNER_VIDEO_ADHAN
            )
        }
        if (!isFinishing) {
            finish()
        }
    }

    override fun onStop() {
        super.onStop()
        if (!isChangingConfigurations) {
            releaseVideoAndFinish()
        }
    }

    override fun onDestroy() {
        unregisterAudioDeviceCallback()
        volumeKeySync.stop()
        if (stopReceiverRegistered) {
            runCatching { unregisterReceiver(stopBroadcastReceiver) }
            stopReceiverRegistered = false
        }
        runCatching { activeVideoView?.stopPlayback() }
        activeVideoView = null
        activeMediaPlayer = null
        if (!handedOffToDua) {
            audioCoordinator.onFinished(
                kind = AudioKind.ADHAN,
                owner = SakinahAudioCoordinator.OWNER_VIDEO_ADHAN
            )
        }
        super.onDestroy()
    }

    companion object {
        const val PLAYBACK_VOLUME = 1f
        const val EXTRA_VIDEO_ASSET_PATH = "extra_video_asset_path"
        const val EXTRA_VIDEO_CACHE_NAME = "extra_video_cache_name"
        const val EXTRA_MUEZZIN_ID = "extra_muezzin_id"
        const val EXTRA_PRAYER_NAME = "extra_prayer_name"
        const val EXTRA_PHRASE_JSON_PATH = "extra_phrase_json_path"
        const val EXTRA_NOTIFICATION_ID = "extra_notification_id"

        fun createIntent(
            context: Context,
            prayer: PrayerName,
            muezzin: Muezzin,
            notificationId: Int = -1
        ): Intent {
            return Intent(context, VideoAlarmActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP
                putExtra(EXTRA_PRAYER_NAME, prayer.name)
                putExtra(EXTRA_MUEZZIN_ID, muezzin.id)
                putExtra(EXTRA_VIDEO_ASSET_PATH, muezzin.videoAssetPath)
                putExtra(EXTRA_VIDEO_CACHE_NAME, muezzin.videoCacheFileName)
                putExtra(EXTRA_PHRASE_JSON_PATH, muezzin.phraseJsonPath)
                if (notificationId > 0) {
                    putExtra(EXTRA_NOTIFICATION_ID, notificationId)
                }
            }
        }
    }
}

@Composable
private fun VideoAlarmScreen(
    prayer: PrayerName,
    muezzin: Muezzin,
    cachedVideoFile: File?,
    phrases: List<AdhanPhraseItem>,
    isMuted: Boolean,
    initialAudioAttributes: AudioAttributes,
    onToggleMute: () -> Unit,
    onClose: () -> Unit,
    onVideoViewBound: (VideoView) -> Unit,
    onMediaPlayerPrepared: (MediaPlayer) -> Unit,
    onVideoCompleted: () -> Unit,
    onVideoError: () -> Unit
) {
    val tokens = SakinahThemeExt.tokens
    val prayerAccent = remember(prayer) { PrayerColors.colorFor(prayer) }
    val isFriday = remember { IslamicDateHelper.isFriday() }
    val prayerLabel = stringResource(
        when {
            prayer == PrayerName.DHUHR && isFriday -> R.string.prayer_jumuah
            prayer == PrayerName.FAJR -> R.string.prayer_fajr
            prayer == PrayerName.DHUHR -> R.string.prayer_dhuhr
            prayer == PrayerName.ASR -> R.string.prayer_asr
            prayer == PrayerName.MAGHRIB -> R.string.prayer_maghrib
            prayer == PrayerName.ISHA -> R.string.prayer_isha
            else -> R.string.prayer_sunrise
        }
    )
    val muezzinName = stringResource(muezzin.nameRes)

    var videoViewRef by remember { mutableStateOf<VideoView?>(null) }
    var activePhrase by remember { mutableStateOf("") }

    LaunchedEffect(videoViewRef, phrases) {
        val vv = videoViewRef ?: return@LaunchedEffect
        if (phrases.isNotEmpty()) {
            activePhrase = phrases.first().textAr
        }
        while (isActive) {
            val pos = runCatching { vv.currentPosition.toLong() }.getOrDefault(0L)
            val resolved = AdhanPhraseTimeline.activePhraseAt(phrases, pos)
            if (resolved.isNotBlank() && resolved != activePhrase) {
                activePhrase = resolved
            }
            delay(100L)
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            runCatching { videoViewRef?.stopPlayback() }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(LogicBlack)
    ) {
        if (cachedVideoFile != null) {
            AndroidView(
                factory = { ctx ->
                    val container = FrameLayout(ctx).apply {
                        setBackgroundColor(android.graphics.Color.BLACK)
                    }
                    val videoView = VideoView(ctx).apply {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                            setAudioAttributes(initialAudioAttributes)
                        }
                        layoutParams = FrameLayout.LayoutParams(
                            FrameLayout.LayoutParams.MATCH_PARENT,
                            FrameLayout.LayoutParams.MATCH_PARENT,
                            Gravity.CENTER
                        )
                        setOnPreparedListener { mp ->
                            onMediaPlayerPrepared(mp)
                            start()
                        }
                        setOnCompletionListener { onVideoCompleted() }
                        setOnErrorListener { _, what, extra ->
                            Timber.e("VideoView error (what=%d, extra=%d)", what, extra)
                            onVideoError()
                            true
                        }
                        setVideoPath(cachedVideoFile.absolutePath)
                    }
                    container.addView(videoView)
                    videoViewRef = videoView
                    onVideoViewBound(videoView)
                    container
                },
                modifier = Modifier.fillMaxSize()
            )
        }

        // Top and bottom subtle scrims for crisp overlay contrast
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(160.dp)
                .align(Alignment.TopCenter)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            LogicBlack.copy(alpha = 0.82f),
                            Color.Transparent
                        )
                    )
                )
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(220.dp)
                .align(Alignment.BottomCenter)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Transparent,
                            LogicBlack.copy(alpha = 0.86f)
                        )
                    )
                )
        )

        // Top header: Prayer badge + Muezzin name + Mute + Close
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 14.dp)
                .align(Alignment.TopCenter),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(prayerAccent)
                    )
                    Text(
                        text = prayerLabel,
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontFamily = CairoFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = prayerAccent
                    )
                }
                Text(
                    text = muezzinName,
                    style = MaterialTheme.typography.bodyMedium.copy(fontFamily = CairoFamily),
                    color = PureWhite.copy(alpha = 0.9f)
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onToggleMute,
                    modifier = Modifier.testTag("video_alarm_mute_button")
                ) {
                    Icon(
                        imageVector = if (isMuted) {
                            Icons.AutoMirrored.Outlined.VolumeOff
                        } else {
                            Icons.AutoMirrored.Outlined.VolumeUp
                        },
                        contentDescription = stringResource(
                            if (isMuted) R.string.adhan_video_unmute else R.string.adhan_video_mute
                        ),
                        tint = if (isMuted) tokens.accentWarm else PureWhite
                    )
                }
                IconButton(
                    onClick = onClose,
                    modifier = Modifier.testTag("video_alarm_close_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = stringResource(R.string.adhan_video_close),
                        tint = PureWhite
                    )
                }
            }
        }

        // Bottom region: Synced Adhan Phrase + Marquee Ticker
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 18.dp)
                .align(Alignment.BottomCenter),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (activePhrase.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = LogicBlack.copy(alpha = 0.62f),
                    border = BorderStroke(1.dp, tokens.accentGold.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    AnimatedContent(
                        targetState = activePhrase,
                        transitionSpec = {
                            fadeIn(animationSpec = tween(250)) togetherWith
                                fadeOut(animationSpec = tween(250))
                        },
                        label = "adhan_synced_phrase",
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 16.dp)
                    ) { phraseText ->
                        Text(
                            text = phraseText,
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontFamily = QuranFontFamily,
                                fontSize = 30.sp,
                                lineHeight = 44.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = tokens.accentGold,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("video_alarm_synced_phrase")
                        )
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(50),
                color = LogicBlack.copy(alpha = 0.72f),
                border = BorderStroke(1.dp, prayerAccent.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = stringResource(
                            R.string.adhan_video_ticker_format,
                            prayerLabel,
                            muezzinName
                        ),
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontFamily = CairoFamily,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = PureWhite,
                        maxLines = 1,
                        modifier = Modifier
                            .fillMaxWidth()
                            .basicMarquee(iterations = Int.MAX_VALUE)
                            .testTag("video_alarm_marquee_ticker")
                    )
                }
            }
        }
    }
}
