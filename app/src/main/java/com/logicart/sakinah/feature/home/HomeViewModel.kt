package com.logicart.sakinah.feature.home

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.logicart.sakinah.core.data.prefs.SettingsRepository
import com.logicart.sakinah.core.location.CitiesLoader
import com.logicart.sakinah.core.location.LocationProvider
import com.logicart.sakinah.core.packs.PackCatalog
import com.logicart.sakinah.core.packs.PackManager
import com.logicart.sakinah.core.packs.PackState
import com.logicart.sakinah.core.widget.NextPrayerWidgetProvider
import kotlinx.coroutines.launch
import com.logicart.sakinah.core.occasions.Occasion
import com.logicart.sakinah.core.occasions.OccasionEngine
import com.logicart.sakinah.core.occasions.OccasionPrefs
import com.logicart.sakinah.core.occasions.OccasionState
import com.logicart.sakinah.core.prayer.NextPrayerData
import com.logicart.sakinah.core.prayer.PrayerEngine
import com.logicart.sakinah.core.prayer.PrayerTimesData
import com.logicart.sakinah.core.utils.AllahName
import com.logicart.sakinah.core.utils.IslamicDateHelper
import com.logicart.sakinah.core.utils.NamesOfAllahLoader
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import java.time.Duration
import java.time.LocalDateTime
import javax.inject.Inject

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val settingsRepository: SettingsRepository,
    private val prayerEngine: PrayerEngine,
    private val locationProvider: LocationProvider,
    private val packManager: PackManager,
    @ApplicationContext private val context: Context
) : ViewModel() {

    val packStates: StateFlow<Map<String, PackState>> = packManager.states

    val essentialTotalBytes: Long
        get() = PackCatalog.ESSENTIAL_IDS.sumOf { id ->
            packManager.resolveMeta(id)?.sizeBytes
                ?: PackCatalog.byId(id)?.defaultSizeBytes
                ?: 0L
        }

    val shouldShowWelcomeSheet: StateFlow<Boolean> = combine(
        settingsRepository.packWelcomeShown,
        packManager.states
    ) { shown, states ->
        !shown && PackCatalog.ESSENTIAL_IDS.any { id ->
            val st = states[id]
            st !is PackState.Installed && st !is PackState.Downloading && st !is PackState.Queued && st !is PackState.Verifying
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), false)

    private val ticker = flow {
        while (true) {
            emit(LocalDateTime.now())
            delay(1000L)
        }
    }.distinctUntilChanged()

    private data class HomePrefs(
        val hijriOffset: Int = 0,
        val showCalendarOnHome: Boolean = true,
        val ramadanAuto: Boolean = true,
        val ramadanManualForce: Boolean = false,
        val imsakMinutesBefore: Int = SettingsRepository.DEFAULT_RAMADAN_IMSAK_MINUTES,
        val occasionPrefs: OccasionPrefs = OccasionPrefs()
    )

    private val calendarRamadanFlow = combine(
        combine(
            settingsRepository.hijriDayOffset,
            settingsRepository.showCalendarOnHome,
            settingsRepository.ramadanModeAuto,
            settingsRepository.ramadanManualForce,
            settingsRepository.ramadanImsakMinutesBefore
        ) { offset, showCal, auto, manual, imsakMins ->
            HomePrefs(
                hijriOffset = offset,
                showCalendarOnHome = showCal,
                ramadanAuto = auto,
                ramadanManualForce = manual,
                imsakMinutesBefore = imsakMins
            )
        },
        settingsRepository.occasionPrefs
    ) { base, occPrefs ->
        base.copy(occasionPrefs = occPrefs)
    }

    data class UiState(
        val nextPrayer: NextPrayerData? = null,
        val times: PrayerTimesData? = null,
        val now: LocalDateTime = LocalDateTime.now(),
        val todayName: AllahName? = null,
        val locationName: String = "",
        val hijriDayOffset: Int = 0,
        val hijriYear: Int = 1446,
        val showCalendarOnHome: Boolean = true,
        val occasionState: OccasionState = OccasionState(),
        val seasonalAnimationsEnabled: Boolean = true,
        val isRamadanActive: Boolean = false,
        val ramadanDayNumber: Int = 1,
        val isFastingNow: Boolean = false,
        val iftarTime: LocalDateTime? = null,
        val iftarRemaining: Duration? = null,
        val imsakTime: LocalDateTime? = null,
        val imsakRemaining: Duration? = null,
        val isInitialLoading: Boolean = true
    )

    val state: StateFlow<UiState> = combine(
        settingsRepository.calculationMethod,
        settingsRepository.asrMadhab,
        settingsRepository.userLocation,
        calendarRamadanFlow,
        ticker
    ) { method, madhab, loc, prefs, now ->
        val lat = loc?.latitude ?: CAIRO_LAT
        val lng = loc?.longitude ?: CAIRO_LNG
        val isArabic = context.resources.configuration.locales[0]
            ?.language?.startsWith("ar", ignoreCase = true) == true
        val locName = CitiesLoader.formatDisplayLocation(context, loc, isArabic)
        val today = now.toLocalDate()
        val times = prayerEngine.calculate(lat, lng, today, method, madhab)
        val next = prayerEngine.nextPrayer(lat, lng, now, method, madhab)
        val todayName = NamesOfAllahLoader.todayName(context, now.dayOfYear)

        val hijriOffset = 0
        val hijriYear = IslamicDateHelper.hijriYear(today, hijriOffset)
        val occasionState = OccasionEngine.detect(
            date = today,
            hijriOffset = hijriOffset,
            prefs = OccasionPrefs(),
            manualRamadanForce = false
        )
        val isEid = occasionState.primaryOccasion == Occasion.EID_FITR ||
            occasionState.primaryOccasion == Occasion.EID_ADHA

        val isRamadanActive = !isEid && IslamicDateHelper.isRamadan(today, hijriOffset)

        var ramadanDay = 1
        var isFastingNow = false
        var iftarTime: LocalDateTime? = null
        var iftarRemaining: Duration? = null
        var imsakTime: LocalDateTime? = null
        var imsakRemaining: Duration? = null

        if (isRamadanActive) {
            ramadanDay = IslamicDateHelper.hijriDayOfMonth(today, hijriOffset)
            val tomorrowTimes = prayerEngine.calculate(lat, lng, today.plusDays(1), method, madhab)
            val todayImsak = times.fajr.minusMinutes(prefs.imsakMinutesBefore.toLong())
            val tomorrowImsak = tomorrowTimes.fajr.minusMinutes(prefs.imsakMinutesBefore.toLong())
            val targetIftar = if (now.isBefore(times.maghrib)) times.maghrib else tomorrowTimes.maghrib
            val targetImsak = if (now.isBefore(todayImsak)) todayImsak else tomorrowImsak
            isFastingNow = !now.isBefore(times.fajr) && now.isBefore(times.maghrib)
            iftarTime = targetIftar
            iftarRemaining = Duration.between(now, targetIftar)
            imsakTime = targetImsak
            imsakRemaining = Duration.between(now, targetImsak)
        }

        UiState(
            nextPrayer = next,
            times = times,
            now = now,
            todayName = todayName,
            locationName = locName,
            hijriDayOffset = hijriOffset,
            hijriYear = hijriYear,
            showCalendarOnHome = true,
            occasionState = occasionState,
            seasonalAnimationsEnabled = true,
            isRamadanActive = isRamadanActive,
            ramadanDayNumber = ramadanDay,
            isFastingNow = isFastingNow,
            iftarTime = iftarTime,
            iftarRemaining = iftarRemaining,
            imsakTime = imsakTime,
            imsakRemaining = imsakRemaining,
            isInitialLoading = false
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState())

    fun refreshLocation() {
        viewModelScope.launch {
            if (!locationProvider.hasPermission()) return@launch
            val deviceLoc = locationProvider.getCurrentLocation() ?: return@launch
            val isArabic = context.resources.configuration.locales[0]
                ?.language?.startsWith("ar", ignoreCase = true) == true
            val resolved = locationProvider.buildUserLocation(deviceLoc, isArabic)
            settingsRepository.setUserLocation(resolved)
            NextPrayerWidgetProvider.requestUpdate(context)
        }
    }

    fun onWelcomeDownloadEssential() {
        viewModelScope.launch {
            settingsRepository.setPackWelcomeShown(true)
            val wifiOnly = settingsRepository.isPackWifiOnly()
            packManager.enqueueMissing(essentialOnly = true, wifiOnly = wifiOnly)
        }
    }

    fun onWelcomeLater() {
        viewModelScope.launch {
            settingsRepository.setPackWelcomeShown(true)
        }
    }

    private companion object {
        const val CAIRO_LAT = 30.0444
        const val CAIRO_LNG = 31.2357
    }
}
