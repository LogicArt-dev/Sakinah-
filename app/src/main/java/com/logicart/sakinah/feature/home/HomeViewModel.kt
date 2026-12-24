package com.logicart.sakinah.feature.home

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.logicart.sakinah.core.data.prefs.SettingsRepository
import com.logicart.sakinah.core.prayer.NextPrayerData
import com.logicart.sakinah.core.prayer.PrayerEngine
import com.logicart.sakinah.core.prayer.PrayerTimesData
import com.logicart.sakinah.core.quran.AyahOfDayLoader
import com.logicart.sakinah.core.quran.ResolvedAyahOfDay
import com.logicart.sakinah.core.utils.AllahName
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
import java.time.LocalDateTime
import javax.inject.Inject

@HiltViewModel
class HomeViewModel @Inject constructor(
    settingsRepository: SettingsRepository,
    private val prayerEngine: PrayerEngine,
    @ApplicationContext private val context: Context
) : ViewModel() {

    private val ticker = flow {
        while (true) {
            emit(LocalDateTime.now())
            delay(1000L)
        }
    }.distinctUntilChanged()

    data class UiState(
        val nextPrayer: NextPrayerData? = null,
        val times: PrayerTimesData? = null,
        val now: LocalDateTime = LocalDateTime.now(),
        val todayName: AllahName? = null,
        val todayAyah: ResolvedAyahOfDay? = null,
        val locationName: String = "",
        val isInitialLoading: Boolean = true
    )

    val state: StateFlow<UiState> = combine(
        settingsRepository.calculationMethod,
        settingsRepository.asrMadhab,
        settingsRepository.userLocation,
        ticker
    ) { method, madhab, loc, now ->
        val lat = loc?.latitude ?: CAIRO_LAT
        val lng = loc?.longitude ?: CAIRO_LNG
        val locName = loc?.name ?: "Cairo"
        val times = prayerEngine.calculate(lat, lng, now.toLocalDate(), method, madhab)
        val next = prayerEngine.nextPrayer(lat, lng, now, method, madhab)
        val todayName = NamesOfAllahLoader.todayName(context, now.dayOfYear)
        val todayAyah = getOrLoadTodayAyah(now.dayOfYear)
        UiState(
            nextPrayer = next,
            times = times,
            now = now,
            todayName = todayName,
            todayAyah = todayAyah,
            locationName = locName,
            isInitialLoading = false
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState())

    @Volatile
    private var cachedDayOfYear: Int = -1
    @Volatile
    private var cachedTodayAyah: ResolvedAyahOfDay? = null

    private fun getOrLoadTodayAyah(dayOfYear: Int): ResolvedAyahOfDay? {
        if (cachedDayOfYear == dayOfYear && cachedTodayAyah != null) {
            return cachedTodayAyah
        }
        val resolved = runCatching {
            AyahOfDayLoader.todayAyah(context, dayOfYear)?.let { meta ->
                AyahOfDayLoader.resolve(context, meta)
            }
        }.getOrNull()
        cachedDayOfYear = dayOfYear
        cachedTodayAyah = resolved
        return resolved
    }

    fun refreshLocation() {
        // Placeholder for future manual refresh; currently reads reactively from DataStore.
    }

    private companion object {
        const val CAIRO_LAT = 30.0444
        const val CAIRO_LNG = 31.2357
    }
}
