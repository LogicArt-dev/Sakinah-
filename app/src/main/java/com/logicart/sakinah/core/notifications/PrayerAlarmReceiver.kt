package com.logicart.sakinah.core.notifications

import android.app.ForegroundServiceStartNotAllowedException
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.content.ContextCompat
import com.logicart.sakinah.core.audio.AdhanPlayerService
import com.logicart.sakinah.core.data.prefs.SettingsRepository
import com.logicart.sakinah.core.prayer.PrayerName
import com.logicart.sakinah.core.widget.NextPrayerWidgetProvider
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import timber.log.Timber
import javax.inject.Inject

@AndroidEntryPoint
class PrayerAlarmReceiver : BroadcastReceiver() {

    @Inject
    lateinit var settingsRepository: SettingsRepository

    @Inject
    lateinit var prayerNotifier: PrayerNotifier

    @Inject
    lateinit var alarmScheduler: PrayerAlarmScheduler

    override fun onReceive(context: Context, intent: Intent) {
        val prayerNameStr = intent.getStringExtra(EXTRA_PRAYER_NAME) ?: return
        val prayer = runCatching { PrayerName.valueOf(prayerNameStr) }.getOrNull() ?: return
        val isPreAdhan = intent.getBooleanExtra(EXTRA_IS_PRE_ADHAN, false)
        val minutes = intent.getIntExtra(EXTRA_MINUTES, 0)

        Timber.d("PrayerAlarmReceiver fired: prayer=%s preAdhan=%s minutes=%d", prayer, isPreAdhan, minutes)

        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val notificationsEnabled = settingsRepository.areNotificationsEnabled()
                if (isPreAdhan) {
                    if (notificationsEnabled) {
                        prayerNotifier.notifyPreAdhan(prayer, minutes)
                    }
                } else {
                    val adhanAudioEnabled = settingsRepository.isAdhanAudioEnabled()
                    if (notificationsEnabled) {
                        prayerNotifier.notifyPrayer(prayer)
                    }
                    if (adhanAudioEnabled) {
                        try {
                            ContextCompat.startForegroundService(
                                context,
                                AdhanPlayerService.startIntent(context, previewMode = false)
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
                    alarmScheduler.rescheduleAll()
                    NextPrayerWidgetProvider.requestUpdate(context)
                }
            } catch (err: Exception) {
                Timber.w(err, "Failed handling prayer alarm for %s", prayer)
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val EXTRA_PRAYER_NAME = "extra_prayer_name"
        const val EXTRA_IS_PRE_ADHAN = "extra_is_pre_adhan"
        const val EXTRA_MINUTES = "extra_minutes"
    }
}
