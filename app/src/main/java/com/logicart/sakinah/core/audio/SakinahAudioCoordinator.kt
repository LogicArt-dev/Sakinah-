package com.logicart.sakinah.core.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.core.content.ContextCompat
import com.logicart.sakinah.core.data.prefs.SettingsRepository
import com.logicart.sakinah.core.notifications.PrayerColors
import com.logicart.sakinah.core.notifications.PrayerNotifier
import com.logicart.sakinah.core.notifications.SalawatRandomScheduler
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import timber.log.Timber
import javax.inject.Inject
import javax.inject.Singleton

enum class AudioKind(val priority: Int) {
    SHORT_REMINDER(1),
    RUQYAH(2),
    ADHAN(3)
}

enum class ShortKind {
    SALAWAT,
    PRE_PRAYER,
    POST_DUA,
    IQAMAH,
    TAKBEER,
    OTHER
}

enum class StartDecision {
    START,
    SUPPRESS,
    PAUSE_CURRENT
}

@Singleton
class SakinahAudioCoordinator @Inject constructor(
    @ApplicationContext context: Context,
    private val settingsRepository: SettingsRepository,
    private val salawatRandomScheduler: SalawatRandomScheduler,
    private val prayerNotifier: PrayerNotifier
) {
    interface CoordinatorBridge {
        fun pauseRuqyah()
        fun resumeRuqyah()
        fun stopShorts()
        fun triggerSalawatNow()
    }

    private data class FocusHandle(
        val owner: String,
        val request: AudioFocusRequest?,
        val legacyListener: AudioManager.OnAudioFocusChangeListener?
    )

    private val appContext: Context = context.applicationContext
    private var scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val lock = Any()

    private var customBridge: CoordinatorBridge? = null
    private var salawatEligibilityOverride: (suspend () -> Boolean)? = null

    private val _activeKind = MutableStateFlow<AudioKind?>(null)
    val activeKind: StateFlow<AudioKind?> = _activeKind.asStateFlow()

    private val _activeShort = MutableStateFlow<ShortKind?>(null)
    val activeShort: StateFlow<ShortKind?> = _activeShort.asStateFlow()

    private val _isAdhanOrRuqyahActive = MutableStateFlow(false)
    val isAdhanOrRuqyahActive: StateFlow<Boolean> = _isAdhanOrRuqyahActive.asStateFlow()

    private var activeOwner: String? = null

    @Volatile
    private var pausedByAdhan: Boolean = false

    @Volatile
    private var deferredSalawat: Boolean = false

    private val focusHandles = mutableMapOf<AudioKind, FocusHandle>()

    val isPausedByAdhan: Boolean
        get() = pausedByAdhan

    val hasDeferredSalawat: Boolean
        get() = deferredSalawat

    init {
        activeInstance = this
    }

    private val defaultBridge = object : CoordinatorBridge {
        override fun pauseRuqyah() {
            if (RuqyahPlayerService.state.value.isPlaying) {
                runCatching {
                    appContext.startService(
                        RuqyahPlayerService.commandIntent(appContext, RuqyahPlayerService.ACTION_PAUSE)
                    )
                }.onFailure { err ->
                    Timber.w(err, "Failed pausing RuqyahPlayerService on Adhan preemption")
                }
            }
        }

        override fun resumeRuqyah() {
            runCatching {
                ContextCompat.startForegroundService(
                    appContext,
                    RuqyahPlayerService.commandIntent(appContext, RuqyahPlayerService.ACTION_RESUME)
                )
            }.recoverCatching {
                appContext.startService(
                    RuqyahPlayerService.commandIntent(appContext, RuqyahPlayerService.ACTION_RESUME)
                )
            }.onFailure { err ->
                Timber.w(err, "Failed resuming RuqyahPlayerService after Adhan")
            }
        }

        override fun stopShorts() {
            ShortAudioPlayer.stopAll(appContext)
            runCatching {
                appContext.startService(ReminderAudioService.stopIntent(appContext))
            }.recoverCatching {
                appContext.stopService(android.content.Intent(appContext, ReminderAudioService::class.java))
            }
        }

        override fun triggerSalawatNow() {
            val assetPath = ReminderAudioService.resolveAssetPath(
                type = ReminderAudioService.TYPE_SALAWAT,
                prayer = null
            )
            val title = ReminderAudioService.resolveNotificationTitle(
                context = appContext,
                type = ReminderAudioService.TYPE_SALAWAT,
                prayer = null
            )
            val body = ReminderAudioService.resolveReminderText(
                context = appContext,
                type = ReminderAudioService.TYPE_SALAWAT,
                prayer = null
            )
            val color = PrayerColors.argbForSalawat()
            scope.launch {
                runCatching { settingsRepository.recordSalawatTrigger(System.currentTimeMillis()) }
            }
            if (assetPath != null) {
                try {
                    ContextCompat.startForegroundService(
                        appContext,
                        ReminderAudioService.playAssetIntent(
                            context = appContext,
                            assetPath = assetPath,
                            title = title,
                            body = body,
                            color = color,
                            tag = "salawat",
                            suppressAlertNotification = false
                        )
                    )
                } catch (err: Exception) {
                    Timber.w(err, "Foreground service blocked for deferred Salawat; posting notification")
                    prayerNotifier.notifySalawat()
                }
            } else {
                prayerNotifier.notifySalawat()
            }
        }
    }

    private fun bridge(): CoordinatorBridge = customBridge ?: defaultBridge

    internal constructor(
        context: Context,
        settingsRepository: SettingsRepository,
        salawatRandomScheduler: SalawatRandomScheduler,
        prayerNotifier: PrayerNotifier,
        bridge: CoordinatorBridge,
        salawatEligibilityCheck: (suspend () -> Boolean)? = null,
        dispatcher: CoroutineDispatcher? = null
    ) : this(context, settingsRepository, salawatRandomScheduler, prayerNotifier) {
        customBridge = bridge
        salawatEligibilityOverride = salawatEligibilityCheck
        if (dispatcher != null) {
            scope = CoroutineScope(SupervisorJob() + dispatcher)
        }
    }

    /**
     * Read-only guard for alarm receivers before calling startForegroundService.
     * If ADHAN/RUQYAH is active and incoming short is SALAWAT, marks deferredSalawat=true.
     */
    fun preCheckShortStart(shortKind: ShortKind): Boolean {
        synchronized(lock) {
            val current = _activeKind.value
            return when {
                current == AudioKind.ADHAN || current == AudioKind.RUQYAH -> {
                    if (shortKind == ShortKind.SALAWAT) {
                        deferredSalawat = true
                    }
                    Timber.i(
                        "Pre-check suppressed short reminder %s because %s is active (deferredSalawat=%s)",
                        shortKind,
                        current,
                        deferredSalawat
                    )
                    false
                }
                current == AudioKind.SHORT_REMINDER -> {
                    Timber.i(
                        "Pre-check suppressed short reminder %s because short %s is active",
                        shortKind,
                        _activeShort.value
                    )
                    false
                }
                else -> true
            }
        }
    }

    fun requestStart(
        kind: AudioKind,
        shortKind: ShortKind = ShortKind.OTHER,
        owner: String = kind.name
    ): StartDecision {
        var shouldPauseRuqyah = false
        var shouldStopShorts = false
        var suppressed = false

        val decision: StartDecision = synchronized(lock) {
            val current = _activeKind.value
            when (kind) {
                AudioKind.ADHAN -> {
                    val wasRuqyah = current == AudioKind.RUQYAH
                    val wasShort = current == AudioKind.SHORT_REMINDER
                    if (wasShort && _activeShort.value == ShortKind.SALAWAT) {
                        deferredSalawat = true
                    }
                    if (wasRuqyah) {
                        pausedByAdhan = true
                        shouldPauseRuqyah = true
                    }
                    if (wasShort) {
                        shouldStopShorts = true
                    }
                    _activeKind.value = AudioKind.ADHAN
                    _activeShort.value = null
                    _isAdhanOrRuqyahActive.value = true
                    activeOwner = owner
                    if (wasRuqyah) StartDecision.PAUSE_CURRENT else StartDecision.START
                }

                AudioKind.RUQYAH -> {
                    if (current == AudioKind.ADHAN) {
                        suppressed = true
                        StartDecision.SUPPRESS
                    } else {
                        val wasShort = current == AudioKind.SHORT_REMINDER
                        if (wasShort && _activeShort.value == ShortKind.SALAWAT) {
                            deferredSalawat = true
                        }
                        if (wasShort) {
                            shouldStopShorts = true
                        }
                        pausedByAdhan = false
                        _activeKind.value = AudioKind.RUQYAH
                        _activeShort.value = null
                        _isAdhanOrRuqyahActive.value = true
                        activeOwner = owner
                        StartDecision.START
                    }
                }

                AudioKind.SHORT_REMINDER -> {
                    when (current) {
                        AudioKind.ADHAN, AudioKind.RUQYAH -> {
                            if (shortKind == ShortKind.SALAWAT) {
                                deferredSalawat = true
                            }
                            suppressed = true
                            StartDecision.SUPPRESS
                        }
                        AudioKind.SHORT_REMINDER -> {
                            suppressed = true
                            StartDecision.SUPPRESS
                        }
                        null -> {
                            _activeKind.value = AudioKind.SHORT_REMINDER
                            _activeShort.value = shortKind
                            _isAdhanOrRuqyahActive.value = false
                            activeOwner = owner
                            StartDecision.START
                        }
                    }
                }
            }
        }

        if (suppressed) {
            Timber.i(
                "Audio request suppressed: incoming=%s/%s while active=%s (deferredSalawat=%s)",
                kind,
                shortKind,
                _activeKind.value,
                deferredSalawat
            )
            return decision
        }

        if (shouldPauseRuqyah) {
            Timber.i("Adhan preempting active Ruqyah -> pausing Ruqyah")
            bridge().pauseRuqyah()
        }
        if (shouldStopShorts) {
            Timber.i("%s preempting active short reminder -> stopping shorts", kind)
            bridge().stopShorts()
        }
        return decision
    }

    fun onRuqyahPaused(owner: String = OWNER_RUQYAH) {
        var triggerSalawat = false
        synchronized(lock) {
            if (pausedByAdhan && _activeKind.value == AudioKind.ADHAN) {
                Timber.d("Ruqyah paused due to active Adhan preemption (pausedByAdhan=true)")
                return
            }
            if (_activeKind.value == AudioKind.RUQYAH && (activeOwner == null || activeOwner == owner)) {
                _activeKind.value = null
                _activeShort.value = null
                _isAdhanOrRuqyahActive.value = false
                activeOwner = null
                if (deferredSalawat) {
                    deferredSalawat = false
                    triggerSalawat = true
                }
            }
        }
        abandonAudioFocus(AudioKind.RUQYAH, owner)
        if (triggerSalawat) {
            dispatchDeferredSalawat()
        }
    }

    fun clearPausedByAdhan() {
        synchronized(lock) {
            pausedByAdhan = false
        }
    }

    fun onFinished(
        kind: AudioKind,
        owner: String? = null,
        userStopped: Boolean = false
    ) {
        var resumeRuqyah = false
        var triggerSalawat = false
        var shouldAbandonFocus = true

        synchronized(lock) {
            if (kind == AudioKind.RUQYAH && userStopped) {
                pausedByAdhan = false
            }

            if (owner != null && _activeKind.value == kind && activeOwner != null && activeOwner != owner) {
                shouldAbandonFocus = false
                Timber.d(
                    "Ignoring onFinished(%s, owner=%s); current owner is %s",
                    kind,
                    owner,
                    activeOwner
                )
                return
            }

            if (_activeKind.value == kind) {
                _activeKind.value = null
                _activeShort.value = null
                _isAdhanOrRuqyahActive.value = false
                activeOwner = null

                when (kind) {
                    AudioKind.ADHAN -> {
                        if (pausedByAdhan) {
                            pausedByAdhan = false
                            resumeRuqyah = true
                        } else if (deferredSalawat) {
                            deferredSalawat = false
                            triggerSalawat = true
                        }
                    }
                    AudioKind.RUQYAH -> {
                        if (deferredSalawat) {
                            deferredSalawat = false
                            triggerSalawat = true
                        }
                    }
                    AudioKind.SHORT_REMINDER -> Unit
                }
            }
        }

        if (shouldAbandonFocus) {
            abandonAudioFocus(kind, owner)
        }

        if (resumeRuqyah) {
            Timber.i("Adhan finished -> resuming Ruqyah")
            bridge().resumeRuqyah()
        } else if (triggerSalawat) {
            Timber.i("High-priority audio finished -> evaluating deferred Salawat")
            dispatchDeferredSalawat()
        }
    }

    private fun dispatchDeferredSalawat() {
        val customCheck = salawatEligibilityOverride
        if (customCheck != null) {
            scope.launch {
                val eligible = runCatching { customCheck() }.getOrDefault(false)
                if (eligible && _activeKind.value == null) {
                    bridge().triggerSalawatNow()
                }
            }
            return
        }

        scope.launch {
            try {
                val enabled = settingsRepository.isSalawatRemindersEnabled()
                if (!enabled) {
                    Timber.d("Skipped deferred Salawat: Salawat reminders disabled")
                    return@launch
                }
                val inHours = salawatRandomScheduler.isWithinActiveHours()
                if (!inHours) {
                    Timber.d("Skipped deferred Salawat: outside active hours")
                    return@launch
                }
                if (AdhanAudioPolicy.isCallActive(appContext)) {
                    Timber.d("Skipped deferred Salawat: call active")
                    return@launch
                }
                if (_activeKind.value != null) {
                    Timber.d("Deferred Salawat re-queued because %s started", _activeKind.value)
                    deferredSalawat = true
                    return@launch
                }
                bridge().triggerSalawatNow()
            } catch (err: Exception) {
                Timber.w(err, "Failed dispatching deferred Salawat")
            }
        }
    }

    /**
     * Evaluate and fire deferred Salawat synchronously on a caller-provided scope in tests.
     */
    internal suspend fun evaluateDeferredSalawatNow(): Boolean {
        val check = salawatEligibilityOverride
        val eligible = if (check != null) {
            check()
        } else {
            settingsRepository.isSalawatRemindersEnabled() &&
                salawatRandomScheduler.isWithinActiveHours() &&
                !AdhanAudioPolicy.isCallActive(appContext)
        }
        if (!eligible || _activeKind.value != null) return false
        bridge().triggerSalawatNow()
        return true
    }

    fun requestAudioFocus(
        kind: AudioKind,
        owner: String = kind.name,
        usageOverride: Int? = null,
        contentTypeOverride: Int? = null,
        listener: AudioManager.OnAudioFocusChangeListener? = null
    ): Int {
        val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
            ?: return AudioManager.AUDIOFOCUS_REQUEST_FAILED
        val attributes = buildAudioAttributes(kind, usageOverride, contentTypeOverride)
        val effectiveListener = listener ?: AudioManager.OnAudioFocusChangeListener { }

        abandonAudioFocus(kind, owner = null)

        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val request = buildAudioFocusRequest(kind, attributes, effectiveListener)
            synchronized(lock) {
                focusHandles[kind] = FocusHandle(
                    owner = owner,
                    request = request,
                    legacyListener = null
                )
            }
            runCatching { audioManager.requestAudioFocus(request) }
                .getOrDefault(AudioManager.AUDIOFOCUS_REQUEST_FAILED)
        } else {
            val legacyStream = if (attributes.usage == AudioAttributes.USAGE_MEDIA) {
                AudioManager.STREAM_MUSIC
            } else {
                AudioManager.STREAM_ALARM
            }
            synchronized(lock) {
                focusHandles[kind] = FocusHandle(
                    owner = owner,
                    request = null,
                    legacyListener = effectiveListener
                )
            }
            @Suppress("DEPRECATION")
            runCatching {
                audioManager.requestAudioFocus(
                    effectiveListener,
                    legacyStream,
                    focusGainTypeFor(kind)
                )
            }.getOrDefault(AudioManager.AUDIOFOCUS_REQUEST_FAILED)
        }
    }

    fun abandonAudioFocus(kind: AudioKind, owner: String? = null) {
        val handle = synchronized(lock) {
            val current = focusHandles[kind] ?: return
            if (owner != null && current.owner != owner) {
                return
            }
            focusHandles.remove(kind)
            current
        }
        val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            handle.request?.let { req ->
                runCatching { audioManager.abandonAudioFocusRequest(req) }
            }
        } else {
            @Suppress("DEPRECATION")
            runCatching { audioManager.abandonAudioFocus(handle.legacyListener) }
        }
    }

    companion object {
        const val OWNER_ADHAN_SERVICE = "AdhanPlayerService"
        const val OWNER_VIDEO_ADHAN = "VideoAlarmActivity"
        const val OWNER_RUQYAH = "RuqyahPlayerService"
        const val OWNER_REMINDER_SERVICE = "ReminderAudioService"
        const val OWNER_SHORT_PLAYER = "ShortAudioPlayer"

        @Volatile
        private var activeInstance: SakinahAudioCoordinator? = null

        fun getIfInitialized(): SakinahAudioCoordinator? = activeInstance

        fun shortKindForTagOrType(type: String?, tag: String?): ShortKind {
            val normType = type.orEmpty().trim().uppercase()
            val normTag = tag.orEmpty().trim().lowercase()
            return when {
                normType == ReminderAudioService.TYPE_SALAWAT || normTag.contains("salawat") ->
                    ShortKind.SALAWAT
                normType == ReminderAudioService.TYPE_PREP || normTag.startsWith("prep") ->
                    ShortKind.PRE_PRAYER
                normType == ReminderAudioService.TYPE_TAKBEER || normTag.contains("takbeer") ->
                    ShortKind.TAKBEER
                normTag.contains("iqamah") -> ShortKind.IQAMAH
                normTag.contains("post_dua") -> ShortKind.POST_DUA
                else -> ShortKind.OTHER
            }
        }

        fun focusGainTypeFor(kind: AudioKind): Int = when (kind) {
            AudioKind.ADHAN -> AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_EXCLUSIVE
            AudioKind.RUQYAH, AudioKind.SHORT_REMINDER -> AudioManager.AUDIOFOCUS_GAIN_TRANSIENT
        }

        fun buildAudioAttributes(
            kind: AudioKind,
            usageOverride: Int? = null,
            contentTypeOverride: Int? = null
        ): AudioAttributes {
            val usage = usageOverride ?: when (kind) {
                AudioKind.ADHAN -> AudioAttributes.USAGE_ALARM
                AudioKind.RUQYAH -> AudioAttributes.USAGE_MEDIA
                AudioKind.SHORT_REMINDER -> AudioAttributes.USAGE_ALARM
            }
            val contentType = contentTypeOverride ?: when (kind) {
                AudioKind.ADHAN -> AudioAttributes.CONTENT_TYPE_MUSIC
                AudioKind.RUQYAH, AudioKind.SHORT_REMINDER -> AudioAttributes.CONTENT_TYPE_SPEECH
            }
            return AudioAttributes.Builder()
                .setUsage(usage)
                .setContentType(contentType)
                .build()
        }

        @RequiresApi(Build.VERSION_CODES.O)
        fun buildAudioFocusRequest(
            kind: AudioKind,
            attributes: AudioAttributes,
            listener: AudioManager.OnAudioFocusChangeListener
        ): AudioFocusRequest {
            return AudioFocusRequest.Builder(focusGainTypeFor(kind))
                .setAudioAttributes(attributes)
                .setWillPauseWhenDucked(false)
                .setAcceptsDelayedFocusGain(false)
                .setOnAudioFocusChangeListener(listener)
                .build()
        }
    }
}
