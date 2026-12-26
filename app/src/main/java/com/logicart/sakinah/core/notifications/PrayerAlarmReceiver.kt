package com.logicart.sakinah.core.notifications

import android.app.ForegroundServiceStartNotAllowedException
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.content.ContextCompat
import com.logicart.sakinah.core.audio.AdhanPlayerService
import com.logicart.sakinah.core.audio.ReminderAudioService
import com.logicart.sakinah.core.audio.ShortAudioPlayer
import com.logicart.sakinah.core.data.prefs.SettingsRepository
import com.logicart.sakinah.core.prayer.PrayerName
import com.logicart.sakinah.core.utils.IslamicDateHelper
import com.logicart.sakinah.core.widget.NextPrayerWidgetProvider
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import timber.log.Timber
import java.util.concurrent.atomic.AtomicBoolean
import javax.inject.Inject

@AndroidEntryPoint
class PrayerAlarmReceiver : BroadcastReceiver() {

    @Inject
    lateinit var settingsRepository: SettingsRepository

    @Inject
    lateinit var prayerNotifier: PrayerNotifier

    @Inject
    lateinit var alarmScheduler: PrayerAlarmScheduler

    @Inject
    lateinit var ongoingPrayersNotifier: OngoingPrayersNotifier

    override fun onReceive(context: Context, intent: Intent) {
        val prayerNameStr = intent.getStringExtra(EXTRA_PRAYER_NAME) ?: return
        val prayer = runCatching { PrayerName.valueOf(prayerNameStr) }.getOrNull() ?: return
        val isPreAdhan = intent.getBooleanExtra(EXTRA_IS_PRE_ADHAN, false)
        val minutes = intent.getIntExtra(EXTRA_MINUTES, 0)
        val intentMuezzinId = intent.getStringExtra(EXTRA_MUEZZIN_ID)

        Timber.d(
            "PrayerAlarmReceiver fired: prayer=%s preAdhan=%s minutes=%d muezzin=%s",
            prayer,
            isPreAdhan,
            minutes,
            intentMuezzinId
        )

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
                val notificationsEnabled = settingsRepository.areNotificationsEnabled()
                val config = settingsRepository.getPerPrayerSettings(prayer)
                if (isPreAdhan) {
                    if (notificationsEnabled && config.preReminderEnabled) {
                        val effectiveMinutes = if (minutes > 0) minutes else config.preReminderMinutes
                        prayerNotifier.notifyPreAdhan(prayer, effectiveMinutes)
                        val assetPath = ReminderAudioService.resolveAssetPath(
                            type = ReminderAudioService.TYPE_PREP,
                            prayer = prayer.name,
                            isFriday = IslamicDateHelper.isFriday()
                        )
                        val volume = settingsRepository.getAdhanVolume()
                        if (assetPath != null) {
                            asyncPlaybackStarted = ShortAudioPlayer.playShortAudio(
                                context = context,
                                assetPath = assetPath,
                                volume = volume,
                                onComplete = { finishOnce() }
                            )
                        }
                    }
                } else {
                    val muezzinId = config.muezzinId.ifBlank { intentMuezzinId.orEmpty() }
                    val muezzin = com.logicart.sakinah.core.audio.MuezzinRegistry.byId(muezzinId)
                    val isCustomSource = config.source == com.logicart.sakinah.core.data.prefs.PerPrayerSettings.SOURCE_CUSTOM
                    val callActive = com.logicart.sakinah.core.audio.AdhanAudioPolicy.isCallActive(context)
                    if (config.adhanEnabled) {
                        startAdhanService(
                            context = context,
                            prayer = prayer,
                            muezzinId = muezzin.id,
                            source = config.source,
                            customFilePath = config.customFilePath,
                            customDisplayName = config.customDisplayName
                        )
                    }
                    if (notificationsEnabled && config.notificationEnabled) {
                        if (!callActive &&
                            config.adhanEnabled &&
                            !isCustomSource &&
                            com.logicart.sakinah.core.audio.MuezzinRegistry.hasVideo(context, muezzin)
                        ) {
                            prayerNotifier.notifyPrayerFullscreenVideo(prayer, muezzin.id)
                        } else {
                            prayerNotifier.notifyPrayer(prayer, muezzin.id)
                        }
                    }
                    alarmScheduler.rescheduleAll()
                    ongoingPrayersNotifier.refreshOrCancel()
                    NextPrayerWidgetProvider.requestUpdate(context)
                }
            } catch (err: Exception) {
                Timber.w(err, "Failed handling prayer alarm for %s", prayer)
            } finally {
                if (!asyncPlaybackStarted) {
                    finishOnce()
                }
            }
        }
    }

    private fun startAdhanService(
        context: Context,
        prayer: PrayerName,
        muezzinId: String,
        source: String,
        customFilePath: String?,
        customDisplayName: String?
    ) {
        try {
            ContextCompat.startForegroundService(
                context,
                AdhanPlayerService.startIntent(
                    context = context,
                    muezzinId = muezzinId,
                    previewMode = false,
                    prayerName = prayer.name,
                    source = source,
                    customFilePath = customFilePath,
                    customDisplayName = customDisplayName
                )
            )
        } catch (err: Exception) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                err is ForegroundServiceStartNotAllowedException
            ) {
                Timber.e(err, "Foreground service start blocked for Adhan (%s)", prayer)
            } else {
                Timber.e(err, "Failed to start AdhanPlayerService for %s", prayer)
            }
        }
    }

    companion object {
        const val EXTRA_PRAYER_NAME = "extra_prayer_name"
        const val EXTRA_IS_PRE_ADHAN = "extra_is_pre_adhan"
        const val EXTRA_MINUTES = "extra_minutes"
        const val EXTRA_MUEZZIN_ID = "extra_muezzin_id"
    }
}
