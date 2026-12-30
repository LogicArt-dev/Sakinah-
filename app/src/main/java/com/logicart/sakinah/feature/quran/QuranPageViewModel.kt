package com.logicart.sakinah.feature.quran

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.logicart.sakinah.core.data.db.QuranBookmarkDao
import com.logicart.sakinah.core.data.db.QuranBookmarkEntity
import com.logicart.sakinah.core.data.prefs.QuranLastPosition
import com.logicart.sakinah.core.data.prefs.SettingsRepository
import com.logicart.sakinah.core.quran.DailyWirdUnit
import com.logicart.sakinah.core.quran.PageTurnDirection
import com.logicart.sakinah.core.quran.QuranDataLoader
import com.logicart.sakinah.core.quran.QuranReadingMode
import com.logicart.sakinah.core.quran.QuranReadingPreferences
import com.logicart.sakinah.core.quran.QuranViewMode
import com.logicart.sakinah.core.quran.TafseerLoader
import com.logicart.sakinah.core.quran.TafseerSource
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

@HiltViewModel
class QuranPageViewModel @Inject constructor(
    @ApplicationContext private val appContext: Context,
    private val settingsRepository: SettingsRepository,
    private val bookmarkDao: QuranBookmarkDao
) : ViewModel() {

    // Survives ViewModel clearing on back navigation so last page writes always complete
    private val persistenceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _fontSizeOverride = MutableStateFlow<Float?>(null)

    val fontSize: StateFlow<Float> = combine(
        settingsRepository.quranFontSize,
        _fontSizeOverride
    ) { persisted, override ->
        override ?: persisted
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = SettingsRepository.DEFAULT_QURAN_FONT_SIZE
    )

    val readingPrefs: StateFlow<QuranReadingPreferences> = settingsRepository.quranReadingPreferences
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = QuranReadingPreferences()
        )

    val lastPosition: StateFlow<QuranLastPosition?> = settingsRepository.quranLastPosition
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val bookmarksList: StateFlow<List<QuranBookmarkEntity>> = bookmarkDao.observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val bookmarkedKeys: StateFlow<Set<String>> = bookmarksList
        .map { list -> list.map { "${it.surahNumber}:${it.ayahNumber}" }.toSet() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptySet())

    private val _tafseerState = MutableStateFlow(TafseerState())
    val tafseerState: StateFlow<TafseerState> = _tafseerState.asStateFlow()

    private val _tafseerSurahNameAr = MutableStateFlow("")
    val tafseerSurahNameAr: StateFlow<String> = _tafseerSurahNameAr.asStateFlow()

    fun saveCurrentPage(page: Int) {
        if (page !in 1..604) return
        persistenceScope.launch {
            settingsRepository.setQuranLastPage(page)
            settingsRepository.recordDailyWirdRead(pageNumber = page)
        }
    }

    fun markPageModeActive(page: Int) {
        persistenceScope.launch {
            settingsRepository.setQuranViewMode(QuranViewMode.PAGE)
            if (page in 1..604) {
                settingsRepository.setQuranLastPage(page)
                settingsRepository.recordDailyWirdRead(pageNumber = page)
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

    fun setReadingMode(mode: QuranReadingMode) {
        viewModelScope.launch { settingsRepository.setQuranReadingMode(mode) }
    }

    fun setPageTurnDirection(direction: PageTurnDirection) {
        viewModelScope.launch { settingsRepository.setQuranPageTurnDirection(direction) }
    }

    fun setAllowRotation(allow: Boolean) {
        viewModelScope.launch { settingsRepository.setQuranAllowRotation(allow) }
    }

    fun setAutoPageTurnEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setQuranAutoPageTurnEnabled(enabled) }
    }

    fun setAutoPageTurnSeconds(seconds: Int) {
        viewModelScope.launch { settingsRepository.setQuranAutoPageTurnSeconds(seconds) }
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

    fun toggleAyahMemorized(surahNumber: Int, ayahNumber: Int) {
        viewModelScope.launch { settingsRepository.toggleAyahMemorized(surahNumber, ayahNumber) }
    }

    fun setDailyWirdTarget(unit: DailyWirdUnit, target: Int) {
        viewModelScope.launch { settingsRepository.setDailyWirdTarget(unit, target) }
    }

    fun increaseFontSize() {
        val current = (_fontSizeOverride.value ?: fontSize.value)
            .coerceIn(MIN_PAGE_FONT_SIZE, MAX_PAGE_FONT_SIZE)
        val next = (current + PAGE_FONT_STEP).coerceAtMost(MAX_PAGE_FONT_SIZE)
        if (next == current && _fontSizeOverride.value == next) return
        _fontSizeOverride.value = next
        persistenceScope.launch {
            settingsRepository.setQuranFontSize(next)
        }
    }

    fun decreaseFontSize() {
        val current = (_fontSizeOverride.value ?: fontSize.value)
            .coerceIn(MIN_PAGE_FONT_SIZE, MAX_PAGE_FONT_SIZE)
        val next = (current - PAGE_FONT_STEP).coerceAtLeast(MIN_PAGE_FONT_SIZE)
        if (next == current && _fontSizeOverride.value == next) return
        _fontSizeOverride.value = next
        persistenceScope.launch {
            settingsRepository.setQuranFontSize(next)
        }
    }

    companion object {
        const val MIN_PAGE_FONT_SIZE = SettingsRepository.MIN_QURAN_FONT_SIZE
        const val MAX_PAGE_FONT_SIZE = 28f
        const val PAGE_FONT_STEP = 2f
    }

    fun toggleBookmark(surahNumber: Int, ayahNumber: Int) {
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

    fun openTafseerForPage(
        surahNumber: Int,
        ayahNumber: Int,
        source: TafseerSource = _tafseerState.value.source
    ) {
        viewModelScope.launch {
            val surah = withContext(Dispatchers.IO) {
                QuranDataLoader.getSurah(appContext, surahNumber)
            }
            val ayahText = surah?.ayahs?.firstOrNull { it.number == ayahNumber }?.text.orEmpty()
            _tafseerSurahNameAr.value = surah?.name.orEmpty()
            _tafseerState.value = TafseerState(
                surahNumber = surahNumber,
                ayahNumber = ayahNumber,
                ayahText = ayahText,
                source = source,
                isLoading = true
            )
            val tafseerText = withContext(Dispatchers.IO) {
                TafseerLoader.getTafseer(appContext, surahNumber, ayahNumber, source)
            }
            if (_tafseerState.value.surahNumber == surahNumber &&
                _tafseerState.value.ayahNumber == ayahNumber &&
                _tafseerState.value.source == source
            ) {
                _tafseerState.value = _tafseerState.value.copy(
                    tafseerText = tafseerText.orEmpty(),
                    isLoading = false,
                    hasTafseer = !tafseerText.isNullOrBlank()
                )
            }
        }
    }

    fun selectTafseerSource(source: TafseerSource) {
        val current = _tafseerState.value
        val s = current.surahNumber ?: return
        val a = current.ayahNumber ?: return
        openTafseerForPage(s, a, source)
    }

    fun closeTafseer() {
        _tafseerState.value = TafseerState(source = _tafseerState.value.source)
    }
}
