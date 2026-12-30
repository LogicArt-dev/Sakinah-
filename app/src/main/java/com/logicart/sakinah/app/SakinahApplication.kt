package com.logicart.sakinah.app

import android.app.Application
import androidx.lifecycle.ProcessLifecycleOwner
import com.logicart.sakinah.BuildConfig
import com.logicart.sakinah.core.data.prefs.SettingsRepository
import com.logicart.sakinah.core.location.LocationProvider
import com.logicart.sakinah.core.notifications.DailyDhikrScheduler
import com.logicart.sakinah.core.notifications.EidTakbeerScheduler
import com.logicart.sakinah.core.notifications.FocusModeHelper
import com.logicart.sakinah.core.notifications.FocusModeScheduler
import com.logicart.sakinah.core.notifications.FridayScheduler
import com.logicart.sakinah.core.notifications.NotificationChannels
import com.logicart.sakinah.core.notifications.OngoingPrayersNotifier
import com.logicart.sakinah.core.notifications.PeriodicDhikrScheduler
import com.logicart.sakinah.core.notifications.PrayerAlarmScheduler
import com.logicart.sakinah.core.notifications.PreparationReminderScheduler
import com.logicart.sakinah.core.notifications.RamadanScheduler
import com.logicart.sakinah.core.notifications.SalawatRandomScheduler
import com.logicart.sakinah.core.notifications.VoluntaryFastingScheduler
import com.logicart.sakinah.core.quran.PageMetadataLoader
import com.logicart.sakinah.core.quran.TafseerLoader
import com.logicart.sakinah.core.security.SakinahAppLifecycleObserver
import com.logicart.sakinah.core.widget.NextPrayerWidgetProvider
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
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
    lateinit var periodicDhikrScheduler: PeriodicDhikrScheduler

    @Inject
    lateinit var salawatRandomScheduler: SalawatRandomScheduler

    @Inject
    lateinit var preparationReminderScheduler: PreparationReminderScheduler

    @Inject
    lateinit var ramadanScheduler: RamadanScheduler

    @Inject
    lateinit var fridayScheduler: FridayScheduler

    @Inject
    lateinit var eidTakbeerScheduler: EidTakbeerScheduler

    @Inject
    lateinit var voluntaryFastingScheduler: VoluntaryFastingScheduler

    @Inject
    lateinit var ongoingPrayersNotifier: OngoingPrayersNotifier

    @Inject
    lateinit var appLifecycleObserver: SakinahAppLifecycleObserver

    @Inject
    lateinit var settingsRepository: SettingsRepository

    @Inject
    lateinit var locationProvider: LocationProvider

    @Inject
    lateinit var audioCoordinator: com.logicart.sakinah.core.audio.SakinahAudioCoordinator

    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        if (BuildConfig.DEBUG) {
            Timber.plant(Timber.DebugTree())
        }
        NotificationChannels.createAll(this)
        com.logicart.sakinah.core.packs.PackNotificationHelper.ensureChannel(this)
        ProcessLifecycleOwner.get().lifecycle.addObserver(appLifecycleObserver)
        applicationScope.launch {
            runCatching {
                settingsRepository.ensurePerPrayerMigrated()
            }.onFailure { err ->
                Timber.w(err, "Failed to migrate per-prayer settings on app launch")
            }
            runCatching {
                settingsRepository.ensureAutoOccasionPrefsMigrated()
            }.onFailure { err ->
                Timber.w(err, "Failed to migrate auto occasion preferences on app launch")
            }

            // Auto GPS refresh on app start if permission granted and missing or older than 24h
            runCatching {
                refreshLocationIfNeeded()
            }.onFailure { err ->
                Timber.w(err, "Failed auto GPS refresh on app launch")
            }

            runCatching {
                alarmScheduler.rescheduleAll()
            }.onFailure { err ->
                Timber.w(err, "Failed to reschedule prayer alarms on app launch")
            }
            runCatching {
                FocusModeHelper.enforceAutoRevertIfExpired(this@SakinahApplication, settingsRepository)
            }.onFailure { err ->
                Timber.w(err, "Failed expired DND auto-revert check on app launch")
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
                periodicDhikrScheduler.rescheduleAll()
            }.onFailure { err ->
                Timber.w(err, "Failed to reschedule Periodic Dhikr alarm on app launch")
            }
            runCatching {
                salawatRandomScheduler.rescheduleAll()
            }.onFailure { err ->
                Timber.w(err, "Failed to reschedule Salawat reminder on app launch")
            }
            runCatching {
                preparationReminderScheduler.rescheduleAll()
            }.onFailure { err ->
                Timber.w(err, "Failed to reschedule Preparation reminders on app launch")
            }
            runCatching {
                ramadanScheduler.rescheduleAll()
            }.onFailure { err ->
                Timber.w(err, "Failed to reschedule Ramadan alarms on app launch")
            }
            runCatching {
                fridayScheduler.rescheduleAll()
            }.onFailure { err ->
                Timber.w(err, "Failed to reschedule Friday alarms on app launch")
            }
            runCatching {
                eidTakbeerScheduler.rescheduleAll()
            }.onFailure { err ->
                Timber.w(err, "Failed to reschedule Eid Takbeer alarms on app launch")
            }
            runCatching {
                voluntaryFastingScheduler.rescheduleAll()
            }.onFailure { err ->
                Timber.w(err, "Failed to reschedule Voluntary Fasting alarms on app launch")
            }
            runCatching {
                ongoingPrayersNotifier.refreshOrCancel()
            }.onFailure { err ->
                Timber.w(err, "Failed to refresh ongoing prayers notification on app launch")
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

    private suspend fun refreshLocationIfNeeded() {
        if (!settingsRepository.onboardingCompleted.first()) return
        if (!locationProvider.hasPermission()) return
        val existing = settingsRepository.getCurrentLocation()
        val lastTimestamp = settingsRepository.getLastLocationTimestamp()
        val shouldRefresh = existing == null || LocationProvider.isLocationStale(lastTimestamp)
        if (!shouldRefresh) return

        val deviceLoc = locationProvider.getCurrentLocation() ?: return
        val isArabic = resources.configuration.locales[0]
            ?.language?.startsWith("ar", ignoreCase = true) == true
        val resolved = locationProvider.buildUserLocation(deviceLoc, isArabic)
        settingsRepository.setUserLocation(resolved, timestampMs = System.currentTimeMillis())
        Timber.d("Auto-refreshed GPS location on app start: %s", resolved.name)
    }
}
