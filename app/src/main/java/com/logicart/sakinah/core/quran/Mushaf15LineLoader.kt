package com.logicart.sakinah.core.quran

import android.content.Context
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import timber.log.Timber

@Serializable
data class MushafLineData(
    val line: Int,
    val type: String,
    val text: String = "",
    val surah: Int? = null,
    val verseRange: String? = null,
    val centered: Boolean = false
) {
    val isSurahHeader: Boolean get() = type == TYPE_SURAH_HEADER
    val isBasmala: Boolean get() = type == TYPE_BASMALA
    val isText: Boolean get() = type == TYPE_TEXT

    companion object {
        const val TYPE_SURAH_HEADER = "surah_header"
        const val TYPE_BASMALA = "basmala"
        const val TYPE_TEXT = "text"
    }
}

@Serializable
data class Mushaf15LinePage(
    val page: Int,
    val surah: Int = 1,
    val lines: List<MushafLineData> = emptyList()
)

@Serializable
private data class Mushaf15LineDataset(
    val version: String = "",
    val totalPages: Int = 0,
    val pages: List<Mushaf15LinePage> = emptyList()
)

/**
 * Loads the pre-laid 604-page authentic 15-line Uthmani Mushaf layout dataset
 * from bundled offline assets (`quran/mushaf_15_lines.json`).
 */
object Mushaf15LineLoader {
    const val ASSET_PATH = "quran/mushaf_15_lines.json"

    private val json = Json { ignoreUnknownKeys = true }

    @Volatile
    private var cachedPages: Map<Int, Mushaf15LinePage>? = null

    fun parseJson(raw: String): List<Mushaf15LinePage> {
        return runCatching {
            json.decodeFromString<Mushaf15LineDataset>(raw).pages
        }.getOrElse { err ->
            Timber.e(err, "Failed to parse Mushaf 15-line JSON")
            emptyList()
        }
    }

    fun ensureLoaded(context: Context): Map<Int, Mushaf15LinePage> {
        cachedPages?.let { return it }
        synchronized(this) {
            cachedPages?.let { return it }
            val loaded = try {
                val raw = context.applicationContext.assets.open(ASSET_PATH)
                    .bufferedReader(Charsets.UTF_8)
                    .use { it.readText() }
                parseJson(raw).associateBy { it.page }
            } catch (err: Exception) {
                Timber.e(err, "Failed to load Mushaf 15-line asset: %s", ASSET_PATH)
                emptyMap()
            }
            cachedPages = loaded
            Timber.d("Mushaf 15-line dataset loaded: pages=%d", loaded.size)
            return loaded
        }
    }

    fun getPage(context: Context, pageNumber: Int): Mushaf15LinePage? {
        return ensureLoaded(context)[pageNumber]
    }

    fun getAllPages(context: Context): List<Mushaf15LinePage> {
        return ensureLoaded(context).values.sortedBy { it.page }
    }

    /**
     * Checks whether an ayah key ("surah:ayah") falls within a line's verseRange
     * (e.g. "2:1-2:2" or "1:1-1:1").
     */
    fun isAyahInVerseRange(ayahKey: String?, verseRange: String?): Boolean {
        if (ayahKey.isNullOrBlank() || verseRange.isNullOrBlank()) return false
        val target = parseVerseSortKey(ayahKey) ?: return false
        val parts = verseRange.split('-')
        val start = parts.getOrNull(0)?.let(::parseVerseSortKey) ?: return false
        val end = parts.getOrNull(1)?.let(::parseVerseSortKey) ?: start
        return target in start..end
    }

    private fun parseVerseSortKey(ref: String): Int? {
        val parts = ref.trim().split(':')
        if (parts.size != 2) return null
        val surah = parts[0].toIntOrNull() ?: return null
        val ayah = parts[1].toIntOrNull() ?: return null
        return surah * 1000 + ayah
    }
}
