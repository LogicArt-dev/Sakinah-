package com.logicart.sakinah.core.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.media.MediaPlayer
import android.os.Build
import android.os.Handler
import android.os.Looper
import dagger.hilt.android.qualifiers.ApplicationContext
import timber.log.Timber
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Dynamically routes Sakinah playback exclusively to a connected headset/BT
 * audio device via `USAGE_MEDIA` + [MediaPlayer.setPreferredDevice], and falls
 * back to `USAGE_ALARM` on the built-in speaker when no headset is connected
 * (so speaker Adhan/alarms still pierce silent/DND priority mode without leaking
 * onto speaker when headphones are plugged in).
 */
@Singleton
class AudioOutputRouter @Inject constructor(
    @ApplicationContext context: Context
) {
    private val appContext: Context = context.applicationContext
    private val audioManager: AudioManager? =
        appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager

    fun currentHeadset(): AudioDeviceInfo? = findPreferredOutputDevice(audioManager)

    fun hasHeadsetConnected(): Boolean = currentHeadset() != null

    fun resolveUsage(
        requestedUsage: Int = AudioAttributes.USAGE_ALARM,
        forceMedia: Boolean = false
    ): Int = computeUsageForPlayback(
        hasHeadset = hasHeadsetConnected(),
        forceMedia = forceMedia,
        fallbackUsage = requestedUsage
    )

    fun buildAttributes(
        contentType: Int = AudioAttributes.CONTENT_TYPE_MUSIC,
        forceMedia: Boolean = false
    ): AudioAttributes = buildAttributesForPlayback(
        hasHeadset = hasHeadsetConnected(),
        contentType = contentType,
        forceMedia = forceMedia
    )

    /**
     * Resets lingering MODE_IN_COMMUNICATION / MODE_RINGTONE left by VoIP or
     * call apps so audio routes cleanly to the active media/alarm sink.
     * Never alters active [AudioManager.MODE_IN_CALL].
     */
    fun normalizeAudioMode() {
        normalizeAudioMode(audioManager)
    }

    /**
     * Applies the preferred connected headset/Bluetooth device to [player],
     * or clears it (`null`) so audio routes to the default built-in speaker.
     * Call BEFORE [MediaPlayer.prepare] (and on route updates while active).
     */
    fun applyRouting(player: MediaPlayer): AudioDeviceInfo? =
        applyRoutingToPlayer(audioManager, player)

    fun registerListener(onRouteChanged: () -> Unit): AudioDeviceCallback? =
        registerDeviceCallback(audioManager, onRouteChanged)

    fun unregisterListener(callback: AudioDeviceCallback?) {
        unregisterDeviceCallback(audioManager, callback)
    }

    companion object {
        /**
         * Ordered priority of preferred output device types when routing audio away
         * from the built-in speaker.
         */
        val PREFERRED_DEVICE_TYPE_PRIORITY: List<Int> = buildList {
            add(AudioDeviceInfo.TYPE_WIRED_HEADSET)
            add(AudioDeviceInfo.TYPE_WIRED_HEADPHONES)
            add(AudioDeviceInfo.TYPE_USB_HEADSET)
            add(AudioDeviceInfo.TYPE_BLUETOOTH_A2DP)
            add(AudioDeviceInfo.TYPE_BLUETOOTH_SCO)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                add(AudioDeviceInfo.TYPE_BLE_HEADSET)
                add(AudioDeviceInfo.TYPE_BLE_SPEAKER)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                add(AudioDeviceInfo.TYPE_HEARING_AID)
            }
        }

        /**
         * Pure selection function returning the highest-priority device type present
         * in [availableTypes], or `null` if no preferred headset/external device is connected.
         */
        fun selectPreferredDeviceType(
            availableTypes: List<Int>,
            priority: List<Int> = PREFERRED_DEVICE_TYPE_PRIORITY
        ): Int? {
            if (availableTypes.isEmpty()) return null
            val availableSet = availableTypes.toSet()
            return priority.firstOrNull { it in availableSet }
        }

        fun computeUsageForPlayback(
            hasHeadset: Boolean,
            forceMedia: Boolean = false,
            fallbackUsage: Int = AudioAttributes.USAGE_ALARM
        ): Int {
            return if (forceMedia || hasHeadset || fallbackUsage == AudioAttributes.USAGE_MEDIA) {
                AudioAttributes.USAGE_MEDIA
            } else {
                fallbackUsage
            }
        }

        fun buildAttributesForPlayback(
            hasHeadset: Boolean,
            contentType: Int = AudioAttributes.CONTENT_TYPE_MUSIC,
            forceMedia: Boolean = false
        ): AudioAttributes {
            val usage = computeUsageForPlayback(
                hasHeadset = hasHeadset,
                forceMedia = forceMedia
            )
            return AudioAttributes.Builder()
                .setUsage(usage)
                .setContentType(contentType)
                .build()
        }

        fun hasHeadsetConnected(context: Context): Boolean {
            val am = context.applicationContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
            return findPreferredOutputDevice(am) != null
        }

        fun buildAttributes(
            context: Context,
            contentType: Int = AudioAttributes.CONTENT_TYPE_MUSIC,
            forceMedia: Boolean = false
        ): AudioAttributes {
            return buildAttributesForPlayback(
                hasHeadset = hasHeadsetConnected(context),
                contentType = contentType,
                forceMedia = forceMedia
            )
        }

        fun normalizeAudioMode(context: Context) {
            val am = context.applicationContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
            normalizeAudioMode(am)
        }

        fun applyRouting(context: Context, player: MediaPlayer): AudioDeviceInfo? {
            val am = context.applicationContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
            return applyRoutingToPlayer(am, player)
        }

        private fun findPreferredOutputDevice(audioManager: AudioManager?): AudioDeviceInfo? {
            if (audioManager == null) return null
            val outputs = runCatching {
                audioManager.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
            }.getOrElse { err ->
                Timber.w(err, "AudioOutputRouter: failed to query output devices")
                return null
            }
            val selectedType = selectPreferredDeviceType(outputs.map { it.type }) ?: return null
            return outputs.firstOrNull { it.type == selectedType }
        }

        private fun normalizeAudioMode(audioManager: AudioManager?) {
            if (audioManager == null) return
            runCatching {
                val mode = audioManager.mode
                if (mode != AudioManager.MODE_IN_CALL && mode != AudioManager.MODE_NORMAL) {
                    Timber.i("AudioOutputRouter: normalizing audio mode %d -> MODE_NORMAL", mode)
                    audioManager.mode = AudioManager.MODE_NORMAL
                }
            }.onFailure { err ->
                Timber.w(err, "AudioOutputRouter: failed to normalize audio mode")
            }
        }

        private fun applyRoutingToPlayer(
            audioManager: AudioManager?,
            mediaPlayer: MediaPlayer
        ): AudioDeviceInfo? {
            val preferred = findPreferredOutputDevice(audioManager)
            val ok = runCatching {
                mediaPlayer.setPreferredDevice(preferred)
            }.onFailure { err ->
                Timber.w(err, "AudioOutputRouter: setPreferredDevice failed")
            }.getOrDefault(false)
            if (preferred != null) {
                Timber.i(
                    "AudioOutputRouter: exclusive headset routing to type=%d name=%s (applied=%b)",
                    preferred.type,
                    preferred.productName,
                    ok
                )
            } else {
                Timber.i("AudioOutputRouter: no headset connected; speaker routing active (cleared=%b)", ok)
            }
            return preferred
        }

        private fun registerDeviceCallback(
            audioManager: AudioManager?,
            onRouteChanged: () -> Unit
        ): AudioDeviceCallback? {
            if (audioManager == null) return null
            val callback = object : AudioDeviceCallback() {
                override fun onAudioDevicesAdded(addedDevices: Array<out AudioDeviceInfo>?) {
                    if (!addedDevices.isNullOrEmpty()) {
                        onRouteChanged()
                    }
                }

                override fun onAudioDevicesRemoved(removedDevices: Array<out AudioDeviceInfo>?) {
                    if (!removedDevices.isNullOrEmpty()) {
                        onRouteChanged()
                    }
                }
            }
            val registered = runCatching {
                audioManager.registerAudioDeviceCallback(callback, Handler(Looper.getMainLooper()))
                true
            }.onFailure { err ->
                Timber.w(err, "AudioOutputRouter: failed to register AudioDeviceCallback")
            }.getOrDefault(false)
            return if (registered) callback else null
        }

        private fun unregisterDeviceCallback(
            audioManager: AudioManager?,
            callback: AudioDeviceCallback?
        ) {
            if (audioManager == null || callback == null) return
            runCatching {
                audioManager.unregisterAudioDeviceCallback(callback)
            }.onFailure { err ->
                Timber.w(err, "AudioOutputRouter: failed to unregister AudioDeviceCallback")
            }
        }
    }
}
