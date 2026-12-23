package com.logicart.sakinah.feature.quran

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.logicart.sakinah.R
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

@HiltViewModel
class ShareImageViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    val surahNumber: Int = savedStateHandle.get<Int>("surahNumber") ?: 1
    val ayahNumber: Int = savedStateHandle.get<Int>("ayahNumber") ?: 1

    data class UiState(
        val surah: QuranSurah? = null,
        val ayah: QuranAyah? = null,
        val isLoadingData: Boolean = true,
        val capturedBitmap: Bitmap? = null,
        val shareUri: Uri? = null,
        val isCapturing: Boolean = true,
        val isSaving: Boolean = false,
        val savedSuccessfully: Boolean = false,
        val hasError: Boolean = false
    )

    private val _state = MutableStateFlow(UiState())
    val state: StateFlow<UiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            val (surah, ayah) = withContext(Dispatchers.IO) {
                val s = runCatching { QuranDataLoader.getSurah(context, surahNumber) }.getOrNull()
                val a = s?.ayahs?.firstOrNull { it.number == ayahNumber }
                s to a
            }
            _state.update {
                it.copy(
                    surah = surah,
                    ayah = ayah,
                    isLoadingData = false,
                    isCapturing = surah != null && ayah != null,
                    hasError = surah == null || ayah == null
                )
            }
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
            val uri = saveShareBitmapToCache(context, scaled, surahNumber, ayahNumber)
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
        val ayahText = current.ayah?.text ?: return
        val surahName = current.surah?.name.orEmpty()
        val footer = context.getString(R.string.quran_share_footer)
        val shareText = "$ayahText\n\nسورة $surahName - آية ${ArabicNumerals.toArabicIndic(ayahNumber)}\n\n$footer"

        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, shareText)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(intent, context.getString(R.string.quran_share_title)).apply {
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        launchContext.startActivity(chooser)
    }

    fun saveToGallery() {
        val bitmap = _state.value.capturedBitmap ?: return
        viewModelScope.launch {
            _state.update { it.copy(isSaving = true, hasError = false) }
            val success = saveShareBitmapToGallery(context, bitmap, surahNumber, ayahNumber)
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
