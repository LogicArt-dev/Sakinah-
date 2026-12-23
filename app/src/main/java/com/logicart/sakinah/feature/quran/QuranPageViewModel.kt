package com.logicart.sakinah.feature.quran

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.logicart.sakinah.core.data.prefs.SettingsRepository
import com.logicart.sakinah.core.quran.QuranViewMode
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class QuranPageViewModel @Inject constructor(
    private val settingsRepository: SettingsRepository
) : ViewModel() {

    // Survives ViewModel clearing on back navigation so last page writes always complete
    private val persistenceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    val fontSize: StateFlow<Float> = settingsRepository.quranFontSize
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = SettingsRepository.DEFAULT_QURAN_FONT_SIZE
        )

    fun saveCurrentPage(page: Int) {
        if (page !in 1..604) return
        persistenceScope.launch {
            settingsRepository.setQuranLastPage(page)
        }
    }

    fun markPageModeActive(page: Int) {
        persistenceScope.launch {
            settingsRepository.setQuranViewMode(QuranViewMode.PAGE)
            if (page in 1..604) {
                settingsRepository.setQuranLastPage(page)
            }
        }
    }

    fun switchToAyahMode(surahNumber: Int, ayahNumber: Int) {
        persistenceScope.launch {
            settingsRepository.setQuranViewMode(QuranViewMode.AYAH)
            if (surahNumber in 1..114 && ayahNumber >= 1) {
                settingsRepository.setQuranLastPosition(surahNumber, ayahNumber)
            }
        }
    }
}
