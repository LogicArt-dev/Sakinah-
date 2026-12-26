package com.logicart.sakinah.feature.fasting

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.logicart.sakinah.core.data.prefs.SettingsRepository
import com.logicart.sakinah.core.data.prefs.VoluntaryFastType
import com.logicart.sakinah.core.data.prefs.VoluntaryFastingSettings
import com.logicart.sakinah.core.fasting.UpcomingFastDay
import com.logicart.sakinah.core.fasting.VoluntaryFastingEngine
import com.logicart.sakinah.core.notifications.VoluntaryFastingScheduler
import com.logicart.sakinah.core.utils.IslamicDateHelper
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

data class VoluntaryFastingUiState(
    val settings: VoluntaryFastingSettings = VoluntaryFastingSettings(),
    val hijriOffset: Int = 0,
    val isRamadanNow: Boolean = false,
    val upcomingFasts: List<UpcomingFastDay> = emptyList()
)

@HiltViewModel
class VoluntaryFastingViewModel @Inject constructor(
    private val settingsRepository: SettingsRepository,
    private val voluntaryFastingScheduler: VoluntaryFastingScheduler
) : ViewModel() {

    val uiState: StateFlow<VoluntaryFastingUiState> = combine(
        settingsRepository.voluntaryFastingSettings,
        settingsRepository.hijriDayOffset
    ) { settings, offset ->
        val today = LocalDate.now()
        val isRamadan = IslamicDateHelper.isRamadan(today, offset)
        val filterTypes = settings.enabledTypes.ifEmpty { VoluntaryFastType.entries.toSet() }
        val upcoming = VoluntaryFastingEngine.upcomingFastsInMonth(
            fromDate = today,
            hijriOffset = offset,
            filterTypes = filterTypes
        )
        VoluntaryFastingUiState(
            settings = settings,
            hijriOffset = offset,
            isRamadanNow = isRamadan,
            upcomingFasts = upcoming
        )
    }.stateIn(viewModelScope, SharingStarted.Eagerly, VoluntaryFastingUiState())

    fun setFastEnabled(type: VoluntaryFastType, enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setVoluntaryFastEnabled(type, enabled)
            voluntaryFastingScheduler.rescheduleAll()
        }
    }

    fun setReminderTime(hour: Int, minute: Int) {
        viewModelScope.launch {
            settingsRepository.setVoluntaryFastReminderTime(hour, minute)
            voluntaryFastingScheduler.rescheduleAll()
        }
    }
}
