package com.logicart.sakinah.core.audio

import android.content.Context
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.media.MediaPlayer
import android.os.Build
import android.os.Handler
import android.os.Looper
import timber.log.Timber

/**
 * Dynamically routes playback (Adhan / VideoAlarm) to a connected wired, USB,
 * or Bluetooth headset/speaker via [MediaPlayer.setPreferredDevice], and falls
 * back to default routing (`null` = speaker for ALARM usage) when disconnected.
 */
object AudioOutputRouter {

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

    /**
     * Returns the best currently connected output [AudioDeviceInfo] matching
     * [PREFERRED_DEVICE_TYPE_PRIORITY], or `null` when none are connected.
     */
    fun findPreferredOutputDevice(audioManager: AudioManager): AudioDeviceInfo? {
        val outputs = runCatching {
            audioManager.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
        }.getOrElse { err ->
            Timber.w(err, "AudioOutputRouter: failed to query output devices")
            return null
        }
        val selectedType = selectPreferredDeviceType(outputs.map { it.type }) ?: return null
        return outputs.firstOrNull { it.type == selectedType }
    }

    /**
     * Applies the preferred connected headset/Bluetooth device to [mediaPlayer],
     * or clears it (`null`) so audio routes to the default built-in speaker.
     *
     * @return the selected [AudioDeviceInfo], or `null` if using default speaker routing.
     */
    fun applyPreferredDevice(
        audioManager: AudioManager,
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
                "AudioOutputRouter: routing to device type=%d name=%s (applied=%b)",
                preferred.type,
                preferred.productName,
                ok
            )
        } else {
            Timber.i("AudioOutputRouter: no headset connected; using default speaker routing (applied=%b)", ok)
        }
        return preferred
    }

    /**
     * Registers an [AudioDeviceCallback] on the main looper to react to headset
     * plug/unplug and Bluetooth connect/disconnect events during playback.
     */
    fun registerCallback(
        context: Context,
        onDeviceChanged: () -> Unit
    ): AudioDeviceCallback? {
        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return null
        val callback = object : AudioDeviceCallback() {
            override fun onAudioDevicesAdded(addedDevices: Array<out AudioDeviceInfo>?) {
                if (!addedDevices.isNullOrEmpty()) {
                    onDeviceChanged()
                }
            }

            override fun onAudioDevicesRemoved(removedDevices: Array<out AudioDeviceInfo>?) {
                if (!removedDevices.isNullOrEmpty()) {
                    onDeviceChanged()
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

    /**
     * Safely unregisters a previously registered [AudioDeviceCallback].
     */
    fun unregisterCallback(context: Context, callback: AudioDeviceCallback?) {
        if (callback == null) return
        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
        runCatching {
            audioManager.unregisterAudioDeviceCallback(callback)
        }.onFailure { err ->
            Timber.w(err, "AudioOutputRouter: failed to unregister AudioDeviceCallback")
        }
    }
}
