package com.logicart.sakinah.core.knowledge

import android.content.Context
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import timber.log.Timber

@Serializable
data class SukunIndexEntry(
    val id: String,
    @SerialName("title_ar") val titleAr: String,
    @SerialName("category_ar") val categoryAr: String = "",
    @SerialName("reading_time_minutes") val readingTimeMinutes: Int = 3,
    @SerialName("tags_ar") val tagsAr: List<String> = emptyList(),
    @SerialName("keywords_ar") val keywordsAr: List<String> = emptyList(),
    @SerialName("excerpt_ar") val excerptAr: String = ""
)

@Serializable
data class SukunIndex(
    val items: List<SukunIndexEntry> = emptyList()
)

@Serializable
data class SukunEntry(
    val id: String,
    @SerialName("title_ar") val titleAr: String,
    @SerialName("category_ar") val categoryAr: String = "",
    @SerialName("reading_time_minutes") val readingTimeMinutes: Int = 3,
    @SerialName("tags_ar") val tagsAr: List<String> = emptyList(),
    @SerialName("keywords_ar") val keywordsAr: List<String> = emptyList(),
    @SerialName("intro_ar") val introAr: String = "",
    val blocks: List<TadabburBlock> = emptyList(),
    @SerialName("source_list_ar") val sourceListAr: List<String> = emptyList(),
    val hashtags: List<String> = emptyList()
)

object SukunLoader {

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    @Volatile
    private var indexCache: List<SukunIndexEntry>? = null

    fun loadIndex(context: Context): List<SukunIndexEntry> {
        indexCache?.let { return it }
        return synchronized(this) {
            indexCache?.let { return@synchronized it }
            val parsed = readAssetText(context, "sukun/sukun_index.json")
                ?.let { raw ->
                    runCatching { json.decodeFromString<SukunIndex>(raw).items }
                        .onFailure { Timber.e(it, "Failed to parse sukun_index.json") }
                        .getOrNull()
                }
                ?: emptyList()
            indexCache = parsed
            parsed
        }
    }

    fun loadEntry(context: Context, id: String): SukunEntry? {
        if (id.isBlank()) return null
        val raw = readAssetText(context, "sukun/$id.json") ?: return null
        return runCatching { json.decodeFromString<SukunEntry>(raw) }
            .onFailure { Timber.e(it, "Failed to parse sukun/%s.json", id) }
            .getOrNull()
    }

    fun dailyEntry(context: Context, dayOfYear: Int): SukunIndexEntry? {
        val index = loadIndex(context)
        if (index.isEmpty()) return null
        val normalizedDay = (dayOfYear - 1).coerceAtLeast(0)
        val idx = normalizedDay % index.size
        return index[idx]
    }

    fun search(context: Context, query: String): List<SukunIndexEntry> {
        val needle = query.trim().lowercase()
        val index = loadIndex(context)
        if (needle.isBlank()) return index
        return index.filter { entry ->
            entry.titleAr.lowercase().contains(needle) ||
                entry.categoryAr.lowercase().contains(needle) ||
                entry.excerptAr.lowercase().contains(needle) ||
                entry.tagsAr.any { it.lowercase().contains(needle) } ||
                entry.keywordsAr.any { it.lowercase().contains(needle) }
        }
    }

    internal fun clearCacheForTests() {
        synchronized(this) {
            indexCache = null
        }
    }

    private fun readAssetText(context: Context, path: String): String? {
        return runCatching {
            context.assets.open(path).bufferedReader(Charsets.UTF_8).use { it.readText() }
        }.onFailure {
            Timber.w("Sukun asset not found or unreadable: %s", path)
        }.getOrNull()
    }
}
