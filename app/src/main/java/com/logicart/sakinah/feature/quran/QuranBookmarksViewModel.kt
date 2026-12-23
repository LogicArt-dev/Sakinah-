package com.logicart.sakinah.feature.quran

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.logicart.sakinah.core.data.db.QuranBookmarkDao
import com.logicart.sakinah.core.quran.QuranDataLoader
import com.logicart.sakinah.core.quran.QuranSurah
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

data class QuranBookmarkUiItem(
    val id: Long,
    val surahNumber: Int,
    val ayahNumber: Int,
    val surahNameAr: String,
    val surahNameLatin: String,
    val previewText: String,
    val createdAt: Long
)

@HiltViewModel
class QuranBookmarksViewModel @Inject constructor(
    @ApplicationContext private val appContext: Context,
    private val bookmarkDao: QuranBookmarkDao
) : ViewModel() {

    private val surahMap = MutableStateFlow<Map<Int, QuranSurah>>(emptyMap())

    val bookmarks: StateFlow<List<QuranBookmarkUiItem>> = combine(
        bookmarkDao.observeAll(),
        surahMap
    ) { entities, surahs ->
        entities.map { entity ->
            val surah = surahs[entity.surahNumber]
            val ayahText = surah?.ayahs
                ?.firstOrNull { it.number == entity.ayahNumber }
                ?.text
                .orEmpty()
            val preview = if (ayahText.length > PREVIEW_MAX_CHARS) {
                ayahText.take(PREVIEW_MAX_CHARS) + "…"
            } else {
                ayahText
            }
            QuranBookmarkUiItem(
                id = entity.id,
                surahNumber = entity.surahNumber,
                ayahNumber = entity.ayahNumber,
                surahNameAr = surah?.name ?: entity.surahNumber.toString(),
                surahNameLatin = surah?.nameLatin ?: entity.surahNumber.toString(),
                previewText = preview,
                createdAt = entity.createdAt
            )
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList()
    )

    init {
        viewModelScope.launch {
            val loaded = withContext(Dispatchers.IO) {
                runCatching { QuranDataLoader.loadAll(appContext).associateBy { it.number } }
                    .getOrDefault(emptyMap())
            }
            surahMap.value = loaded
        }
    }

    fun deleteBookmark(id: Long) {
        viewModelScope.launch {
            bookmarkDao.deleteById(id)
        }
    }

    companion object {
        private const val PREVIEW_MAX_CHARS = 100
    }
}
