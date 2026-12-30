package com.logicart.sakinah.feature.quran

import android.content.Context
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.logicart.sakinah.core.data.db.QuranBookmarkDao
import com.logicart.sakinah.core.data.db.QuranBookmarkEntity
import com.logicart.sakinah.core.data.prefs.SettingsRepository
import com.logicart.sakinah.core.quran.DailyWirdUnit
import com.logicart.sakinah.core.quran.PageMetadataLoader
import com.logicart.sakinah.core.quran.PageTurnDirection
import com.logicart.sakinah.core.quran.QuranAyah
import com.logicart.sakinah.core.quran.QuranDataLoader
import com.logicart.sakinah.core.quran.QuranFontChoice
import com.logicart.sakinah.core.quran.QuranReadingMode
import com.logicart.sakinah.core.quran.QuranReadingPreferences
import com.logicart.sakinah.core.quran.QuranSurah
import com.logicart.sakinah.core.quran.QuranViewMode
import com.logicart.sakinah.core.quran.TafseerLoader
import com.logicart.sakinah.core.quran.TafseerSource
import com.logicart.sakinah.core.quran.WordSpacing
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

sealed interface SurahReadingContentState {
    data object Loading : SurahReadingContentState
    data object NotFound : SurahReadingContentState
    data class Error(val message: String?) : SurahReadingContentState
    data class Success(val surah: QuranSurah) : SurahReadingContentState
}

data class TafseerState(
    val surahNumber: Int? = null,
    val ayahNumber: Int? = null,
    val ayahText: String = "",
    val tafseerText: String = "",
    val source: TafseerSource = TafseerSource.MUYASSAR,
    val isLoading: Boolean = false,
    val hasTafseer: Boolean = false
)

@HiltViewModel
class SurahReadingViewModel @Inject constructor(
    @ApplicationContext private val appContext: Context,
    private val settingsRepository: SettingsRepository,
    private val bookmarkDao: QuranBookmarkDao,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    val surahNumber: Int = savedStateHandle.get<Int>("surahNumber") ?: 1
    val initialAyah: Int = (savedStateHandle.get<Int>("ayahNumber") ?: 1).coerceAtLeast(1)

    // Survives ViewModel clearing during DisposableEffect.onDispose so last read writes finish
    private val persistenceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _contentState =
        MutableStateFlow<SurahReadingContentState>(SurahReadingContentState.Loading)
    val contentState: StateFlow<SurahReadingContentState> = _contentState.asStateFlow()

    private val _tafseerState = MutableStateFlow(TafseerState())
    val tafseerState: StateFlow<TafseerState> = _tafseerState.asStateFlow()

    val fontSize: StateFlow<Float> = settingsRepository.quranFontSize.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SettingsRepository.DEFAULT_QURAN_FONT_SIZE
    )

    val wordSpacing: StateFlow<WordSpacing> = settingsRepository.quranWordSpacing.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = WordSpacing.NORMAL
    )

    val fontFamily: StateFlow<QuranFontChoice> = settingsRepository.quranFontFamily.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = QuranFontChoice.AMIRI
    )

    val viewMode: StateFlow<QuranViewMode> = settingsRepository.quranViewMode.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = QuranViewMode.AYAH
    )

    val lastPage: StateFlow<Int> = settingsRepository.quranLastPage.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = 1
    )

    val readingPrefs: StateFlow<QuranReadingPreferences> = settingsRepository.quranReadingPreferences.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = QuranReadingPreferences()
    )

    val bookmarksList: StateFlow<List<QuranBookmarkEntity>> = bookmarkDao.observeAll().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList()
    )

    val bookmarkedAyahs: StateFlow<Set<Int>> = bookmarksList
        .map { list ->
            list.filter { it.surahNumber == surahNumber }
                .map { it.ayahNumber }
                .toSet()
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptySet()
        )

    private val currentSurah: QuranSurah?
        get() = (_contentState.value as? SurahReadingContentState.Success)?.surah

    init {
        loadSurah()
    }

    fun loadSurah() {
        _contentState.value = SurahReadingContentState.Loading
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching { QuranDataLoader.getSurah(appContext, surahNumber) }
            }
            _contentState.value = result.fold(
                onSuccess = { surah ->
                    if (surah != null) {
                        SurahReadingContentState.Success(surah)
                    } else {
                        SurahReadingContentState.NotFound
                    }
                },
                onFailure = { SurahReadingContentState.Error(it.message) }
            )
        }
    }

    fun increaseFontSize() {
        val next = (fontSize.value + FONT_STEP_SP).coerceAtMost(SettingsRepository.MAX_QURAN_FONT_SIZE)
        viewModelScope.launch {
            settingsRepository.setQuranFontSize(next)
        }
    }

    fun decreaseFontSize() {
        val next = (fontSize.value - FONT_STEP_SP).coerceAtLeast(SettingsRepository.MIN_QURAN_FONT_SIZE)
        viewModelScope.launch {
            settingsRepository.setQuranFontSize(next)
        }
    }

    fun setWordSpacing(spacing: WordSpacing) {
        viewModelScope.launch {
            settingsRepository.setQuranWordSpacing(spacing)
        }
    }

    fun setFontFamily(choice: QuranFontChoice) {
        viewModelScope.launch {
            settingsRepository.setQuranFontFamily(choice)
        }
    }

    fun toggleBookmark(ayahNumber: Int) {
        if (surahNumber !in 1..114 || ayahNumber < 1) return
        viewModelScope.launch {
            val existing = bookmarkDao.find(surahNumber, ayahNumber)
            if (existing != null) {
                bookmarkDao.delete(existing)
            } else {
                bookmarkDao.insert(
                    QuranBookmarkEntity(
                        surahNumber = surahNumber,
                        ayahNumber = ayahNumber,
                        createdAt = System.currentTimeMillis()
                    )
                )
            }
        }
    }

    fun jumpToAyah(ayahNumber: Int): Boolean {
        val maxAyah = currentSurah?.ayahCount ?: return false
        return ayahNumber in 1..maxAyah
    }

    fun saveLastRead(ayahNumber: Int) {
        if (surahNumber !in 1..114 || ayahNumber < 1) return
        persistenceScope.launch {
            settingsRepository.setQuranLastPosition(surahNumber, ayahNumber)
            val page = PageMetadataLoader.getPageForAyah(appContext, surahNumber, ayahNumber)
            settingsRepository.recordDailyWirdRead(
                pageNumber = page,
                surahNumber = surahNumber,
                ayahNumber = ayahNumber
            )
        }
    }

    fun setReadingMode(mode: QuranReadingMode) {
        viewModelScope.launch { settingsRepository.setQuranReadingMode(mode) }
    }

    fun setPageTurnDirection(direction: PageTurnDirection) {
        viewModelScope.launch { settingsRepository.setQuranPageTurnDirection(direction) }
    }

    fun setKeepScreenOn(keepOn: Boolean) {
        viewModelScope.launch { settingsRepository.setQuranKeepScreenOn(keepOn) }
    }

    fun setNightAutoAtNight(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setQuranNightAutoAtNight(enabled) }
    }

    fun setMemoRepeatTarget(count: Int) {
        viewModelScope.launch { settingsRepository.setQuranMemoRepeatTarget(count) }
    }

    fun toggleAyahMemorized(ayahNumber: Int) {
        viewModelScope.launch { settingsRepository.toggleAyahMemorized(surahNumber, ayahNumber) }
    }

    fun setDailyWirdTarget(unit: DailyWirdUnit, target: Int) {
        viewModelScope.launch { settingsRepository.setDailyWirdTarget(unit, target) }
    }

    fun toggleViewMode() {
        viewModelScope.launch {
            val next = if (viewMode.value == QuranViewMode.AYAH) {
                QuranViewMode.PAGE
            } else {
                QuranViewMode.AYAH
            }
            settingsRepository.setQuranViewMode(next)
        }
    }

    fun switchToPageMode(page: Int) {
        persistenceScope.launch {
            settingsRepository.setQuranViewMode(QuranViewMode.PAGE)
            if (page in 1..604) {
                settingsRepository.setQuranLastPage(page)
            }
        }
    }

    fun saveCurrentPage(page: Int) {
        if (page !in 1..604) return
        persistenceScope.launch {
            settingsRepository.setQuranLastPage(page)
        }
    }

    fun openTafseer(
        ayah: QuranAyah,
        source: TafseerSource = _tafseerState.value.source
    ) {
        viewModelScope.launch {
            _tafseerState.value = TafseerState(
                surahNumber = surahNumber,
                ayahNumber = ayah.number,
                ayahText = ayah.text,
                source = source,
                isLoading = true
            )
            val text = withContext(Dispatchers.IO) {
                TafseerLoader.getTafseer(appContext, surahNumber, ayah.number, source)
            }
            if (_tafseerState.value.surahNumber == surahNumber &&
                _tafseerState.value.ayahNumber == ayah.number &&
                _tafseerState.value.source == source
            ) {
                _tafseerState.value = _tafseerState.value.copy(
                    tafseerText = text.orEmpty(),
                    isLoading = false,
                    hasTafseer = !text.isNullOrBlank()
                )
            }
        }
    }

    fun selectTafseerSource(source: TafseerSource) {
        val current = _tafseerState.value
        val s = current.surahNumber ?: return
        val a = current.ayahNumber ?: return
        viewModelScope.launch {
            _tafseerState.value = current.copy(
                source = source,
                tafseerText = "",
                isLoading = true,
                hasTafseer = false
            )
            val text = withContext(Dispatchers.IO) {
                TafseerLoader.getTafseer(appContext, s, a, source)
            }
            if (_tafseerState.value.surahNumber == s &&
                _tafseerState.value.ayahNumber == a &&
                _tafseerState.value.source == source
            ) {
                _tafseerState.value = _tafseerState.value.copy(
                    tafseerText = text.orEmpty(),
                    isLoading = false,
                    hasTafseer = !text.isNullOrBlank()
                )
            }
        }
    }

    fun closeTafseer() {
        _tafseerState.value = TafseerState(source = _tafseerState.value.source)
    }

    companion object {
        private const val FONT_STEP_SP = 2f
    }
}
