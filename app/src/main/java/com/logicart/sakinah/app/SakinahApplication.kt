package com.logicart.sakinah.app

import android.app.Application
import androidx.lifecycle.ProcessLifecycleOwner
import com.logicart.sakinah.BuildConfig
import com.logicart.sakinah.core.notifications.DailyDhikrScheduler
import com.logicart.sakinah.core.notifications.FocusModeScheduler
import com.logicart.sakinah.core.notifications.NotificationChannels
import com.logicart.sakinah.core.notifications.PrayerAlarmScheduler
import com.logicart.sakinah.core.quran.PageMetadataLoader
import com.logicart.sakinah.core.quran.TafseerLoader
import com.logicart.sakinah.core.security.SakinahAppLifecycleObserver
import com.logicart.sakinah.core.widget.NextPrayerWidgetProvider
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import timber.log.Timber
import javax.inject.Inject

@HiltAndroidApp
class SakinahApplication : Application() {

    @Inject
    lateinit var alarmScheduler: PrayerAlarmScheduler

    @Inject
    lateinit var focusModeScheduler: FocusModeScheduler

    @Inject
    lateinit var dailyDhikrScheduler: DailyDhikrScheduler

    @Inject
    lateinit var appLifecycleObserver: SakinahAppLifecycleObserver

    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        if (BuildConfig.DEBUG) {
            Timber.plant(Timber.DebugTree())
        }
        NotificationChannels.createAll(this)
        ProcessLifecycleOwner.get().lifecycle.addObserver(appLifecycleObserver)
        applicationScope.launch {
            runCatching {
                alarmScheduler.rescheduleAll()
            }.onFailure { err ->
                Timber.w(err, "Failed to reschedule prayer alarms on app launch")
            }
            runCatching {
                focusModeScheduler.rescheduleAll()
            }.onFailure { err ->
                Timber.w(err, "Failed to reschedule Focus Mode alarms on app launch")
            }
            runCatching {
                dailyDhikrScheduler.rescheduleAll()
            }.onFailure { err ->
                Timber.w(err, "Failed to reschedule Daily Dhikr alarm on app launch")
            }
            runCatching {
                NextPrayerWidgetProvider.requestUpdate(this@SakinahApplication)
            }.onFailure { err ->
                Timber.w(err, "Failed to refresh widget on app launch")
            }
            runCatching {
                TafseerLoader.ensureLoaded(this@SakinahApplication)
            }.onFailure { err ->
                Timber.w(err, "Failed to preload Tafseer on app launch")
            }
            runCatching {
                PageMetadataLoader.ensureLoaded(this@SakinahApplication)
            }.onFailure { err ->
                Timber.w(err, "Failed to preload Mushaf page metadata on app launch")
            }
        }
    }
}
