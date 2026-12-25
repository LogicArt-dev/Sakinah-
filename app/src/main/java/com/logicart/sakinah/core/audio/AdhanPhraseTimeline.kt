package com.logicart.sakinah.core.audio

import android.content.Context
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import timber.log.Timber

@Serializable
data class AdhanPhraseItem(
    @SerialName("start_ms") val startMs: Long,
    @SerialName("end_ms") val endMs: Long,
    @SerialName("text_ar") val textAr: String
)

object AdhanPhraseTimeline {

    private val json = Json { ignoreUnknownKeys = true }

    val DEFAULT_EGYPTIAN_PHRASES: List<String> = listOf(
        "الله أكبر",
        "الله أكبر",
        "الله أكبر",
        "الله أكبر",
        "أشهد أن لا إله إلا الله",
        "أشهد أن لا إله إلا الله",
        "أشهد أن محمداً رسول الله",
        "أشهد أن محمداً رسول الله",
        "حي على الصلاة",
        "حي على الصلاة",
        "حي على الفلاح",
        "حي على الفلاح",
        "الله أكبر",
        "الله أكبر",
        "لا إله إلا الله"
    )

    fun loadFromAssets(
        context: Context,
        assetPath: String,
        fallbackDurationMs: Long = DEFAULT_FALLBACK_DURATION_MS
    ): List<AdhanPhraseItem> {
        val parsed = runCatching {
            val raw = context.assets.open(assetPath).bufferedReader(Charsets.UTF_8).use { it.readText() }
            json.decodeFromString<List<AdhanPhraseItem>>(raw)
                .filter { it.textAr.isNotBlank() && it.endMs > it.startMs }
                .sortedBy { it.startMs }
        }.onFailure { err ->
            Timber.w(err, "SYNC_FALLBACK_PROPORTIONAL: unable to parse %s", assetPath)
        }.getOrNull()

        return if (!parsed.isNullOrEmpty()) {
            parsed
        } else {
            buildProportionalFallback(fallbackDurationMs)
        }
    }

    fun buildProportionalFallback(
        totalDurationMs: Long,
        phrases: List<String> = DEFAULT_EGYPTIAN_PHRASES
    ): List<AdhanPhraseItem> {
        if (phrases.isEmpty()) return emptyList()
        val safeTotal = totalDurationMs.coerceAtLeast(phrases.size * MIN_PHRASE_SLICE_MS)
        val count = phrases.size
        return phrases.mapIndexed { index, text ->
            val start = (safeTotal * index) / count
            val end = (safeTotal * (index + 1)) / count
            AdhanPhraseItem(
                startMs = start,
                endMs = end.coerceAtLeast(start + 1L),
                textAr = text
            )
        }
    }

    fun activePhraseAt(phrases: List<AdhanPhraseItem>, positionMs: Long): String {
        if (phrases.isEmpty()) return ""
        val pos = positionMs.coerceAtLeast(0L)

        // Direct range match
        phrases.firstOrNull { pos in it.startMs..it.endMs }?.let { return it.textAr }

        // Before the first timestamp
        if (pos < phrases.first().startMs) {
            return phrases.first().textAr
        }

        // Hold the most recent phrase smoothly across short breath silences between segments
        val previous = phrases.lastOrNull { it.endMs < pos }
        return previous?.textAr ?: phrases.last().textAr
    }

    private const val DEFAULT_FALLBACK_DURATION_MS = 240_000L
    private const val MIN_PHRASE_SLICE_MS = 1_000L
}
