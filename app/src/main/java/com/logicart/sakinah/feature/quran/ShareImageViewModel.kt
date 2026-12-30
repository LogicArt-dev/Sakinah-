package com.logicart.sakinah.feature.quran

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.logicart.sakinah.R
import com.logicart.sakinah.core.athkar.AthkarRepository
import com.logicart.sakinah.core.hadith.HadithLoader
import com.logicart.sakinah.core.quran.QuranAyah
import com.logicart.sakinah.core.quran.QuranDataLoader
import com.logicart.sakinah.core.quran.QuranSurah
import com.logicart.sakinah.core.share.saveShareBitmapToCache
import com.logicart.sakinah.core.share.saveShareBitmapToGallery
import com.logicart.sakinah.core.utils.ArabicNumerals
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

enum class ShareImageKind { AYAH, HADITH, DHIKR }

@HiltViewModel
class ShareImageViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val athkarRepository: AthkarRepository,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    val kind: ShareImageKind = when {
        savedStateHandle.contains("source") -> ShareImageKind.HADITH
        savedStateHandle.contains("categoryId") -> ShareImageKind.DHIKR
        else -> ShareImageKind.AYAH
    }

    val surahNumber: Int = savedStateHandle.get<Int>("surahNumber") ?: 1
    val ayahNumber: Int = savedStateHandle.get<Int>("ayahNumber") ?: 1
    private val hadithSource: String = savedStateHandle.get<String>("source").orEmpty()
    private val hadithId: Int = savedStateHandle.get<Int>("id") ?: 1
    private val dhikrCategoryId: String = Uri.decode(savedStateHandle.get<String>("categoryId").orEmpty())
    private val dhikrItemId: String = Uri.decode(savedStateHandle.get<String>("itemId").orEmpty())

    data class UiState(
        val kind: ShareImageKind = ShareImageKind.AYAH,
        val surah: QuranSurah? = null,
        val ayah: QuranAyah? = null,
        val genericMainText: String = "",
        val genericSubtitle: String = "",
        val genericBadge: String = "",
        val captureKey: String = "default",
        val filePrefix: String = "sakinah_card",
        val isLoadingData: Boolean = true,
        val capturedBitmap: Bitmap? = null,
        val shareUri: Uri? = null,
        val isCapturing: Boolean = true,
        val isSaving: Boolean = false,
        val savedSuccessfully: Boolean = false,
        val hasError: Boolean = false
    )

    private val _state = MutableStateFlow(UiState(kind = kind))
    val state: StateFlow<UiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            when (kind) {
                ShareImageKind.AYAH -> loadAyah()
                ShareImageKind.HADITH -> loadHadith()
                ShareImageKind.DHIKR -> loadDhikr()
            }
        }
    }

    private suspend fun loadAyah() {
        val (surah, ayah) = withContext(Dispatchers.IO) {
            val s = runCatching { QuranDataLoader.getSurah(context, surahNumber) }.getOrNull()
            val a = s?.ayahs?.firstOrNull { it.number == ayahNumber }
            s to a
        }
        _state.update {
            it.copy(
                surah = surah,
                ayah = ayah,
                captureKey = "ayah_${surahNumber}_$ayahNumber",
                filePrefix = "ayah_${surahNumber}_$ayahNumber",
                isLoadingData = false,
                isCapturing = surah != null && ayah != null,
                hasError = surah == null || ayah == null
            )
        }
    }

    private suspend fun loadHadith() {
        val loaded = withContext(Dispatchers.IO) {
            when (hadithSource) {
                "nawawi" -> HadithLoader.loadNawawi(context)
                    .firstOrNull { it.number == hadithId }
                    ?.let { h ->
                        Triple(
                            h.arabic,
                            context.getString(R.string.hadith_source_nawawi),
                            h.referenceAr.ifBlank { "الأربعون النووية - حديث ${h.number}" }
                        )
                    }
                "qudsi" -> HadithLoader.loadQudsi(context)
                    .firstOrNull { it.number == hadithId }
                    ?.let { h ->
                        Triple(
                            h.arabic,
                            context.getString(R.string.hadith_source_qudsi),
                            h.referenceAr.ifBlank { "الأربعون القدسية - حديث ${h.number}" }
                        )
                    }
                "riyad" -> HadithLoader.loadRiyad(context)?.hadiths
                    ?.firstOrNull { it.number == hadithId }
                    ?.let { h ->
                        Triple(
                            h.arabic,
                            context.getString(R.string.hadith_source_riyad),
                            h.referenceAr.ifBlank { "رياض الصالحين - حديث ${h.number}" }
                        )
                    }
                "bukhari" -> HadithLoader.loadBukhari(context)?.hadiths?.let { list ->
                    (list.firstOrNull { it.id == hadithId } ?: list.firstOrNull { it.number == hadithId })?.let { h ->
                        Triple(
                            h.arabic,
                            context.getString(R.string.hadith_source_bukhari),
                            "صحيح البخاري - حديث ${h.number}"
                        )
                    }
                }
                "muslim" -> HadithLoader.loadMuslim(context)?.hadiths?.let { list ->
                    (list.firstOrNull { it.id == hadithId } ?: list.firstOrNull { it.number == hadithId })?.let { h ->
                        Triple(
                            h.arabic,
                            context.getString(R.string.hadith_source_muslim),
                            "صحيح مسلم - حديث ${h.number}"
                        )
                    }
                }
                "abudawud", "tirmidhi", "nasai", "ibnmajah" -> {
                    val file = when (hadithSource) {
                        "abudawud" -> HadithLoader.loadAbuDawud(context)
                        "tirmidhi" -> HadithLoader.loadTirmidhi(context)
                        "nasai" -> HadithLoader.loadNasai(context)
                        else -> HadithLoader.loadIbnMajah(context)
                    }
                    val srcRes = when (hadithSource) {
                        "abudawud" -> R.string.hadith_source_abudawud
                        "tirmidhi" -> R.string.hadith_source_tirmidhi
                        "nasai" -> R.string.hadith_source_nasai
                        else -> R.string.hadith_source_ibnmajah
                    }
                    val title = context.getString(srcRes)
                    file?.hadiths?.let { list ->
                        (list.firstOrNull { it.id == hadithId } ?: list.firstOrNull { it.number == hadithId })?.let { h ->
                            val badge = if (h.grade.isNotBlank()) {
                                "$title - حديث ${h.number} (${h.grade})"
                            } else {
                                "$title - حديث ${h.number}"
                            }
                            Triple(h.arabic, title, badge)
                        }
                    }
                }
                else -> null
            }
        }
        _state.update {
            it.copy(
                genericMainText = loaded?.first.orEmpty(),
                genericSubtitle = loaded?.second.orEmpty(),
                genericBadge = loaded?.third.orEmpty(),
                captureKey = "hadith_${hadithSource}_$hadithId",
                filePrefix = "hadith_${hadithSource}_$hadithId",
                isLoadingData = false,
                isCapturing = loaded != null,
                hasError = loaded == null
            )
        }
    }

    private suspend fun loadDhikr() {
        val loaded = withContext(Dispatchers.IO) {
            if (dhikrCategoryId == AthkarRepository.CUSTOM_CATEGORY_ID) {
                val item = athkarRepository.getCustomDhikrItems().firstOrNull { it.id == dhikrItemId }
                item?.let {
                    Triple(
                        it.arabic,
                        context.getString(R.string.periodic_dhikr_cat_custom),
                        it.reference
                    )
                }
            } else {
                val category = athkarRepository.getCategories().firstOrNull { it.id == dhikrCategoryId }
                val item = category?.let { cat ->
                    athkarRepository.getCategoryFile(cat).items.firstOrNull { it.id == dhikrItemId }
                }
                if (category != null && item != null) {
                    Triple(
                        item.arabic,
                        category.title_ar.ifBlank { category.title_en },
                        item.reference
                    )
                } else {
                    null
                }
            }
        }
        _state.update {
            it.copy(
                genericMainText = loaded?.first.orEmpty(),
                genericSubtitle = loaded?.second.orEmpty(),
                genericBadge = loaded?.third.orEmpty(),
                captureKey = "dhikr_${dhikrCategoryId}_$dhikrItemId",
                filePrefix = "dhikr_${dhikrCategoryId}_$dhikrItemId",
                isLoadingData = false,
                isCapturing = loaded != null,
                hasError = loaded == null
            )
        }
    }

    fun onCapture(bitmap: Bitmap) {
        viewModelScope.launch {
            val scaled = withContext(Dispatchers.Default) {
                if (bitmap.width != TARGET_SIZE_PX || bitmap.height != TARGET_SIZE_PX) {
                    Bitmap.createScaledBitmap(bitmap, TARGET_SIZE_PX, TARGET_SIZE_PX, true)
                } else {
                    bitmap
                }
            }
            val current = _state.value
            val uri = if (current.kind == ShareImageKind.AYAH) {
                saveShareBitmapToCache(context, scaled, surahNumber, ayahNumber)
            } else {
                saveShareBitmapToCache(context, scaled, current.filePrefix)
            }
            _state.update {
                it.copy(
                    capturedBitmap = scaled,
                    shareUri = uri,
                    isCapturing = false,
                    hasError = uri == null
                )
            }
        }
    }

    fun onCaptureError() {
        _state.update { it.copy(isCapturing = false, hasError = true) }
    }

    fun shareViaIntent(launchContext: Context) {
        val current = _state.value
        val uri = current.shareUri ?: return
        val footer = context.getString(R.string.quran_share_footer)
        val shareText = when (current.kind) {
            ShareImageKind.AYAH -> {
                val ayahText = current.ayah?.text ?: return
                val surahName = current.surah?.name.orEmpty()
                "$ayahText\n\nسورة $surahName - آية ${ArabicNumerals.toArabicIndic(ayahNumber)}\n\n$footer"
            }
            ShareImageKind.HADITH, ShareImageKind.DHIKR -> {
                val main = current.genericMainText
                val sub = listOf(current.genericSubtitle, current.genericBadge)
                    .filter { it.isNotBlank() }
                    .joinToString(" — ")
                if (sub.isNotBlank()) "$main\n\n$sub\n\n$footer" else "$main\n\n$footer"
            }
        }

        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, shareText)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(intent, context.getString(R.string.share_image_title)).apply {
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        launchContext.startActivity(chooser)
    }

    fun saveToGallery() {
        val current = _state.value
        val bitmap = current.capturedBitmap ?: return
        viewModelScope.launch {
            _state.update { it.copy(isSaving = true, hasError = false) }
            val success = if (current.kind == ShareImageKind.AYAH) {
                saveShareBitmapToGallery(context, bitmap, surahNumber, ayahNumber)
            } else {
                saveShareBitmapToGallery(context, bitmap, "sakinah_${current.filePrefix}")
            }
            _state.update {
                it.copy(
                    isSaving = false,
                    savedSuccessfully = success,
                    hasError = !success
                )
            }
        }
    }

    fun resetSavedFlag() {
        _state.update { it.copy(savedSuccessfully = false) }
    }

    companion object {
        private const val TARGET_SIZE_PX = 1080
    }
}
