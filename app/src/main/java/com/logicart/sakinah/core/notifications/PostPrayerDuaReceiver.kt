package com.logicart.sakinah.core.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.logicart.sakinah.core.audio.ShortAudioPlayer
import com.logicart.sakinah.core.audio.ShortKind
import com.logicart.sakinah.core.data.prefs.SettingsRepository
import com.logicart.sakinah.core.prayer.PrayerName
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import timber.log.Timber
import java.util.concurrent.atomic.AtomicBoolean
import javax.inject.Inject

@AndroidEntryPoint
class PostPrayerDuaReceiver : BroadcastReceiver() {

    @Inject
    lateinit var settingsRepository: SettingsRepository

    @Inject
    lateinit var prayerNotifier: PrayerNotifier

    @Inject
    lateinit var alarmScheduler: PrayerAlarmScheduler

    override fun onReceive(context: Context, intent: Intent) {
        val prayerNameStr = intent.getStringExtra(EXTRA_PRAYER_NAME) ?: return
        val prayer = runCatching { PrayerName.valueOf(prayerNameStr) }.getOrNull() ?: return

        val pendingResult = goAsync()
        val finished = AtomicBoolean(false)
        fun finishOnce() {
            if (finished.compareAndSet(false, true)) {
                runCatching { pendingResult.finish() }
            }
        }

        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            var asyncPlaybackStarted = false
            try {
                val config = settingsRepository.getPerPrayerSettings(prayer)
                if (config.duaAfterEnabled) {
                    if (settingsRepository.areNotificationsEnabled()) {
                        prayerNotifier.notifyPostPrayerDua(prayer)
                    }
                    alarmScheduler.rescheduleAll()
                    if (ShortAudioPlayer.hasAsset(context, DUA_ASSET_PATH)) {
                        val volume = settingsRepository.getAdhanVolume()
                        asyncPlaybackStarted = ShortAudioPlayer.playShortAudio(
                            context = context,
                            assetPath = DUA_ASSET_PATH,
                            volume = volume,
                            shortKind = ShortKind.POST_DUA,
                            onComplete = { finishOnce() }
                        )
                    }
                }
            } catch (err: Exception) {
                Timber.w(err, "Error handling PostPrayerDuaReceiver for %s", prayer)
            } finally {
                if (!asyncPlaybackStarted) {
                    finishOnce()
                }
            }
        }
    }

    companion object {
        const val EXTRA_PRAYER_NAME = "extra_prayer_name"
        const val DUA_ASSET_PATH = "audio/reminders/dua_after_prayer.mp3"
    }
}
