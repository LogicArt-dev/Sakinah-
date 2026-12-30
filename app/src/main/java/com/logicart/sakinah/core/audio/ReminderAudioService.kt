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
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.logicart.sakinah.R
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
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import timber.log.Timber
import java.io.File
import java.io.FileOutputStream
import java.time.DayOfWeek
import java.time.LocalDate
import java.util.concurrent.atomic.AtomicBoolean
import javax.inject.Inject

@AndroidEntryPoint
class ReminderAudioService : Service() {

    @Inject
    lateinit var settingsRepository: SettingsRepository

    @Inject
    lateinit var audioCoordinator: SakinahAudioCoordinator

    @Inject
    lateinit var audioOutputRouter: AudioOutputRouter

    @Inject
    lateinit var volumeKeySync: VolumeKeySync

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var mediaPlayer: MediaPlayer? = null
    private var audioDeviceCallback: AudioDeviceCallback? = null
    private var wakeLock: PowerManager.WakeLock? = null
    private var timeoutJob: Job? = null
    private var playbackJob: Job? = null
    private var linkedCancelNotificationId: Int = -1
    private val isActive = AtomicBoolean(false)
    private val rerouting = AtomicBoolean(false)
    @Volatile
    private var activeSourceFile: File? = null
    @Volatile
    private var activeForceMedia: Boolean = false
    @Volatile
    private var activeHasHeadset: Boolean = false

    private val audioFocusListener = AudioManager.OnAudioFocusChangeListener { change ->
        if (change == AudioManager.AUDIOFOCUS_LOSS ||
            change == AudioManager.AUDIOFOCUS_LOSS_TRANSIENT
        ) {
            Timber.i("ReminderAudioService lost audio focus (%d); stopping politely", change)
            serviceScope.launch { stopAndSelf() }
        }
    }

    override fun onCreate() {
        super.onCreate()
        NotificationChannels.createAll(this)
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                val explicitNotifId = intent.getIntExtra(EXTRA_CANCEL_NOTIFICATION_ID, -1)
                val targetNotifId = if (explicitNotifId > 0) explicitNotifId else linkedCancelNotificationId
                val notifyStop = intent.getBooleanExtra(EXTRA_NOTIFY_PRE_PRAYER_STOP, false) ||
                    targetNotifId > 0
                if (targetNotifId > 0) {
                    runCatching { NotificationManagerCompat.from(this).cancel(targetNotifId) }
                }
                if (notifyStop) {
                    sendBroadcast(Intent(ACTION_PRE_PRAYER_STOP_REQUESTED).setPackage(packageName))
                }
                stopAndSelf()
                return START_NOT_STICKY
            }
            ACTION_PLAY_ASSET -> {
                val assetPath = intent.getStringExtra(EXTRA_ASSET_PATH)
                val title = intent.getStringExtra(EXTRA_TITLE)
                    ?.takeIf { it.isNotBlank() }
                    ?: getString(R.string.reminder_prep_title)
                val body = intent.getStringExtra(EXTRA_BODY)
                    ?.takeIf { it.isNotBlank() }
                    ?: getString(R.string.reminder_prep_generic)
                val color = intent.getIntExtra(EXTRA_COLOR, PrayerColors.argbForSalawat())
                val tag = intent.getStringExtra(EXTRA_TAG) ?: "reminder"
                val suppressAlert = intent.getBooleanExtra(EXTRA_SUPPRESS_ALERT_NOTIFICATION, false)
                val timeoutMs = intent.getLongExtra(EXTRA_TIMEOUT_MS, DEFAULT_TIMEOUT_MS)
                val audioUsage = intent.getIntExtra(EXTRA_AUDIO_USAGE, AudioAttributes.USAGE_ALARM)
                val cancelNotifId = intent.getIntExtra(EXTRA_CANCEL_NOTIFICATION_ID, -1)
                if (cancelNotifId > 0) {
                    linkedCancelNotificationId = cancelNotifId
                }

                if (!promoteToForeground(title, body, color, tag)) {
                    stopAndSelf()
                    return START_NOT_STICKY
                }
                playAsset(
                    assetPath = assetPath,
                    title = title,
                    bodyText = body,
                    accentColor = color,
                    tag = tag,
                    suppressAlert = suppressAlert,
                    timeoutMs = timeoutMs,
                    audioUsage = audioUsage
                )
                return START_NOT_STICKY
            }
            ACTION_PLAY_REMINDER -> {
                val type = intent.getStringExtra(EXTRA_TYPE) ?: TYPE_SALAWAT
                val prayer = intent.getStringExtra(EXTRA_PRAYER)
                val suppressAlert = intent.getBooleanExtra(EXTRA_SUPPRESS_ALERT_NOTIFICATION, false)
                val isFriday = LocalDate.now().dayOfWeek == DayOfWeek.FRIDAY
                val title = resolveNotificationTitle(this, type, prayer, isFriday)
                val bodyText = resolveReminderText(this, type, prayer, isFriday)
                val accentColor = resolveColorFor(type, prayer)
                val timeoutMs = if (type == TYPE_TAWASHIH) TAWASHIH_TIMEOUT_MS else DEFAULT_TIMEOUT_MS
                val assetPath = resolveAssetPath(type, prayer, isFriday)

                if (!promoteToForeground(title, bodyText, accentColor, type)) {
                    stopAndSelf()
                    return START_NOT_STICKY
                }
                playAsset(
                    assetPath = assetPath,
                    title = title,
                    bodyText = bodyText,
                    accentColor = accentColor,
                    tag = type,
                    suppressAlert = suppressAlert,
                    timeoutMs = timeoutMs,
                    type = type,
                    prayer = prayer
                )
                return START_NOT_STICKY
            }
            else -> {
                stopSelf(startId)
                return START_NOT_STICKY
            }
        }
    }

    private fun promoteToForeground(
        title: String,
        body: String,
        accentColor: Int,
        tag: String,
        type: String? = null,
        prayer: String? = null
    ): Boolean {
        return try {
            val notification = buildNotification(title, body, accentColor, tag, type, prayer, ongoing = true)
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

    private fun playAsset(
        assetPath: String?,
        title: String,
        bodyText: String,
        accentColor: Int,
        tag: String,
        suppressAlert: Boolean,
        timeoutMs: Long,
        type: String? = null,
        prayer: String? = null,
        audioUsage: Int = AudioAttributes.USAGE_ALARM
    ) {
        if (!isActive.compareAndSet(false, true)) {
            Timber.d("ReminderAudioService already active; ignoring duplicate trigger (%s)", tag)
            return
        }

        val shortKind = SakinahAudioCoordinator.shortKindForTagOrType(type = type, tag = tag)
        val decision = audioCoordinator.requestStart(
            kind = AudioKind.SHORT_REMINDER,
            shortKind = shortKind,
            owner = SakinahAudioCoordinator.OWNER_REMINDER_SERVICE
        )
        if (decision == StartDecision.SUPPRESS) {
            Timber.i("ReminderAudioService suppressed (%s / %s) by SakinahAudioCoordinator", tag, shortKind)
            if (shortKind == ShortKind.PRE_PRAYER && !suppressAlert) {
                postAlertNotification(title, bodyText, accentColor, tag, type, prayer)
            }
            stopAndSelf()
            return
        }

        acquireWakeLock(timeoutMs.coerceAtLeast(WAKE_LOCK_TIMEOUT_MS))
        if (!suppressAlert) {
            postAlertNotification(title, bodyText, accentColor, tag, type, prayer)
        }

        // Skip audio playback if user is in an active phone/VoIP call
        if (AdhanAudioPolicy.isCallActive(this)) {
            Timber.d("Call active; skipping reminder audio playback (%s)", tag)
            stopAndSelf()
            return
        }

        timeoutJob?.cancel()
        timeoutJob = serviceScope.launch {
            delay(timeoutMs)
            Timber.d("ReminderAudioService safety timeout reached (%s); stopping", tag)
            stopAndSelf()
        }

        if (assetPath.isNullOrBlank()) {
            Timber.w("Reminder audio asset path empty for tag=%s — notification only", tag)
            stopAndSelf()
            return
        }

        playbackJob?.cancel()
        playbackJob = serviceScope.launch(Dispatchers.IO) {
            var player: MediaPlayer? = null
            try {
                val cachedFile = resolvePlayableReminderFile(this@ReminderAudioService, assetPath)
                if (cachedFile == null) {
                    Timber.w("Reminder audio file missing: %s — notification only", assetPath)
                    withContext(Dispatchers.Main.immediate) {
                        stopAndSelf()
                    }
                    return@launch
                }

                audioOutputRouter.normalizeAudioMode()
                val forceMedia = (audioUsage == AudioAttributes.USAGE_MEDIA)
                val hasHeadset = audioOutputRouter.hasHeadsetConnected()
                val audioAttributes = audioOutputRouter.buildAttributes(
                    contentType = AudioAttributes.CONTENT_TYPE_SPEECH,
                    forceMedia = forceMedia
                )
                activeSourceFile = cachedFile
                activeForceMedia = forceMedia
                activeHasHeadset = hasHeadset

                audioCoordinator.requestAudioFocus(
                    kind = AudioKind.SHORT_REMINDER,
                    owner = SakinahAudioCoordinator.OWNER_REMINDER_SERVICE,
                    usageOverride = audioAttributes.usage,
                    contentTypeOverride = AudioAttributes.CONTENT_TYPE_SPEECH,
                    listener = audioFocusListener
                )

                player = createConfiguredPlayer(
                    sourceFile = cachedFile,
                    assetPath = assetPath,
                    audioAttributes = audioAttributes
                )
                player.prepare()

                if (!isActive.get()) {
                    runCatching { player.release() }
                    return@launch
                }

                mediaPlayer = player
                if (audioAttributes.usage == AudioAttributes.USAGE_ALARM) {
                    volumeKeySync.start()
                } else {
                    volumeKeySync.stop()
                }
                registerAudioDeviceCallback(assetPath)
                player.start()
                player.setVolume(PLAYBACK_VOLUME, PLAYBACK_VOLUME)
                Timber.d(
                    "Reminder playback started: asset=%s cache=%s (%d bytes) duration=%d headset=%s usage=%d",
                    assetPath,
                    cachedFile.absolutePath,
                    cachedFile.length(),
                    player.duration,
                    hasHeadset,
                    audioAttributes.usage
                )
            } catch (err: Exception) {
                Timber.w(err, "Failed to play reminder audio %s", assetPath)
                runCatching { player?.release() }
                withContext(Dispatchers.Main.immediate) {
                    stopAndSelf()
                }
            }
        }
    }

    private fun resolvePlayableReminderFile(context: Context, assetPath: String): File? {
        if (assetPath == CANNON_ASSET_PATH) {
            com.logicart.sakinah.core.packs.PackStorage
                .packFile(context, com.logicart.sakinah.core.packs.PackIds.IFTAR_CANNON, assetPath)
                ?.let { packFile -> return packFile }
        }
        val fileName = assetPath.substringAfterLast('/')
        val cacheName = assetPath.replace('/', '_')
        val cacheDir = File(context.cacheDir, CACHE_SUBDIR)
        if (!cacheDir.exists() && !cacheDir.mkdirs()) {
            Timber.w("Unable to create reminder audio cache dir: %s", cacheDir.absolutePath)
        }
        val outFile = File(cacheDir, cacheName)
        if (outFile.exists() && outFile.length() > 0L) {
            return outFile
        }

        val assetDir = assetPath.substringBeforeLast('/', "")
        val bundled = runCatching { context.assets.list(assetDir) }.getOrNull().orEmpty()
        if (!bundled.contains(fileName)) {
            return null
        }

        return try {
            context.assets.open(assetPath).use { input ->
                FileOutputStream(outFile).use { output ->
                    val buffer = ByteArray(8 * 1024)
                    var read: Int
                    while (input.read(buffer).also { read = it } != -1) {
                        output.write(buffer, 0, read)
                    }
                    output.flush()
                }
            }
            if (outFile.length() > 0L) {
                outFile
            } else {
                runCatching { outFile.delete() }
                null
            }
        } catch (err: Exception) {
            Timber.w(err, "Unable to copy reminder asset %s to cache", assetPath)
            runCatching { if (outFile.exists()) outFile.delete() }
            null
        }
    }


    private fun postAlertNotification(
        title: String,
        body: String,
        accentColor: Int,
        tag: String,
        type: String?,
        prayer: String?
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }
        val alert = buildNotification(title, body, accentColor, tag, type, prayer, ongoing = false)
        runCatching {
            NotificationManagerCompat.from(this).notify(NOTIFICATION_ID_ALERT, alert)
        }.onFailure { err ->
            Timber.w(err, "Failed posting reminder alert notification")
        }
    }

    private fun buildNotification(
        title: String,
        body: String,
        accentColor: Int,
        tag: String,
        type: String?,
        prayer: String?,
        ongoing: Boolean
    ): Notification {
        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingOpen = PendingIntent.getActivity(
            this,
            CONTENT_REQUEST_CODE,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val stopPendingIntent = PendingIntent.getService(
            this,
            STOP_REQUEST_CODE,
            stopIntent(this),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val parsedPrayer = prayer?.let { runCatching { PrayerName.valueOf(it) }.getOrNull() }
        val largeIcon = when {
            type == TYPE_CANNON -> PrayerColors.renderBrandedLargeIcon(this, "ramadan_iftar", accentColor)
            type == TYPE_IMSAK -> PrayerColors.renderBrandedLargeIcon(this, "ramadan_imsak", accentColor)
            type == TYPE_IFTAR_DUA -> PrayerColors.renderBrandedLargeIcon(this, "ramadan_iftar_dua", accentColor)
            type == TYPE_TAWASHIH -> PrayerColors.renderBrandedLargeIcon(this, "ramadan_tawashih", accentColor)
            type == TYPE_TAKBEER -> PrayerColors.renderBrandedLargeIcon(this, "eid_takbeer", accentColor)
            type == TYPE_FAST -> PrayerColors.renderBrandedLargeIcon(this, "voluntary_fast", accentColor)
            parsedPrayer != null -> PrayerColors.renderPrayerLargeIcon(this, parsedPrayer)
            tag.contains("QIYAM", ignoreCase = true) || prayer == "QIYAM" ->
                PrayerColors.renderBrandedLargeIcon(this, "reminder_qiyam", accentColor)
            else -> PrayerColors.renderBrandedLargeIcon(this, "reminder_$tag", accentColor)
        }
        val builder = NotificationCompat.Builder(this, NotificationChannels.CHANNEL_AUDIO_REMINDERS)
            .setSmallIcon(R.drawable.ic_notification_sakinah)
            .setLargeIcon(largeIcon)
            .setColor(accentColor)
            .setColorized(true)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setOngoing(ongoing)
            .setAutoCancel(!ongoing)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setContentIntent(pendingOpen)
        if (ongoing) {
            builder.addAction(0, getString(R.string.adhan_stop_action), stopPendingIntent)
        }
        return builder.build()
    }

    private fun acquireWakeLock(timeoutMs: Long = WAKE_LOCK_TIMEOUT_MS) {
        val pm = getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return
        val lock = wakeLock ?: pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, WAKE_LOCK_TAG).apply {
            setReferenceCounted(false)
            wakeLock = this
        }
        runCatching {
            if (!lock.isHeld) lock.acquire(timeoutMs)
        }.onFailure { Timber.w(it, "Unable to acquire reminder wake lock") }
    }

    private fun createConfiguredPlayer(
        sourceFile: File,
        assetPath: String,
        audioAttributes: AudioAttributes
    ): MediaPlayer {
        return MediaPlayer().apply {
            setAudioAttributes(audioAttributes)
            isLooping = false
            setOnCompletionListener {
                Timber.d("Reminder audio playback completed: %s", assetPath)
                serviceScope.launch { stopAndSelf() }
            }
            setOnErrorListener { _, what, extra ->
                Timber.w(
                    "Reminder MediaPlayer error (what=%d, extra=%d) for %s",
                    what,
                    extra,
                    assetPath
                )
                serviceScope.launch { stopAndSelf() }
                true
            }
            setDataSource(sourceFile.absolutePath)
            audioOutputRouter.applyRouting(this)
        }
    }

    private fun registerAudioDeviceCallback(assetPath: String) {
        unregisterAudioDeviceCallback()
        audioDeviceCallback = audioOutputRouter.registerListener {
            val current = mediaPlayer ?: return@registerListener
            val nowHasHeadset = audioOutputRouter.hasHeadsetConnected()
            if (nowHasHeadset == activeHasHeadset) {
                audioOutputRouter.applyRouting(current)
                return@registerListener
            }
            val sourceFile = activeSourceFile ?: run {
                audioOutputRouter.applyRouting(current)
                return@registerListener
            }
            if (!isActive.get() || !rerouting.compareAndSet(false, true)) return@registerListener
            val savedPos = runCatching { current.currentPosition }.getOrDefault(0).coerceAtLeast(0)
            val forceMedia = activeForceMedia

            serviceScope.launch(Dispatchers.IO) {
                try {
                    audioOutputRouter.normalizeAudioMode()
                    val newHasHeadset = audioOutputRouter.hasHeadsetConnected()
                    val newAttrs = audioOutputRouter.buildAttributes(
                        contentType = AudioAttributes.CONTENT_TYPE_SPEECH,
                        forceMedia = forceMedia
                    )
                    activeHasHeadset = newHasHeadset

                    val old = mediaPlayer
                    mediaPlayer = null
                    if (old != null) {
                        runCatching { if (old.isPlaying) old.stop() }
                        runCatching { old.reset() }
                        runCatching { old.release() }
                    }
                    if (!isActive.get()) return@launch

                    audioCoordinator.requestAudioFocus(
                        kind = AudioKind.SHORT_REMINDER,
                        owner = SakinahAudioCoordinator.OWNER_REMINDER_SERVICE,
                        usageOverride = newAttrs.usage,
                        contentTypeOverride = AudioAttributes.CONTENT_TYPE_SPEECH,
                        listener = audioFocusListener
                    )
                    val newPlayer = createConfiguredPlayer(
                        sourceFile = sourceFile,
                        assetPath = assetPath,
                        audioAttributes = newAttrs
                    )
                    newPlayer.prepare()
                    if (!isActive.get()) {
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
                } catch (err: Exception) {
                    Timber.w(err, "ReminderAudioService route switch failed")
                } finally {
                    rerouting.set(false)
                }
            }
        }
    }

    private fun unregisterAudioDeviceCallback() {
        audioOutputRouter.unregisterListener(audioDeviceCallback)
        audioDeviceCallback = null
    }

    private fun releaseResources() {
        isActive.set(false)
        activeSourceFile = null
        linkedCancelNotificationId = -1
        timeoutJob?.cancel()
        timeoutJob = null
        playbackJob?.cancel()
        playbackJob = null

        unregisterAudioDeviceCallback()
        volumeKeySync.stop()

        val player = mediaPlayer
        mediaPlayer = null
        if (player != null) {
            runCatching { if (player.isPlaying) player.stop() }
            runCatching { player.reset() }
            runCatching { player.release() }
        }

        audioCoordinator.onFinished(
            kind = AudioKind.SHORT_REMINDER,
            owner = SakinahAudioCoordinator.OWNER_REMINDER_SERVICE
        )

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
        const val ACTION_PLAY_ASSET = "com.logicart.sakinah.action.PLAY_ASSET"
        const val ACTION_STOP = "com.logicart.sakinah.action.STOP_REMINDER"
        const val ACTION_PRE_PRAYER_STOP_REQUESTED =
            "com.logicart.sakinah.action.PRE_PRAYER_STOP_REQUESTED"

        const val EXTRA_TYPE = "extra_type"
        const val EXTRA_PRAYER = "extra_prayer"
        const val EXTRA_ASSET_PATH = "extra_asset_path"
        const val EXTRA_TITLE = "extra_title"
        const val EXTRA_BODY = "extra_body"
        const val EXTRA_COLOR = "extra_color"
        const val EXTRA_TAG = "extra_tag"
        const val EXTRA_TIMEOUT_MS = "extra_timeout_ms"
        const val EXTRA_AUDIO_USAGE = "extra_audio_usage"
        const val EXTRA_SUPPRESS_ALERT_NOTIFICATION = "extra_suppress_alert_notification"
        const val EXTRA_CANCEL_NOTIFICATION_ID = "extra_cancel_notification_id"
        const val EXTRA_NOTIFY_PRE_PRAYER_STOP = "extra_notify_pre_prayer_stop"

        const val TYPE_SALAWAT = "SALAWAT"
        const val TYPE_PREP = "PREP"
        const val TYPE_CANNON = "CANNON"
        const val TYPE_IMSAK = "IMSAK"
        const val TYPE_IFTAR_DUA = "IFTAR_DUA"
        const val TYPE_TAWASHIH = "TAWASHIH"
        const val TYPE_TAKBEER = "TAKBEER"
        const val TYPE_FAST = "FAST"

        const val NOTIFICATION_ID = 9201
        const val NOTIFICATION_ID_ALERT = 9202

        private const val REMINDERS_ASSET_DIR = "audio/reminders"
        private const val TAWASHIH_ASSET_DIR = "audio/ramadan_tawashih"
        private const val TAKBEER_ASSET_DIR = "audio/takbeer"
        private const val CANNON_ASSET_PATH = "audio/iftar_cannon.mp3"
        private const val CACHE_SUBDIR = "reminder_audio"
        private const val CONTENT_REQUEST_CODE = 9203
        private const val STOP_REQUEST_CODE = 9204
        private const val WAKE_LOCK_TAG = "sakinah:audio_reminder"
        private const val WAKE_LOCK_TIMEOUT_MS = 30_000L
        private const val DEFAULT_TIMEOUT_MS = 30_000L
        private const val TAWASHIH_TIMEOUT_MS = 180_000L
        const val PLAYBACK_VOLUME = 1f

        fun startIntent(
            context: Context,
            type: String,
            prayer: String? = null,
            suppressAlertNotification: Boolean = false
        ): Intent {
            return Intent(context, ReminderAudioService::class.java).apply {
                action = ACTION_PLAY_REMINDER
                putExtra(EXTRA_TYPE, type)
                putExtra(EXTRA_SUPPRESS_ALERT_NOTIFICATION, suppressAlertNotification)
                if (prayer != null) {
                    putExtra(EXTRA_PRAYER, prayer)
                }
            }
        }

        fun playAssetIntent(
            context: Context,
            assetPath: String,
            title: String,
            body: String,
            color: Int,
            tag: String,
            suppressAlertNotification: Boolean = false,
            timeoutMs: Long = DEFAULT_TIMEOUT_MS,
            audioUsage: Int = AudioAttributes.USAGE_ALARM,
            cancelNotificationId: Int = -1
        ): Intent {
            return Intent(context, ReminderAudioService::class.java).apply {
                action = ACTION_PLAY_ASSET
                putExtra(EXTRA_ASSET_PATH, assetPath)
                putExtra(EXTRA_TITLE, title)
                putExtra(EXTRA_BODY, body)
                putExtra(EXTRA_COLOR, color)
                putExtra(EXTRA_TAG, tag)
                putExtra(EXTRA_SUPPRESS_ALERT_NOTIFICATION, suppressAlertNotification)
                putExtra(EXTRA_TIMEOUT_MS, timeoutMs)
                putExtra(EXTRA_AUDIO_USAGE, audioUsage)
                if (cancelNotificationId > 0) {
                    putExtra(EXTRA_CANCEL_NOTIFICATION_ID, cancelNotificationId)
                }
            }
        }

        fun stopIntent(
            context: Context,
            cancelNotificationId: Int = -1,
            notifyPrePrayerStop: Boolean = false
        ): Intent {
            return Intent(context, ReminderAudioService::class.java).apply {
                action = ACTION_STOP
                if (cancelNotificationId > 0) {
                    putExtra(EXTRA_CANCEL_NOTIFICATION_ID, cancelNotificationId)
                }
                putExtra(EXTRA_NOTIFY_PRE_PRAYER_STOP, notifyPrePrayerStop)
            }
        }

        fun resolveColorFor(type: String, prayer: String?): Int {
            val parsedPrayer = prayer?.let { runCatching { PrayerName.valueOf(it) }.getOrNull() }
            return when {
                type == TYPE_CANNON || type == TYPE_IMSAK || type == TYPE_IFTAR_DUA ||
                    type == TYPE_TAWASHIH || type == TYPE_TAKBEER -> PrayerColors.argbForRamadan()
                type == TYPE_FAST -> PrayerColors.argbForDailyDhikr()
                type == TYPE_SALAWAT -> PrayerColors.argbForSalawat()
                prayer == "QIYAM" -> PrayerColors.argbForQiyam()
                parsedPrayer != null -> PrayerColors.argbFor(parsedPrayer)
                else -> PrayerColors.argbForSalawat()
            }
        }

        fun resolveAssetPath(
            type: String,
            prayer: String?,
            isFriday: Boolean = LocalDate.now().dayOfWeek == DayOfWeek.FRIDAY
        ): String? {
            if (type == TYPE_SALAWAT) {
                return "$REMINDERS_ASSET_DIR/salawat.mp3"
            }
            if (type == TYPE_CANNON) {
                return CANNON_ASSET_PATH
            }
            if (type == TYPE_IMSAK) {
                return "$REMINDERS_ASSET_DIR/prep_fajr.mp3"
            }
            if (type == TYPE_IFTAR_DUA) {
                return "$REMINDERS_ASSET_DIR/dua_iftar.mp3"
            }
            if (type == TYPE_TAWASHIH) {
                return when (prayer) {
                    "FAJR" -> "$TAWASHIH_ASSET_DIR/fajr.mp3"
                    "MAGHRIB" -> "$TAWASHIH_ASSET_DIR/maghrib.mp3"
                    else -> null
                }
            }
            if (type == TYPE_TAKBEER) {
                return when (prayer) {
                    "FITR" -> "$TAKBEER_ASSET_DIR/eid_fitr_takbeer.mp3"
                    "ADHA" -> "$TAKBEER_ASSET_DIR/eid_adha_takbeer.mp3"
                    else -> null
                }
            }
            if (type == TYPE_FAST) {
                return prayer?.takeIf { it.isNotBlank() }?.let { "$REMINDERS_ASSET_DIR/$it.mp3" }
            }
            if (type != TYPE_PREP) {
                return null
            }
            return when (prayer) {
                "FAJR" -> "$REMINDERS_ASSET_DIR/prep_fajr.mp3"
                "DHUHR" -> if (isFriday) {
                    "$REMINDERS_ASSET_DIR/prep_jumuah.mp3"
                } else {
                    "$REMINDERS_ASSET_DIR/prep_dhuhr.mp3"
                }
                "ASR" -> "$REMINDERS_ASSET_DIR/prep_asr.mp3"
                "MAGHRIB" -> "$REMINDERS_ASSET_DIR/prep_maghrib.mp3"
                "ISHA" -> "$REMINDERS_ASSET_DIR/prep_isha.mp3"
                "QIYAM" -> "$REMINDERS_ASSET_DIR/prep_qiyam.mp3"
                else -> null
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
                type == TYPE_CANNON -> context.getString(R.string.notif_ramadan_iftar_title)
                type == TYPE_IMSAK -> context.getString(R.string.notif_ramadan_imsak_title)
                type == TYPE_IFTAR_DUA -> context.getString(R.string.notif_ramadan_iftar_dua_title)
                type == TYPE_TAWASHIH -> context.getString(R.string.ramadan_tawashih_title)
                type == TYPE_TAKBEER -> context.getString(
                    if (prayer == "ADHA") R.string.notif_eid_adha_takbeer_title
                    else R.string.notif_eid_fitr_takbeer_title
                )
                type == TYPE_FAST -> context.getString(R.string.voluntary_fasting_title)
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
                return context.getString(R.string.reminder_salawat_text)
            }
            if (type == TYPE_CANNON) {
                return context.getString(R.string.notif_ramadan_iftar_body)
            }
            if (type == TYPE_IMSAK) {
                return context.getString(R.string.notif_ramadan_imsak_short)
            }
            if (type == TYPE_IFTAR_DUA) {
                return context.getString(R.string.notif_ramadan_iftar_dua_body)
            }
            if (type == TYPE_TAWASHIH) {
                return context.getString(
                    if (prayer == "FAJR") R.string.ramadan_tawashih_fajr
                    else R.string.ramadan_tawashih_maghrib
                )
            }
            if (type == TYPE_TAKBEER) {
                return context.getString(R.string.notif_eid_takbeer_body)
            }
            if (type == TYPE_FAST) {
                return context.getString(R.string.notif_voluntary_fast_title)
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
