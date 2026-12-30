package com.logicart.sakinah.core.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import timber.log.Timber
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.atomic.AtomicBoolean

object ShortAudioPlayer {

    const val PLAYBACK_VOLUME = 1f
    private const val CACHE_SUBDIR = "short_audio"
    private const val SAFETY_TIMEOUT_MS = 15_000L

    private val lock = Any()
    private val mainHandler = Handler(Looper.getMainLooper())
    private var activePlayer: MediaPlayer? = null
    private var activeFocusRequest: AudioFocusRequest? = null
    private var activeTimeoutRunnable: Runnable? = null
    private var activeCompletion: (() -> Unit)? = null

    fun hasAsset(context: Context, assetPath: String): Boolean {
        if (assetPath == "audio/iftar_cannon.mp3" &&
            com.logicart.sakinah.core.packs.PackStorage
                .packFile(context, com.logicart.sakinah.core.packs.PackIds.IFTAR_CANNON, assetPath) != null
        ) {
            return true
        }
        return runCatching {
            context.assets.open(assetPath).use { true }
        }.getOrDefault(false)
    }

    fun copyAssetToCache(context: Context, assetPath: String, cacheName: String): File? {
        if (assetPath == "audio/iftar_cannon.mp3") {
            com.logicart.sakinah.core.packs.PackStorage
                .packFile(context, com.logicart.sakinah.core.packs.PackIds.IFTAR_CANNON, assetPath)
                ?.let { packFile -> return packFile }
        }
        val safeName = cacheName.ifBlank { assetPath.substringAfterLast('/') }
        val cacheDir = File(context.cacheDir, CACHE_SUBDIR)
        if (!cacheDir.exists() && !cacheDir.mkdirs()) {
            Timber.w("Unable to create short audio cache directory: %s", cacheDir.absolutePath)
        }
        val outFile = File(cacheDir, safeName)
        if (outFile.exists() && outFile.length() > 0L) {
            return outFile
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
            Timber.w(err, "Unable to copy short audio asset %s to cache", assetPath)
            runCatching { if (outFile.exists()) outFile.delete() }
            null
        }
    }

    fun playShortAudio(
        context: Context,
        assetPath: String,
        volume: Float = PLAYBACK_VOLUME,
        usage: Int = AudioAttributes.USAGE_ALARM,
        contentType: Int = AudioAttributes.CONTENT_TYPE_SPEECH,
        shortKind: ShortKind = ShortKind.OTHER,
        onComplete: () -> Unit
    ): Boolean {
        val appContext = context.applicationContext
        val coordinator = SakinahAudioCoordinator.getIfInitialized()
        if (coordinator != null) {
            val decision = coordinator.requestStart(
                kind = AudioKind.SHORT_REMINDER,
                shortKind = shortKind,
                owner = SakinahAudioCoordinator.OWNER_SHORT_PLAYER
            )
            if (decision == StartDecision.SUPPRESS) {
                Timber.i("ShortAudioPlayer suppressed (%s / %s) by SakinahAudioCoordinator", assetPath, shortKind)
                return false
            }
        }
        val cacheName = assetPath.replace('/', '_')
        val cachedFile = copyAssetToCache(appContext, assetPath, cacheName) ?: run {
            coordinator?.onFinished(AudioKind.SHORT_REMINDER, SakinahAudioCoordinator.OWNER_SHORT_PLAYER)
            return false
        }

        val completedFlag = AtomicBoolean(false)
        var newPlayer: MediaPlayer? = null
        var focusRequest: AudioFocusRequest? = null

        fun finishSession() {
            if (!completedFlag.compareAndSet(false, true)) return
            synchronized(lock) {
                VolumeKeySync.getShared(appContext).stop()
                activeTimeoutRunnable?.let { mainHandler.removeCallbacks(it) }
                activeTimeoutRunnable = null
                val playerToRelease = activePlayer
                if (playerToRelease === newPlayer) {
                    activePlayer = null
                }
                val reqToAbandon = activeFocusRequest
                if (reqToAbandon === focusRequest) {
                    activeFocusRequest = null
                }
                activeCompletion = null
                releasePlayerSafely(playerToRelease)
                if (coordinator != null) {
                    coordinator.onFinished(AudioKind.SHORT_REMINDER, SakinahAudioCoordinator.OWNER_SHORT_PLAYER)
                } else {
                    abandonFocusSafely(appContext, reqToAbandon)
                }
            }
            runCatching { onComplete() }
        }

        synchronized(lock) {
            // Cleanly stop any prior short clip before starting the new one
            stopActiveLocked(appContext)
        }

        return try {
            AudioOutputRouter.normalizeAudioMode(appContext)
            val forceMedia = (usage == AudioAttributes.USAGE_MEDIA)
            val attrs = AudioOutputRouter.buildAttributes(
                context = appContext,
                contentType = contentType,
                forceMedia = forceMedia
            )
            val effectiveUsage = attrs.usage
            val focusListener = AudioManager.OnAudioFocusChangeListener { change ->
                if (change == AudioManager.AUDIOFOCUS_LOSS ||
                    change == AudioManager.AUDIOFOCUS_LOSS_TRANSIENT
                ) {
                    Timber.i("ShortAudioPlayer lost focus (%d); stopping politely", change)
                    finishSession()
                }
            }

            if (coordinator != null) {
                coordinator.requestAudioFocus(
                    kind = AudioKind.SHORT_REMINDER,
                    owner = SakinahAudioCoordinator.OWNER_SHORT_PLAYER,
                    usageOverride = effectiveUsage,
                    contentTypeOverride = contentType,
                    listener = focusListener
                )
            } else {
                focusRequest = requestTransientFocus(appContext, attrs, effectiveUsage, focusListener)
            }
            newPlayer = MediaPlayer().apply {
                setAudioAttributes(attrs)
                setWakeMode(appContext, PowerManager.PARTIAL_WAKE_LOCK)
                isLooping = false
                setOnCompletionListener {
                    Timber.d("ShortAudioPlayer completed: %s", assetPath)
                    finishSession()
                }
                setOnErrorListener { _, what, extra ->
                    Timber.w("ShortAudioPlayer error (what=%d, extra=%d) for %s", what, extra, assetPath)
                    finishSession()
                    true
                }
                setDataSource(cachedFile.absolutePath)
                AudioOutputRouter.applyRouting(appContext, this)
                prepare()
            }

            val timeoutRunnable = Runnable {
                Timber.d("ShortAudioPlayer safety timeout (15s) reached for %s", assetPath)
                finishSession()
            }

            synchronized(lock) {
                activePlayer = newPlayer
                activeFocusRequest = focusRequest
                activeTimeoutRunnable = timeoutRunnable
                activeCompletion = { finishSession() }
            }

            if (effectiveUsage == AudioAttributes.USAGE_ALARM) {
                VolumeKeySync.getShared(appContext).start()
            } else {
                VolumeKeySync.getShared(appContext).stop()
            }

            mainHandler.postDelayed(timeoutRunnable, SAFETY_TIMEOUT_MS)
            newPlayer.start()
            newPlayer.setVolume(PLAYBACK_VOLUME, PLAYBACK_VOLUME)
            Timber.d("ShortAudioPlayer started: %s (%d ms, usage=%d)", assetPath, newPlayer.duration, effectiveUsage)
            true
        } catch (err: Exception) {
            Timber.w(err, "ShortAudioPlayer failed for %s", assetPath)
            completedFlag.set(true)
            VolumeKeySync.getShared(appContext).stop()
            synchronized(lock) {
                activeTimeoutRunnable?.let { mainHandler.removeCallbacks(it) }
                activeTimeoutRunnable = null
                if (activePlayer === newPlayer) activePlayer = null
                if (activeFocusRequest === focusRequest) activeFocusRequest = null
                activeCompletion = null
            }
            releasePlayerSafely(newPlayer)
            if (coordinator != null) {
                coordinator.onFinished(AudioKind.SHORT_REMINDER, SakinahAudioCoordinator.OWNER_SHORT_PLAYER)
            } else {
                abandonFocusSafely(appContext, focusRequest)
            }
            false
        }
    }

    fun stopAll(context: Context) {
        synchronized(lock) {
            stopActiveLocked(context.applicationContext)
        }
    }

    private fun stopActiveLocked(appContext: Context) {
        VolumeKeySync.getShared(appContext).stop()
        activeTimeoutRunnable?.let { mainHandler.removeCallbacks(it) }
        activeTimeoutRunnable = null
        val prevCompletion = activeCompletion
        activeCompletion = null
        val prevPlayer = activePlayer
        activePlayer = null
        val prevFocus = activeFocusRequest
        activeFocusRequest = null
        releasePlayerSafely(prevPlayer)
        abandonFocusSafely(appContext, prevFocus)
        if (prevCompletion != null) {
            runCatching { prevCompletion.invoke() }
        }
    }

    private fun requestTransientFocus(
        context: Context,
        attrs: AudioAttributes,
        usage: Int = AudioAttributes.USAGE_ALARM,
        listener: AudioManager.OnAudioFocusChangeListener = AudioManager.OnAudioFocusChangeListener { }
    ): AudioFocusRequest? {
        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return null
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
                .setAudioAttributes(attrs)
                .setAcceptsDelayedFocusGain(false)
                .setOnAudioFocusChangeListener(listener)
                .build()
            runCatching { audioManager.requestAudioFocus(req) }
            req
        } else {
            val legacyStream = if (usage == AudioAttributes.USAGE_MEDIA) {
                AudioManager.STREAM_MUSIC
            } else {
                AudioManager.STREAM_ALARM
            }
            @Suppress("DEPRECATION")
            runCatching {
                audioManager.requestAudioFocus(
                    listener,
                    legacyStream,
                    AudioManager.AUDIOFOCUS_GAIN_TRANSIENT
                )
            }
            null
        }
    }

    private fun abandonFocusSafely(context: Context, request: AudioFocusRequest?) {
        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            if (request != null) {
                runCatching { audioManager.abandonAudioFocusRequest(request) }
            }
        } else {
            @Suppress("DEPRECATION")
            runCatching { audioManager.abandonAudioFocus(null) }
        }
    }

    private fun releasePlayerSafely(player: MediaPlayer?) {
        if (player == null) return
        runCatching { if (player.isPlaying) player.stop() }
        runCatching { player.reset() }
        runCatching { player.release() }
    }
}
