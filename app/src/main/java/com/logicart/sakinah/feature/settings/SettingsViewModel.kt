package com.logicart.sakinah.feature.settings

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.logicart.sakinah.core.audio.QuranRandomClip
import com.logicart.sakinah.core.audio.QuranRandomRepository
import com.logicart.sakinah.core.data.prefs.PerPrayerSettings
import com.logicart.sakinah.core.data.prefs.QuranRandomSettings
import com.logicart.sakinah.core.data.prefs.SettingsRepository
import com.logicart.sakinah.core.data.prefs.UserLocation
import com.logicart.sakinah.core.design.ThemeMode
import com.logicart.sakinah.R
import com.logicart.sakinah.core.location.City
import com.logicart.sakinah.core.location.LocationProvider
import com.logicart.sakinah.core.notifications.DailyDhikrNotifier
import com.logicart.sakinah.core.notifications.DailyDhikrScheduler
import com.logicart.sakinah.core.notifications.DuhaReminderScheduler
import com.logicart.sakinah.core.notifications.EidTakbeerScheduler
import com.logicart.sakinah.core.notifications.FocusModeHelper
import com.logicart.sakinah.core.notifications.FocusModeScheduler
import com.logicart.sakinah.core.notifications.FridayScheduler
import com.logicart.sakinah.core.notifications.OngoingPrayersNotifier
import com.logicart.sakinah.core.notifications.PrayerAlarmScheduler
import com.logicart.sakinah.core.notifications.PreparationReminderScheduler
import com.logicart.sakinah.core.notifications.QuranRandomScheduler
import com.logicart.sakinah.core.notifications.RamadanScheduler
import com.logicart.sakinah.core.notifications.SalawatRandomScheduler
import com.logicart.sakinah.core.notifications.VoluntaryFastingScheduler
import com.logicart.sakinah.core.occasions.OccasionPrefs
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
import kotlinx.coroutines.delay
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
    private val salawatRandomScheduler: SalawatRandomScheduler,
    private val preparationReminderScheduler: PreparationReminderScheduler,
    private val ramadanScheduler: RamadanScheduler,
    private val duhaReminderScheduler: DuhaReminderScheduler,
    private val fridayScheduler: FridayScheduler,
    private val eidTakbeerScheduler: EidTakbeerScheduler,
    private val voluntaryFastingScheduler: VoluntaryFastingScheduler,
    private val quranRandomScheduler: QuranRandomScheduler,
    private val ongoingPrayersNotifier: OngoingPrayersNotifier,
    private val dailyDhikrNotifier: DailyDhikrNotifier,
    private val biometricAuthManager: BiometricAuthManager,
    private val appLockState: AppLockState,
    private val locationProvider: LocationProvider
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

    val adhanVolume: StateFlow<Float> = settingsRepository.adhanVolume
        .stateIn(viewModelScope, SharingStarted.Eagerly, SettingsRepository.DEFAULT_ADHAN_VOLUME)

    val allPerPrayerSettings: StateFlow<Map<PrayerName, PerPrayerSettings>> =
        settingsRepository.allPerPrayerSettingsFlow()
            .stateIn(
                viewModelScope,
                SharingStarted.Eagerly,
                PerPrayerSettings.CONFIGURABLE_PRAYERS.associateWith { PerPrayerSettings() }
            )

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

    // Salawat Interval Reminders
    val salawatRemindersEnabled: StateFlow<Boolean> = settingsRepository.salawatRemindersEnabled
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    val salawatIntervalMinutes: StateFlow<Int> = settingsRepository.salawatIntervalMinutes
        .stateIn(viewModelScope, SharingStarted.Eagerly, SettingsRepository.DEFAULT_SALAWAT_INTERVAL_MINUTES)

    val salawatStartHour: StateFlow<Int> = settingsRepository.salawatStartHour
        .stateIn(viewModelScope, SharingStarted.Eagerly, SettingsRepository.DEFAULT_SALAWAT_START_HOUR)

    val salawatEndHour: StateFlow<Int> = settingsRepository.salawatEndHour
        .stateIn(viewModelScope, SharingStarted.Eagerly, SettingsRepository.DEFAULT_SALAWAT_END_HOUR)

    // Qiyam Preparation Reminder
    val prepQiyamEnabled: StateFlow<Boolean> = settingsRepository.prepQiyamEnabled
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    val prepQiyamLeadMinutes: StateFlow<Int> = settingsRepository.prepQiyamLeadMinutes
        .stateIn(viewModelScope, SharingStarted.Eagerly, SettingsRepository.DEFAULT_PREP_QIYAM_LEAD_MINUTES)

    // Ramadan & Calendar status summary
    val isRamadanActiveNow: StateFlow<Boolean> = combine(
        settingsRepository.ramadanModeAuto,
        settingsRepository.ramadanManualForce,
        settingsRepository.hijriDayOffset
    ) { auto, manual, offset ->
        settingsRepository.isRamadanModeActive(auto = auto, manualForce = manual, hijriOffset = offset)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, false)

    // Seasonal Atmosphere
    val occasionPrefs: StateFlow<OccasionPrefs> = settingsRepository.occasionPrefs
        .stateIn(viewModelScope, SharingStarted.Eagerly, OccasionPrefs())

    // Duha Reminder
    val duhaReminderEnabled: StateFlow<Boolean> = settingsRepository.duhaReminderEnabled
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    // Ongoing Prayer Times Notification
    val ongoingPrayersEnabled: StateFlow<Boolean> = settingsRepository.ongoingPrayersNotificationEnabled
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    // Random Quran Audio Notifications
    val quranRandomSettings: StateFlow<QuranRandomSettings> = settingsRepository.quranRandomSettings
        .stateIn(viewModelScope, SharingStarted.Eagerly, QuranRandomSettings())

    val quranRandomClips: List<QuranRandomClip> = QuranRandomRepository.loadClips(appContext)
    val quranRandomFilterTags: List<String> = QuranRandomRepository.availableFilterTags(quranRandomClips)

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

    fun setAdhanVolume(volume: Float) {
        viewModelScope.launch {
            settingsRepository.setAdhanVolume(volume.coerceIn(0f, 1f))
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

    fun setSalawatHours(startHour: Int, endHour: Int) {
        viewModelScope.launch {
            settingsRepository.setSalawatHours(startHour, endHour)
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

    // Seasonal Atmosphere controls
    fun setSeasonalAtmosphereEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setSeasonalAtmosphereEnabled(enabled) }
    }

    fun setSeasonalAnimationsEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setSeasonalAnimationsEnabled(enabled) }
    }

    fun setSeasonalRamadanEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setSeasonalRamadanEnabled(enabled) }
    }

    fun setSeasonalEidFitrEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setSeasonalEidFitrEnabled(enabled) }
    }

    fun setSeasonalEidAdhaEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setSeasonalEidAdhaEnabled(enabled) }
    }

    fun setSeasonalOtherEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setSeasonalOtherEnabled(enabled) }
    }

    // Duha Reminder control
    fun setDuhaReminderEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setDuhaReminderEnabled(enabled)
            duhaReminderScheduler.rescheduleAll()
        }
    }

    // Random Quran Audio Notifications controls
    fun setQuranRandomEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setQuranRandomEnabled(enabled)
            quranRandomScheduler.rescheduleAll()
        }
    }

    fun setQuranRandomIntervalMinutes(minutes: Int) {
        viewModelScope.launch {
            settingsRepository.setQuranRandomIntervalMinutes(minutes)
            quranRandomScheduler.rescheduleAll()
        }
    }

    fun setQuranRandomHours(startHour: Int, endHour: Int) {
        viewModelScope.launch {
            settingsRepository.setQuranRandomHours(startHour, endHour)
            quranRandomScheduler.rescheduleAll()
        }
    }

    fun toggleQuranRandomFilter(tag: String) {
        viewModelScope.launch {
            val cur = quranRandomSettings.value.selectedFilters
            val next = if (tag in cur) cur - tag else cur + tag
            settingsRepository.setQuranRandomFilters(next)
            quranRandomScheduler.rescheduleAll()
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
