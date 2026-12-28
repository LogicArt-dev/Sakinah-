package com.logicart.sakinah.feature.knowledge

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.logicart.sakinah.core.data.prefs.SettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class JourneyViewModel @Inject constructor(
    private val settingsRepository: SettingsRepository
) : ViewModel() {

    val allProgress: StateFlow<Map<String, Set<Int>>> = settingsRepository
        .allJourneyProgressFlow()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyMap()
        )

    fun markDayComplete(journeyId: String, dayNumber: Int) {
        viewModelScope.launch {
            settingsRepository.markJourneyDayComplete(journeyId, dayNumber)
        }
    }

    fun resetProgress(journeyId: String) {
        viewModelScope.launch {
            settingsRepository.resetJourneyProgress(journeyId)
        }
    }
}
