package com.logicart.sakinah.feature.tasbih

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.logicart.sakinah.core.data.prefs.SettingsRepository
import com.logicart.sakinah.core.data.prefs.TasbihState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class TasbihViewModel @Inject constructor(
    private val settingsRepository: SettingsRepository
) : ViewModel() {

    val state: StateFlow<TasbihState> = settingsRepository.tasbihState.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = TasbihState()
    )

    fun incrementMain() {
        viewModelScope.launch {
            settingsRepository.incrementTasbihMain()
        }
    }

    fun resetMain() {
        viewModelScope.launch {
            settingsRepository.resetTasbihMain()
        }
    }

    fun setMainTarget(target: Int) {
        viewModelScope.launch {
            settingsRepository.setTasbihMainTarget(target)
        }
    }

    fun setMainText(text: String) {
        viewModelScope.launch {
            settingsRepository.setTasbihMainText(text)
        }
    }

    fun incrementSalawat() {
        viewModelScope.launch {
            settingsRepository.incrementTasbihSalawat()
        }
    }

    fun resetSalawat() {
        viewModelScope.launch {
            settingsRepository.resetTasbihSalawat()
        }
    }

    fun setSalawatTarget(target: Int) {
        viewModelScope.launch {
            settingsRepository.setTasbihSalawatTarget(target)
        }
    }
}
