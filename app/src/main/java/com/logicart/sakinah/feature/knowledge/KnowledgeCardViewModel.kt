package com.logicart.sakinah.feature.knowledge

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.logicart.sakinah.R
import com.logicart.sakinah.core.knowledge.KnowledgeLoader
import com.logicart.sakinah.core.knowledge.SukunLoader
import com.logicart.sakinah.core.knowledge.TahqiqVerdict
import com.logicart.sakinah.core.share.saveShareBitmapToCache
import com.logicart.sakinah.core.share.saveShareBitmapToGallery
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

data class KnowledgeCardPayload(
    val type: String,
    val id: String,
    val categoryLabel: String,
    val title: String,
    val insight: String,
    val verdict: TahqiqVerdict? = null,
    val sourceLine: String = ""
)

@HiltViewModel
class KnowledgeCardViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    val cardType: String = Uri.decode(savedStateHandle.get<String>("type").orEmpty())
    val contentId: String = Uri.decode(savedStateHandle.get<String>("id").orEmpty())

    data class UiState(
        val payload: KnowledgeCardPayload? = null,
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
            val loaded = withContext(Dispatchers.IO) {
                loadPayload(cardType, contentId)
            }
            _state.update {
                it.copy(
                    payload = loaded,
                    isLoadingData = false,
                    isCapturing = loaded != null,
                    hasError = loaded == null
                )
            }
        }
    }

    private fun loadPayload(type: String, id: String): KnowledgeCardPayload? {
        return when (type.lowercase()) {
            "tadabbur" -> {
                val item = KnowledgeLoader.loadTadabbur(context, id) ?: return null
                val hookText = item.sections.firstOrNull { it.type == "hook" }
                    ?.blocks?.firstOrNull { it.text.isNotBlank() }?.text
                val calloutText = item.sections.flatMap { it.blocks }
                    .firstOrNull { it.type == "callout" && it.text.isNotBlank() }?.text
                val insight = (calloutText ?: hookText ?: item.subtitle).trim()
                KnowledgeCardPayload(
                    type = "tadabbur",
                    id = item.id,
                    categoryLabel = context.getString(R.string.knowledge_tadabbur_title),
                    title = item.title,
                    insight = insight,
                    verdict = null,
                    sourceLine = item.category
                )
            }
            "tahqiq" -> {
                val item = KnowledgeLoader.loadTahqiq(context, id) ?: return null
                val firstPoint = item.keyPoints.firstOrNull().orEmpty()
                val insight = listOf(item.claim, firstPoint)
                    .filter { it.isNotBlank() }
                    .joinToString("\n\n")
                KnowledgeCardPayload(
                    type = "tahqiq",
                    id = item.id,
                    categoryLabel = context.getString(R.string.knowledge_tahqiq_title),
                    title = item.title,
                    insight = insight,
                    verdict = item.verdict,
                    sourceLine = item.sources.firstOrNull() ?: item.category
                )
            }
            "waqfa" -> {
                val item = KnowledgeLoader.loadWaqfa(context, id) ?: return null
                KnowledgeCardPayload(
                    type = "waqfa",
                    id = item.id,
                    categoryLabel = context.getString(R.string.knowledge_waqfa_title),
                    title = item.refAr.ifBlank { context.getString(R.string.knowledge_waqfa_title) },
                    insight = item.shortTextAr,
                    verdict = null,
                    sourceLine = item.refAr
                )
            }
            "sukun" -> {
                val item = SukunLoader.loadEntry(context, id) ?: return null
                val firstText = item.blocks.firstOrNull { it.text.isNotBlank() }?.text.orEmpty()
                val insight = item.introAr.ifBlank { firstText }.trim()
                KnowledgeCardPayload(
                    type = "sukun",
                    id = item.id,
                    categoryLabel = context.getString(R.string.knowledge_sukun_title),
                    title = item.titleAr,
                    insight = insight,
                    verdict = null,
                    sourceLine = item.sourceListAr.firstOrNull() ?: item.categoryAr
                )
            }
            else -> null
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
            val uri = saveShareBitmapToCache(context, scaled, "knowledge_${cardType}_${contentId}")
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
        val payload = current.payload ?: return
        val footer = context.getString(R.string.knowledge_card_footer)
        val shareText = "${payload.title}\n\n${payload.insight}\n\n$footer"

        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, shareText)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(intent, context.getString(R.string.knowledge_card_title)).apply {
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        launchContext.startActivity(chooser)
    }

    fun saveToGallery() {
        val bitmap = _state.value.capturedBitmap ?: return
        viewModelScope.launch {
            _state.update { it.copy(isSaving = true, hasError = false) }
            val success = saveShareBitmapToGallery(
                context = context,
                bitmap = bitmap,
                filePrefix = "sakinah_${cardType}_${contentId}"
            )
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
