package com.logicart.sakinah.core.audio

import android.content.Context
import android.database.ContentObserver
import android.media.AudioManager
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import dagger.hilt.android.qualifiers.ApplicationContext
import timber.log.Timber
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.roundToInt

/**
 * Mirrors hardware volume key adjustments (which OEMs like Oppo/ColorOS often route
 * to STREAM_MUSIC even while an alarm stream plays in background) onto
 * [AudioManager.STREAM_ALARM] while Adhan or alarm-stream reminders are active on speaker.
 *
 * Only acts when [AudioManager.STREAM_MUSIC] changes while active, so initial
 * alarm playback is never altered or muted before the user presses a volume button.
 */
@Singleton
class VolumeKeySync @Inject constructor(
    @ApplicationContext context: Context
) {
    private val appContext: Context = context.applicationContext
    private val audioManager: AudioManager? =
        appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager

    private val lock = Any()
    private var observer: ContentObserver? = null
    @Volatile
    private var lastObservedMediaVolume: Int = -1

    fun start() {
        synchronized(lock) {
            if (observer != null) return
            val am = audioManager ?: return
            lastObservedMediaVolume = runCatching {
                am.getStreamVolume(AudioManager.STREAM_MUSIC)
            }.getOrDefault(-1)

            val newObserver = object : ContentObserver(Handler(Looper.getMainLooper())) {
                override fun onChange(selfChange: Boolean) {
                    syncMediaToAlarm()
                }
            }
            val ok = runCatching {
                appContext.contentResolver.registerContentObserver(
                    Settings.System.CONTENT_URI,
                    true,
                    newObserver
                )
                true
            }.onFailure { err ->
                Timber.w(err, "VolumeKeySync: failed registering ContentObserver")
            }.getOrDefault(false)

            if (ok) {
                observer = newObserver
                Timber.d("VolumeKeySync started (baseline STREAM_MUSIC=%d)", lastObservedMediaVolume)
            }
        }
    }

    fun stop() {
        synchronized(lock) {
            val current = observer ?: return
            observer = null
            lastObservedMediaVolume = -1
            runCatching {
                appContext.contentResolver.unregisterContentObserver(current)
            }.onFailure { err ->
                Timber.w(err, "VolumeKeySync: failed unregistering ContentObserver")
            }
            Timber.d("VolumeKeySync stopped")
        }
    }

    fun isRunning(): Boolean = synchronized(lock) { observer != null }

    private fun syncMediaToAlarm() {
        val am = audioManager ?: return
        runCatching {
            val mediaVol = am.getStreamVolume(AudioManager.STREAM_MUSIC)
            if (mediaVol == lastObservedMediaVolume) return
            lastObservedMediaVolume = mediaVol

            val mediaMax = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
            val alarmMax = am.getStreamMaxVolume(AudioManager.STREAM_ALARM)
            val targetAlarm = computeTargetAlarmVolume(
                mediaVolume = mediaVol,
                mediaMax = mediaMax,
                alarmMax = alarmMax
            )
            val currentAlarm = am.getStreamVolume(AudioManager.STREAM_ALARM)
            if (targetAlarm != currentAlarm) {
                am.setStreamVolume(AudioManager.STREAM_ALARM, targetAlarm, 0)
                Timber.d(
                    "VolumeKeySync synced STREAM_MUSIC(%d/%d) -> STREAM_ALARM(%d/%d)",
                    mediaVol,
                    mediaMax,
                    targetAlarm,
                    alarmMax
                )
            }
        }.onFailure { err ->
            Timber.w(err, "VolumeKeySync: syncMediaToAlarm failed")
        }
    }

    companion object {
        @Volatile
        private var sharedFallback: VolumeKeySync? = null

        fun getShared(context: Context): VolumeKeySync {
            return sharedFallback ?: synchronized(this) {
                sharedFallback ?: VolumeKeySync(context.applicationContext).also {
                    sharedFallback = it
                }
            }
        }

        fun computeTargetAlarmVolume(
            mediaVolume: Int,
            mediaMax: Int,
            alarmMax: Int
        ): Int {
            if (mediaMax <= 0 || alarmMax <= 0) return 0
            val clampedMedia = mediaVolume.coerceIn(0, mediaMax)
            val ratio = clampedMedia.toFloat() / mediaMax.toFloat()
            return (ratio * alarmMax).roundToInt().coerceIn(0, alarmMax)
        }
    }
}
