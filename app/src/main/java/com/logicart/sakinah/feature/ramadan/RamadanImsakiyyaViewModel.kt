package com.logicart.sakinah.feature.ramadan

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.logicart.sakinah.core.data.prefs.SettingsRepository
import com.logicart.sakinah.core.location.CitiesLoader
import com.logicart.sakinah.core.prayer.PrayerEngine
import com.logicart.sakinah.core.utils.IslamicDateHelper
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import java.time.LocalDate
import java.time.LocalDateTime
import javax.inject.Inject

data class ImsakiyyaDayRow(
    val dayNumber: Int,
    val gregorianDate: LocalDate,
    val imsak: LocalDateTime,
    val fajr: LocalDateTime,
    val dhuhr: LocalDateTime,
    val asr: LocalDateTime,
    val maghrib: LocalDateTime,
    val isha: LocalDateTime,
    val isToday: Boolean
)

data class RamadanImsakiyyaUiState(
    val ramadanYear: Int = 1447,
    val locationName: String = "Cairo",
    val imsakMinutesBefore: Int = SettingsRepository.DEFAULT_RAMADAN_IMSAK_MINUTES,
    val days: List<ImsakiyyaDayRow> = emptyList(),
    val isLoading: Boolean = true
)

@HiltViewModel
class RamadanImsakiyyaViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    settingsRepository: SettingsRepository,
    private val prayerEngine: PrayerEngine
) : ViewModel() {

    val state: StateFlow<RamadanImsakiyyaUiState> = combine(
        settingsRepository.calculationMethod,
        settingsRepository.asrMadhab,
        settingsRepository.userLocation,
        settingsRepository.hijriDayOffset,
        settingsRepository.ramadanImsakMinutesBefore
    ) { method, madhab, loc, hijriOffset, imsakMinutes ->
        val lat = loc?.latitude ?: CAIRO_LAT
        val lng = loc?.longitude ?: CAIRO_LNG
        val isArabic = context.resources.configuration.locales[0]
            ?.language?.startsWith("ar", ignoreCase = true) == true
        val locName = CitiesLoader.formatDisplayLocation(context, loc, isArabic)
        val today = LocalDate.now()
        val ramadanYear = IslamicDateHelper.currentOrNextRamadanYear(today, hijriOffset)
        val ramadanDays = IslamicDateHelper.getRamadanDays(ramadanYear)

        val rows = ramadanDays.map { dayMeta ->
            val adjustedGregorian = dayMeta.gregorianDate.minusDays(hijriOffset.toLong())
            val times = prayerEngine.calculate(lat, lng, adjustedGregorian, method, madhab)
            ImsakiyyaDayRow(
                dayNumber = dayMeta.dayNumber,
                gregorianDate = adjustedGregorian,
                imsak = times.fajr.minusMinutes(imsakMinutes.toLong()),
                fajr = times.fajr,
                dhuhr = times.dhuhr,
                asr = times.asr,
                maghrib = times.maghrib,
                isha = times.isha,
                isToday = adjustedGregorian == today
            )
        }

        RamadanImsakiyyaUiState(
            ramadanYear = ramadanYear,
            locationName = locName,
            imsakMinutesBefore = imsakMinutes,
            days = rows,
            isLoading = false
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), RamadanImsakiyyaUiState())

    private companion object {
        const val CAIRO_LAT = 30.0444
        const val CAIRO_LNG = 31.2357
    }
}
