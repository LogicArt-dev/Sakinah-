package com.logicart.sakinah.feature.settings

import android.content.Context
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.logicart.sakinah.core.audio.AdhanPlayerService
import com.logicart.sakinah.core.audio.ReminderAudioService
import com.logicart.sakinah.core.data.prefs.SalawatIntensity
import com.logicart.sakinah.core.data.prefs.SettingsRepository
import com.logicart.sakinah.core.data.prefs.UserLocation
import com.logicart.sakinah.core.design.ThemeMode
import com.logicart.sakinah.core.location.City
import com.logicart.sakinah.core.notifications.DailyDhikrNotifier
import com.logicart.sakinah.core.notifications.DailyDhikrScheduler
import com.logicart.sakinah.core.notifications.FocusModeHelper
import com.logicart.sakinah.core.notifications.FocusModeScheduler
import com.logicart.sakinah.core.notifications.PrayerAlarmScheduler
import com.logicart.sakinah.core.notifications.PreparationReminderScheduler
import com.logicart.sakinah.core.notifications.SalawatRandomScheduler
import com.logicart.sakinah.core.prayer.AsrMadhab
import com.logicart.sakinah.core.prayer.PrayerMethod
import com.logicart.sakinah.core.security.AppLockState
import com.logicart.sakinah.core.security.BiometricAuthManager
import com.logicart.sakinah.core.utils.SakinahLocaleManager
import com.logicart.sakinah.core.widget.NextPrayerWidgetProvider
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import timber.log.Timber
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    @ApplicationContext private val appContext: Context,
    private val settingsRepository: SettingsRepository,
    private val alarmScheduler: PrayerAlarmScheduler,
    private val focusModeScheduler: FocusModeScheduler,
    private val dailyDhikrScheduler: DailyDhikrScheduler,
    private val salawatRandomScheduler: SalawatRandomScheduler,
    private val preparationReminderScheduler: PreparationReminderScheduler,
    private val dailyDhikrNotifier: DailyDhikrNotifier,
    private val biometricAuthManager: BiometricAuthManager,
    private val appLockState: AppLockState
) : ViewModel() {

    val themeMode: StateFlow<ThemeMode> = settingsRepository.themeMode
        .stateIn(viewModelScope, SharingStarted.Eagerly, ThemeMode.ART)

    val calculationMethod: StateFlow<PrayerMethod> = settingsRepository.calculationMethod
        .stateIn(viewModelScope, SharingStarted.Eagerly, PrayerMethod.EGYPTIAN)

    val asrMadhab: StateFlow<AsrMadhab> = settingsRepository.asrMadhab
        .stateIn(viewModelScope, SharingStarted.Eagerly, AsrMadhab.SHAFI)

    val language: StateFlow<String> = settingsRepository.language
        .stateIn(viewModelScope, SharingStarted.Eagerly, "SYSTEM")

    val userLocation: StateFlow<UserLocation?> = settingsRepository.userLocation
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val biometricEnabled: StateFlow<Boolean> = settingsRepository.biometricEnabled
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    val notificationsEnabled: StateFlow<Boolean> = settingsRepository.notificationsEnabled
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    val preAdhanEnabled: StateFlow<Boolean> = settingsRepository.preAdhanEnabled
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    val preAdhanMinutes: StateFlow<Int> = settingsRepository.preAdhanMinutes
        .stateIn(viewModelScope, SharingStarted.Eagerly, 10)

    val adhanAudioEnabled: StateFlow<Boolean> = settingsRepository.adhanAudioEnabled
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    val adhanVolume: StateFlow<Float> = settingsRepository.adhanVolume
        .stateIn(viewModelScope, SharingStarted.Eagerly, SettingsRepository.DEFAULT_ADHAN_VOLUME)

    val focusModeEnabled: StateFlow<Boolean> = settingsRepository.focusModeEnabled
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    val focusModeDurationMinutes: StateFlow<Int> = settingsRepository.focusModeDurationMinutes
        .stateIn(viewModelScope, SharingStarted.Eagerly, 15)

    val dailyDhikrEnabled: StateFlow<Boolean> = settingsRepository.dailyDhikrEnabled
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    val dailyDhikrHour: StateFlow<Int> = settingsRepository.dailyDhikrHour
        .stateIn(viewModelScope, SharingStarted.Eagerly, 8)

    val dailyDhikrMinute: StateFlow<Int> = settingsRepository.dailyDhikrMinute
        .stateIn(viewModelScope, SharingStarted.Eagerly, 0)

    // Salawat Random Reminders
    val salawatRemindersEnabled: StateFlow<Boolean> = settingsRepository.salawatRemindersEnabled
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    val salawatIntensity: StateFlow<SalawatIntensity> = settingsRepository.salawatIntensity
        .stateIn(viewModelScope, SharingStarted.Eagerly, SalawatIntensity.MEDIUM)

    val salawatStartHour: StateFlow<Int> = settingsRepository.salawatStartHour
        .stateIn(viewModelScope, SharingStarted.Eagerly, SettingsRepository.DEFAULT_SALAWAT_START_HOUR)

    val salawatEndHour: StateFlow<Int> = settingsRepository.salawatEndHour
        .stateIn(viewModelScope, SharingStarted.Eagerly, SettingsRepository.DEFAULT_SALAWAT_END_HOUR)

    // Pre-Prayer Preparation Reminders
    val prepRemindersEnabled: StateFlow<Boolean> = settingsRepository.prepRemindersEnabled
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    val prepFajrEnabled: StateFlow<Boolean> = settingsRepository.prepFajrEnabled
        .stateIn(viewModelScope, SharingStarted.Eagerly, true)

    val prepDhuhrEnabled: StateFlow<Boolean> = settingsRepository.prepDhuhrEnabled
        .stateIn(viewModelScope, SharingStarted.Eagerly, true)

    val prepAsrEnabled: StateFlow<Boolean> = settingsRepository.prepAsrEnabled
        .stateIn(viewModelScope, SharingStarted.Eagerly, true)

    val prepMaghribEnabled: StateFlow<Boolean> = settingsRepository.prepMaghribEnabled
        .stateIn(viewModelScope, SharingStarted.Eagerly, true)

    val prepIshaEnabled: StateFlow<Boolean> = settingsRepository.prepIshaEnabled
        .stateIn(viewModelScope, SharingStarted.Eagerly, true)

    val prepQiyamEnabled: StateFlow<Boolean> = settingsRepository.prepQiyamEnabled
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    val prepLeadMinutes: StateFlow<Int> = settingsRepository.prepLeadMinutes
        .stateIn(viewModelScope, SharingStarted.Eagerly, SettingsRepository.DEFAULT_PREP_LEAD_MINUTES)

    val prepQiyamLeadMinutes: StateFlow<Int> = settingsRepository.prepQiyamLeadMinutes
        .stateIn(viewModelScope, SharingStarted.Eagerly, SettingsRepository.DEFAULT_PREP_QIYAM_LEAD_MINUTES)

    val reminderAudioEnabled: StateFlow<Boolean> = settingsRepository.reminderAudioEnabled
        .stateIn(viewModelScope, SharingStarted.Eagerly, true)

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            settingsRepository.setThemeMode(mode)
            NextPrayerWidgetProvider.requestUpdate(appContext)
        }
    }

    fun setMethod(method: PrayerMethod) {
        viewModelScope.launch {
            settingsRepository.setCalculationMethod(method)
            alarmScheduler.rescheduleAll()
            focusModeScheduler.rescheduleAll()
            preparationReminderScheduler.rescheduleAll()
            NextPrayerWidgetProvider.requestUpdate(appContext)
        }
    }

    fun setMadhab(madhab: AsrMadhab) {
        viewModelScope.launch {
            settingsRepository.setAsrMadhab(madhab)
            alarmScheduler.rescheduleAll()
            focusModeScheduler.rescheduleAll()
            preparationReminderScheduler.rescheduleAll()
            NextPrayerWidgetProvider.requestUpdate(appContext)
        }
    }

    fun setLanguage(lang: String) {
        viewModelScope.launch {
            settingsRepository.setLanguage(lang)
            SakinahLocaleManager.applyLanguage(lang)
            NextPrayerWidgetProvider.requestUpdate(appContext)
        }
    }

    fun setUserLocation(loc: UserLocation) {
        viewModelScope.launch {
            settingsRepository.setUserLocation(loc)
            alarmScheduler.rescheduleAll()
            focusModeScheduler.rescheduleAll()
            preparationReminderScheduler.rescheduleAll()
            NextPrayerWidgetProvider.requestUpdate(appContext)
        }
    }

    fun setCityLocation(city: City, isArabic: Boolean) {
        val name = if (isArabic) city.name_ar else city.name_en
        setUserLocation(UserLocation(city.lat, city.lng, name))
    }

    fun checkBiometricAvailability(): BiometricAuthManager.Availability =
        biometricAuthManager.checkAvailability()

    fun setBiometricEnabled(enabled: Boolean) {
        viewModelScope.launch {
            if (enabled) {
                appLockState.markUnlocked()
            }
            settingsRepository.setBiometricEnabled(enabled)
        }
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setNotificationsEnabled(enabled)
            alarmScheduler.rescheduleAll()
            NextPrayerWidgetProvider.requestUpdate(appContext)
        }
    }

    fun setPreAdhanEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setPreAdhanEnabled(enabled)
            alarmScheduler.rescheduleAll()
        }
    }

    fun setPreAdhanMinutes(minutes: Int) {
        viewModelScope.launch {
            settingsRepository.setPreAdhanMinutes(minutes)
            alarmScheduler.rescheduleAll()
        }
    }

    fun setAdhanAudioEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setAdhanAudioEnabled(enabled)
            alarmScheduler.rescheduleAll()
            NextPrayerWidgetProvider.requestUpdate(appContext)
        }
    }

    fun setAdhanVolume(volume: Float) {
        viewModelScope.launch {
            settingsRepository.setAdhanVolume(volume.coerceIn(0f, 1f))
        }
    }

    fun testAdhanSound(context: Context) {
        try {
            ContextCompat.startForegroundService(
                context,
                AdhanPlayerService.startIntent(context, previewMode = true)
            )
        } catch (err: Exception) {
            Timber.e(err, "Failed to start Adhan preview playback")
        }
    }

    fun testAdhanNow(context: Context) {
        try {
            ContextCompat.startForegroundService(
                context,
                AdhanPlayerService.startIntent(context, previewMode = false)
            )
        } catch (err: Exception) {
            Timber.e(err, "Failed to start full Adhan test playback")
        }
    }

    fun setFocusModeEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setFocusModeEnabled(enabled)
            focusModeScheduler.rescheduleAll()
        }
    }

    fun setFocusModeDuration(minutes: Int) {
        viewModelScope.launch {
            settingsRepository.setFocusModeDurationMinutes(minutes)
            focusModeScheduler.rescheduleAll()
        }
    }

    fun testFocusModeNow(): Boolean {
        if (!FocusModeHelper.hasPermission(appContext)) return false
        val activated = FocusModeHelper.activateDnd(appContext)
        if (!activated) return false
        viewModelScope.launch {
            delay(10_000L)
            FocusModeHelper.deactivateDnd(appContext)
        }
        return true
    }

    fun setDailyDhikrEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setDailyDhikrEnabled(enabled)
            dailyDhikrScheduler.rescheduleAll()
        }
    }

    fun setDailyDhikrTime(hour: Int, minute: Int) {
        viewModelScope.launch {
            settingsRepository.setDailyDhikrTime(hour, minute)
            dailyDhikrScheduler.rescheduleAll()
        }
    }

    fun testDailyDhikrNotification() {
        viewModelScope.launch {
            dailyDhikrNotifier.sendNotification()
        }
    }

    // Salawat Random Reminders controls
    fun setSalawatRemindersEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setSalawatRemindersEnabled(enabled)
            salawatRandomScheduler.rescheduleAll()
        }
    }

    fun setSalawatIntensity(intensity: SalawatIntensity) {
        viewModelScope.launch {
            settingsRepository.setSalawatIntensity(intensity)
            salawatRandomScheduler.rescheduleAll()
        }
    }

    fun setSalawatHours(startHour: Int, endHour: Int) {
        viewModelScope.launch {
            settingsRepository.setSalawatHours(startHour, endHour)
            salawatRandomScheduler.rescheduleAll()
        }
    }

    fun testSalawatReminder(context: Context) {
        try {
            ContextCompat.startForegroundService(
                context,
                ReminderAudioService.startIntent(context, type = ReminderAudioService.TYPE_SALAWAT)
            )
        } catch (err: Exception) {
            Timber.e(err, "Failed to start Salawat reminder test")
        }
    }

    // Pre-Prayer Preparation Reminders controls
    fun setPrepRemindersEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setPrepRemindersEnabled(enabled)
            preparationReminderScheduler.rescheduleAll()
        }
    }

    fun setPrepFajrEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setPrepFajrEnabled(enabled)
            preparationReminderScheduler.rescheduleAll()
        }
    }

    fun setPrepDhuhrEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setPrepDhuhrEnabled(enabled)
            preparationReminderScheduler.rescheduleAll()
        }
    }

    fun setPrepAsrEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setPrepAsrEnabled(enabled)
            preparationReminderScheduler.rescheduleAll()
        }
    }

    fun setPrepMaghribEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setPrepMaghribEnabled(enabled)
            preparationReminderScheduler.rescheduleAll()
        }
    }

    fun setPrepIshaEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setPrepIshaEnabled(enabled)
            preparationReminderScheduler.rescheduleAll()
        }
    }

    fun setPrepQiyamEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setPrepQiyamEnabled(enabled)
            preparationReminderScheduler.rescheduleAll()
        }
    }

    fun setPrepLeadMinutes(minutes: Int) {
        viewModelScope.launch {
            settingsRepository.setPrepLeadMinutes(minutes)
            preparationReminderScheduler.rescheduleAll()
        }
    }

    fun setPrepQiyamLeadMinutes(minutes: Int) {
        viewModelScope.launch {
            settingsRepository.setPrepQiyamLeadMinutes(minutes)
            preparationReminderScheduler.rescheduleAll()
        }
    }

    fun setReminderAudioEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setReminderAudioEnabled(enabled)
        }
    }

    fun testPrepReminder(context: Context, prayer: String = "FAJR") {
        try {
            ContextCompat.startForegroundService(
                context,
                ReminderAudioService.startIntent(
                    context,
                    type = ReminderAudioService.TYPE_PREP,
                    prayer = prayer
                )
            )
        } catch (err: Exception) {
            Timber.e(err, "Failed to start Preparation reminder test")
        }
    }
}
