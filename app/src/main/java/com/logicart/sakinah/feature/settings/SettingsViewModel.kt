package com.logicart.sakinah.feature.settings

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.logicart.sakinah.core.data.prefs.PerPrayerSettings
import com.logicart.sakinah.core.data.prefs.PeriodicDhikrSettings
import com.logicart.sakinah.core.data.prefs.PeriodicDhikrStyle
import com.logicart.sakinah.core.data.prefs.SettingsRepository
import com.logicart.sakinah.core.data.prefs.UserLocation
import com.logicart.sakinah.core.design.ThemeMode
import com.logicart.sakinah.R
import com.logicart.sakinah.core.location.City
import com.logicart.sakinah.core.location.LocationProvider
import com.logicart.sakinah.core.notifications.DailyDhikrScheduler
import com.logicart.sakinah.core.notifications.DuhaReminderScheduler
import com.logicart.sakinah.core.notifications.EidTakbeerScheduler
import com.logicart.sakinah.core.notifications.FocusModeScheduler
import com.logicart.sakinah.core.notifications.FridayScheduler
import com.logicart.sakinah.core.notifications.OngoingPrayersNotifier
import com.logicart.sakinah.core.notifications.PeriodicDhikrNotifier
import com.logicart.sakinah.core.notifications.PeriodicDhikrScheduler
import com.logicart.sakinah.core.notifications.PrayerAlarmScheduler
import com.logicart.sakinah.core.notifications.PreparationReminderScheduler
import com.logicart.sakinah.core.notifications.RamadanScheduler
import com.logicart.sakinah.core.notifications.SalawatRandomScheduler
import com.logicart.sakinah.core.notifications.SukunDailyScheduler
import com.logicart.sakinah.core.notifications.VoluntaryFastingScheduler
import com.logicart.sakinah.core.packs.PackManager
import com.logicart.sakinah.core.packs.PackState
import com.logicart.sakinah.core.prayer.AsrMadhab
import com.logicart.sakinah.core.prayer.PrayerMethod
import com.logicart.sakinah.core.prayer.PrayerName
import com.logicart.sakinah.core.quran.DailyWirdUnit
import com.logicart.sakinah.core.quran.PageTurnDirection
import com.logicart.sakinah.core.quran.QuranReadingMode
import com.logicart.sakinah.core.quran.QuranReadingPreferences
import com.logicart.sakinah.core.security.AppLockState
import com.logicart.sakinah.core.security.BiometricAuthManager
import com.logicart.sakinah.core.utils.SakinahLocaleManager
import com.logicart.sakinah.core.widget.NextPrayerWidgetProvider
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    @ApplicationContext private val appContext: Context,
    private val settingsRepository: SettingsRepository,
    private val alarmScheduler: PrayerAlarmScheduler,
    private val focusModeScheduler: FocusModeScheduler,
    private val dailyDhikrScheduler: DailyDhikrScheduler,
    private val periodicDhikrScheduler: PeriodicDhikrScheduler,
    private val periodicDhikrNotifier: PeriodicDhikrNotifier,
    private val sukunDailyScheduler: SukunDailyScheduler,
    private val salawatRandomScheduler: SalawatRandomScheduler,
    private val preparationReminderScheduler: PreparationReminderScheduler,
    private val ramadanScheduler: RamadanScheduler,
    private val duhaReminderScheduler: DuhaReminderScheduler,
    private val fridayScheduler: FridayScheduler,
    private val eidTakbeerScheduler: EidTakbeerScheduler,
    private val voluntaryFastingScheduler: VoluntaryFastingScheduler,
    private val ongoingPrayersNotifier: OngoingPrayersNotifier,
    private val biometricAuthManager: BiometricAuthManager,
    private val appLockState: AppLockState,
    private val locationProvider: LocationProvider,
    private val packManager: PackManager
) : ViewModel() {

    val packStates: StateFlow<Map<String, PackState>> = packManager.states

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

    private val _isDetectingLocation = MutableStateFlow(false)
    val isDetectingLocation: StateFlow<Boolean> = _isDetectingLocation.asStateFlow()

    private val _locationErrorRes = MutableStateFlow<Int?>(null)
    val locationErrorRes: StateFlow<Int?> = _locationErrorRes.asStateFlow()

    private val _isApproximateLocation = MutableStateFlow(locationProvider.isApproximateOnly())
    val isApproximateLocation: StateFlow<Boolean> = _isApproximateLocation.asStateFlow()

    // Phase 26A Diagnostics (rendered in BuildConfig.DEBUG only)
    val lastPrepTriggerMs: StateFlow<Long> = settingsRepository.lastPrepTriggerMs
        .stateIn(viewModelScope, SharingStarted.Eagerly, 0L)
    val lastPrepPrayer: StateFlow<String> = settingsRepository.lastPrepPrayer
        .stateIn(viewModelScope, SharingStarted.Eagerly, "")
    val lastSalawatTriggerMs: StateFlow<Long> = settingsRepository.lastSalawatTriggerMs
        .stateIn(viewModelScope, SharingStarted.Eagerly, 0L)
    val lastAlarmError: StateFlow<String> = settingsRepository.lastAlarmError
        .stateIn(viewModelScope, SharingStarted.Eagerly, "")

    val biometricEnabled: StateFlow<Boolean> = settingsRepository.biometricEnabled
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    val notificationsEnabled: StateFlow<Boolean> = settingsRepository.notificationsEnabled
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    val allPerPrayerSettings: StateFlow<Map<PrayerName, PerPrayerSettings>> =
        settingsRepository.allPerPrayerSettingsFlow()
            .stateIn(
                viewModelScope,
                SharingStarted.Eagerly,
                PerPrayerSettings.CONFIGURABLE_PRAYERS.associateWith { PerPrayerSettings() }
            )

    val dailyDhikrEnabled: StateFlow<Boolean> = settingsRepository.dailyDhikrEnabled
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    val dailyDhikrHour: StateFlow<Int> = settingsRepository.dailyDhikrHour
        .stateIn(viewModelScope, SharingStarted.Eagerly, 8)

    val dailyDhikrMinute: StateFlow<Int> = settingsRepository.dailyDhikrMinute
        .stateIn(viewModelScope, SharingStarted.Eagerly, 0)

    val periodicDhikrSettings: StateFlow<PeriodicDhikrSettings> = settingsRepository.periodicDhikrSettings
        .stateIn(viewModelScope, SharingStarted.Eagerly, PeriodicDhikrSettings())

    val sukunDailyNotifEnabled: StateFlow<Boolean> = settingsRepository.sukunDailyNotifEnabled
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    val sukunDailyNotifHour: StateFlow<Int> = settingsRepository.sukunDailyNotifHour
        .stateIn(viewModelScope, SharingStarted.Eagerly, 9)

    val sukunDailyNotifMinute: StateFlow<Int> = settingsRepository.sukunDailyNotifMinute
        .stateIn(viewModelScope, SharingStarted.Eagerly, 0)

    // Salawat Interval Reminders
    val salawatRemindersEnabled: StateFlow<Boolean> = settingsRepository.salawatRemindersEnabled
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    val salawatIntervalMinutes: StateFlow<Int> = settingsRepository.salawatIntervalMinutes
        .stateIn(viewModelScope, SharingStarted.Eagerly, SettingsRepository.DEFAULT_SALAWAT_INTERVAL_MINUTES)

    val salawatStartMode: StateFlow<String> = settingsRepository.salawatStartMode
        .stateIn(viewModelScope, SharingStarted.Eagerly, SettingsRepository.DEFAULT_SALAWAT_START_MODE)

    val salawatStartHour: StateFlow<Int> = settingsRepository.salawatStartHour
        .stateIn(viewModelScope, SharingStarted.Eagerly, SettingsRepository.DEFAULT_SALAWAT_START_HOUR)

    val salawatEndHour: StateFlow<Int> = settingsRepository.salawatEndHour
        .stateIn(viewModelScope, SharingStarted.Eagerly, SettingsRepository.DEFAULT_SALAWAT_END_HOUR)

    // Qiyam Preparation Reminder
    val prepQiyamEnabled: StateFlow<Boolean> = settingsRepository.prepQiyamEnabled
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    val prepQiyamLeadMinutes: StateFlow<Int> = settingsRepository.prepQiyamLeadMinutes
        .stateIn(viewModelScope, SharingStarted.Eagerly, SettingsRepository.DEFAULT_PREP_QIYAM_LEAD_MINUTES)

    // Duha Reminder
    val duhaReminderEnabled: StateFlow<Boolean> = settingsRepository.duhaReminderEnabled
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    // Ongoing Prayer Times Notification
    val ongoingPrayersEnabled: StateFlow<Boolean> = settingsRepository.ongoingPrayersNotificationEnabled
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    // Quran Reading Settings
    val quranReadingPrefs: StateFlow<QuranReadingPreferences> = settingsRepository.quranReadingPreferences
        .stateIn(viewModelScope, SharingStarted.Eagerly, QuranReadingPreferences())

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            settingsRepository.setThemeMode(mode)
            ongoingPrayersNotifier.refreshOrCancel()
            NextPrayerWidgetProvider.requestUpdate(appContext)
        }
    }

    fun setMethod(method: PrayerMethod) {
        viewModelScope.launch {
            settingsRepository.setCalculationMethod(method)
            alarmScheduler.rescheduleAll()
            focusModeScheduler.rescheduleAll()
            preparationReminderScheduler.rescheduleAll()
            ramadanScheduler.rescheduleAll()
            duhaReminderScheduler.rescheduleAll()
            fridayScheduler.rescheduleAll()
            eidTakbeerScheduler.rescheduleAll()
            ongoingPrayersNotifier.refreshOrCancel()
            NextPrayerWidgetProvider.requestUpdate(appContext)
        }
    }

    fun setMadhab(madhab: AsrMadhab) {
        viewModelScope.launch {
            settingsRepository.setAsrMadhab(madhab)
            alarmScheduler.rescheduleAll()
            focusModeScheduler.rescheduleAll()
            preparationReminderScheduler.rescheduleAll()
            ramadanScheduler.rescheduleAll()
            duhaReminderScheduler.rescheduleAll()
            fridayScheduler.rescheduleAll()
            eidTakbeerScheduler.rescheduleAll()
            ongoingPrayersNotifier.refreshOrCancel()
            NextPrayerWidgetProvider.requestUpdate(appContext)
        }
    }

    fun setLanguage(lang: String) {
        viewModelScope.launch {
            settingsRepository.setLanguage(lang)
            SakinahLocaleManager.applyLanguage(lang)
            ongoingPrayersNotifier.refreshOrCancel()
            NextPrayerWidgetProvider.requestUpdate(appContext)
        }
    }

    fun setUserLocation(loc: UserLocation) {
        viewModelScope.launch {
            settingsRepository.setUserLocation(loc)
            alarmScheduler.rescheduleAll()
            focusModeScheduler.rescheduleAll()
            preparationReminderScheduler.rescheduleAll()
            ramadanScheduler.rescheduleAll()
            duhaReminderScheduler.rescheduleAll()
            fridayScheduler.rescheduleAll()
            eidTakbeerScheduler.rescheduleAll()
            ongoingPrayersNotifier.refreshOrCancel()
            NextPrayerWidgetProvider.requestUpdate(appContext)
        }
    }

    fun setCityLocation(city: City, isArabic: Boolean) {
        val cityName = if (isArabic) city.name_ar else city.name_en
        val countryName = if (isArabic) city.country_ar else city.country_en
        val separator = if (isArabic) "، " else ", "
        setUserLocation(UserLocation(city.lat, city.lng, "$cityName$separator$countryName"))
    }

    fun refreshLocationPrecisionState() {
        _isApproximateLocation.value = locationProvider.isApproximateOnly()
    }

    fun detectCurrentLocation(isArabic: Boolean, onComplete: (Boolean) -> Unit = {}) {
        if (_isDetectingLocation.value) return
        viewModelScope.launch {
            _isDetectingLocation.value = true
            _locationErrorRes.value = null
            _isApproximateLocation.value = locationProvider.isApproximateOnly()
            try {
                if (!locationProvider.hasPermission()) {
                    _locationErrorRes.value = R.string.settings_detect_location_failed
                    onComplete(false)
                    return@launch
                }
                val deviceLocation = locationProvider.getCurrentLocation()
                if (deviceLocation == null) {
                    _locationErrorRes.value = R.string.settings_detect_location_failed
                    onComplete(false)
                    return@launch
                }
                val resolved = locationProvider.buildUserLocation(deviceLocation, isArabic)
                settingsRepository.setUserLocation(resolved, deviceLocation.timestampMs)
                alarmScheduler.rescheduleAll()
                focusModeScheduler.rescheduleAll()
                preparationReminderScheduler.rescheduleAll()
                ramadanScheduler.rescheduleAll()
                duhaReminderScheduler.rescheduleAll()
                fridayScheduler.rescheduleAll()
                eidTakbeerScheduler.rescheduleAll()
                ongoingPrayersNotifier.refreshOrCancel()
                NextPrayerWidgetProvider.requestUpdate(appContext)
                onComplete(true)
            } catch (_: Exception) {
                _locationErrorRes.value = R.string.settings_detect_location_failed
                onComplete(false)
            } finally {
                _isDetectingLocation.value = false
            }
        }
    }

    fun clearLocationError() {
        _locationErrorRes.value = null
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
            ongoingPrayersNotifier.refreshOrCancel()
            NextPrayerWidgetProvider.requestUpdate(appContext)
        }
    }

    fun setOngoingPrayersEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setOngoingPrayersNotificationEnabled(enabled)
            ongoingPrayersNotifier.refreshOrCancel()
        }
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

    fun setPeriodicDhikrEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setPeriodicDhikrEnabled(enabled)
            periodicDhikrScheduler.rescheduleAll()
        }
    }

    fun setPeriodicDhikrIntervalMinutes(minutes: Int) {
        viewModelScope.launch {
            settingsRepository.setPeriodicDhikrIntervalMinutes(minutes)
            periodicDhikrScheduler.rescheduleAll()
        }
    }

    fun setPeriodicDhikrCategories(categories: Set<String>) {
        viewModelScope.launch {
            settingsRepository.setPeriodicDhikrCategories(categories)
        }
    }

    fun setPeriodicDhikrHours(startHour: Int, endHour: Int) {
        viewModelScope.launch {
            settingsRepository.setPeriodicDhikrHours(startHour, endHour)
            periodicDhikrScheduler.rescheduleAll()
        }
    }

    fun setPeriodicDhikrStyle(style: PeriodicDhikrStyle) {
        viewModelScope.launch {
            settingsRepository.setPeriodicDhikrStyle(style)
        }
    }

    fun setPeriodicDhikrCountEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setPeriodicDhikrCountEnabled(enabled)
        }
    }

    fun testPeriodicDhikrNotification() {
        viewModelScope.launch {
            periodicDhikrNotifier.sendNextNotification(isImmediateTest = true)
        }
    }

    fun setSukunDailyNotifEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setSukunDailyNotifEnabled(enabled)
            sukunDailyScheduler.rescheduleAll()
        }
    }

    fun setSukunDailyNotifTime(hour: Int, minute: Int) {
        viewModelScope.launch {
            settingsRepository.setSukunDailyNotifTime(hour, minute)
            sukunDailyScheduler.rescheduleAll()
        }
    }

    // Salawat Interval Reminders controls
    fun setSalawatRemindersEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setSalawatRemindersEnabled(enabled)
            salawatRandomScheduler.rescheduleAll()
        }
    }

    fun setSalawatIntervalMinutes(minutes: Int) {
        viewModelScope.launch {
            settingsRepository.setSalawatIntervalMinutes(minutes)
            salawatRandomScheduler.rescheduleAll()
        }
    }

    fun setSalawatSchedule(mode: String, startHour: Int, endHour: Int) {
        viewModelScope.launch {
            settingsRepository.setSalawatSchedule(mode, startHour, endHour)
            salawatRandomScheduler.rescheduleAll()
        }
    }

    // Qiyam Preparation Reminder controls
    fun setPrepQiyamEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setPrepQiyamEnabled(enabled)
            preparationReminderScheduler.rescheduleAll()
        }
    }

    fun setPrepQiyamLeadMinutes(minutes: Int) {
        viewModelScope.launch {
            settingsRepository.setPrepQiyamLeadMinutes(minutes)
            preparationReminderScheduler.rescheduleAll()
        }
    }

    // Duha Reminder control
    fun setDuhaReminderEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setDuhaReminderEnabled(enabled)
            duhaReminderScheduler.rescheduleAll()
        }
    }

    // Quran Reading Mode & Display Settings
    fun setQuranReadingMode(mode: QuranReadingMode) {
        viewModelScope.launch { settingsRepository.setQuranReadingMode(mode) }
    }

    fun setQuranPageTurnDirection(direction: PageTurnDirection) {
        viewModelScope.launch { settingsRepository.setQuranPageTurnDirection(direction) }
    }

    fun setQuranAllowRotation(allow: Boolean) {
        viewModelScope.launch { settingsRepository.setQuranAllowRotation(allow) }
    }

    fun setQuranAutoPageTurnEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setQuranAutoPageTurnEnabled(enabled) }
    }

    fun setQuranAutoPageTurnSeconds(seconds: Int) {
        viewModelScope.launch { settingsRepository.setQuranAutoPageTurnSeconds(seconds) }
    }

    fun setQuranKeepScreenOn(keepOn: Boolean) {
        viewModelScope.launch { settingsRepository.setQuranKeepScreenOn(keepOn) }
    }

    fun setQuranNightAutoAtNight(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setQuranNightAutoAtNight(enabled) }
    }

    fun setDailyWirdTarget(unit: DailyWirdUnit, target: Int) {
        viewModelScope.launch { settingsRepository.setDailyWirdTarget(unit, target) }
    }
}
