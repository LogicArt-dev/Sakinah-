package com.logicart.sakinah.feature.quran

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.logicart.sakinah.core.data.db.QuranBookmarkDao
import com.logicart.sakinah.core.data.prefs.QuranLastPosition
import com.logicart.sakinah.core.data.prefs.SettingsRepository
import com.logicart.sakinah.core.quran.QuranDataLoader
import com.logicart.sakinah.core.quran.QuranFontChoice
import com.logicart.sakinah.core.quran.QuranSurah
import com.logicart.sakinah.core.quran.QuranViewMode
import com.logicart.sakinah.core.quran.WordSpacing
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

sealed interface SurahListContentState {
    data object Loading : SurahListContentState
    data class Error(val message: String?) : SurahListContentState
    data class Success(val surahs: List<QuranSurah>) : SurahListContentState
}

data class SurahListUiState(
    val contentState: SurahListContentState = SurahListContentState.Loading,
    val lastPosition: QuranLastPosition? = null,
    val viewMode: QuranViewMode = QuranViewMode.AYAH,
    val lastPage: Int = 1
)

@HiltViewModel
class SurahListViewModel @Inject constructor(
    @ApplicationContext private val appContext: Context,
    private val settingsRepository: SettingsRepository,
    bookmarkDao: QuranBookmarkDao
) : ViewModel() {

    private val contentState = MutableStateFlow<SurahListContentState>(SurahListContentState.Loading)

    val uiState: StateFlow<SurahListUiState> = combine(
        contentState,
        settingsRepository.quranLastPosition,
        settingsRepository.quranViewMode,
        settingsRepository.quranLastPage
    ) { content, lastPos, viewMode, lastPage ->
        SurahListUiState(
            contentState = content,
            lastPosition = lastPos,
            viewMode = viewMode,
            lastPage = lastPage
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SurahListUiState()
    )

    val bookmarksCount: StateFlow<Int> = bookmarkDao.observeAll()
        .map { it.size }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = 0
        )

    val fontFamily: StateFlow<QuranFontChoice> = settingsRepository.quranFontFamily
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = QuranFontChoice.AMIRI
        )

    val wordSpacing: StateFlow<WordSpacing> = settingsRepository.quranWordSpacing
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = WordSpacing.NORMAL
        )

    init {
        loadSurahs()
    }

    fun loadSurahs() {
        contentState.value = SurahListContentState.Loading
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching { QuranDataLoader.loadAll(appContext) }
            }
            contentState.value = result.fold(
                onSuccess = { SurahListContentState.Success(it) },
                onFailure = { SurahListContentState.Error(it.message) }
            )
        }
    }

    fun setFontFamily(choice: QuranFontChoice) {
        viewModelScope.launch {
            settingsRepository.setQuranFontFamily(choice)
        }
    }

    fun setWordSpacing(spacing: WordSpacing) {
        viewModelScope.launch {
            settingsRepository.setQuranWordSpacing(spacing)
        }
    }
}
