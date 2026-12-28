package com.logicart.sakinah.core.knowledge

import android.content.Context
import kotlinx.serialization.json.Json
import timber.log.Timber

sealed class KnowledgeSearchItem {
    data class TadabburMatch(val entry: TadabburIndexEntry) : KnowledgeSearchItem()
    data class TahqiqMatch(val entry: TahqiqIndexEntry) : KnowledgeSearchItem()
    data class SukunMatch(val entry: SukunIndexEntry) : KnowledgeSearchItem()
    data class JourneyMatch(val entry: JourneyIndexEntry) : KnowledgeSearchItem()
    data class WaqfaMatch(val entry: Waqfa) : KnowledgeSearchItem()
}

object KnowledgeLoader {

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    @Volatile
    private var tadabburIndexCache: List<TadabburIndexEntry>? = null

    @Volatile
    private var tahqiqIndexCache: List<TahqiqIndexEntry>? = null

    @Volatile
    private var journeyIndexCache: List<JourneyIndexEntry>? = null

    @Volatile
    private var waqfaIndexCache: List<Waqfa>? = null

    fun loadTadabburIndex(context: Context): List<TadabburIndexEntry> {
        tadabburIndexCache?.let { return it }
        return synchronized(this) {
            tadabburIndexCache?.let { return@synchronized it }
            val parsed = readAssetText(context, "knowledge/tadabbur_index.json")
                ?.let { raw ->
                    runCatching { json.decodeFromString<TadabburIndex>(raw).items }
                        .onFailure { Timber.e(it, "Failed to parse tadabbur_index.json") }
                        .getOrNull()
                }
                ?: emptyList()
            tadabburIndexCache = parsed
            parsed
        }
    }

    fun loadTadabbur(context: Context, id: String): Tadabbur? {
        if (id.isBlank()) return null
        val raw = readAssetText(context, "knowledge/tadabbur/$id.json") ?: return null
        return runCatching { json.decodeFromString<Tadabbur>(raw) }
            .onFailure { Timber.e(it, "Failed to parse tadabbur/%s.json", id) }
            .getOrNull()
    }

    fun loadTahqiqIndex(context: Context): List<TahqiqIndexEntry> {
        tahqiqIndexCache?.let { return it }
        return synchronized(this) {
            tahqiqIndexCache?.let { return@synchronized it }
            val parsed = readAssetText(context, "knowledge/tahqiq_index.json")
                ?.let { raw ->
                    runCatching { json.decodeFromString<TahqiqIndex>(raw).items }
                        .onFailure { Timber.e(it, "Failed to parse tahqiq_index.json") }
                        .getOrNull()
                }
                ?: emptyList()
            tahqiqIndexCache = parsed
            parsed
        }
    }

    fun loadTahqiq(context: Context, id: String): Tahqiq? {
        if (id.isBlank()) return null
        val raw = readAssetText(context, "knowledge/tahqiq/$id.json") ?: return null
        return runCatching { json.decodeFromString<Tahqiq>(raw) }
            .onFailure { Timber.e(it, "Failed to parse tahqiq/%s.json", id) }
            .getOrNull()
    }

    fun loadJourneyIndex(context: Context): List<JourneyIndexEntry> {
        journeyIndexCache?.let { return it }
        return synchronized(this) {
            journeyIndexCache?.let { return@synchronized it }
            val parsed = readAssetText(context, "knowledge/journeys_index.json")
                ?.let { raw ->
                    runCatching { json.decodeFromString<JourneyIndex>(raw).items }
                        .onFailure { Timber.e(it, "Failed to parse journeys_index.json") }
                        .getOrNull()
                }
                ?: emptyList()
            journeyIndexCache = parsed
            parsed
        }
    }

    fun loadJourney(context: Context, id: String): Journey? {
        if (id.isBlank()) return null
        val raw = readAssetText(context, "knowledge/journeys/$id.json") ?: return null
        return runCatching { json.decodeFromString<Journey>(raw) }
            .onFailure { Timber.e(it, "Failed to parse journeys/%s.json", id) }
            .getOrNull()
    }

    fun loadWaqfaIndex(context: Context): List<Waqfa> {
        waqfaIndexCache?.let { return it }
        return synchronized(this) {
            waqfaIndexCache?.let { return@synchronized it }
            val parsed = readAssetText(context, "knowledge/waqfa_index.json")
                ?.let { raw ->
                    runCatching { json.decodeFromString<WaqfaIndex>(raw).items }
                        .onFailure { Timber.e(it, "Failed to parse waqfa_index.json") }
                        .getOrNull()
                }
                ?: emptyList()
            waqfaIndexCache = parsed
            parsed
        }
    }

    fun loadWaqfa(context: Context, id: String): Waqfa? {
        if (id.isBlank()) return null
        loadWaqfaIndex(context).firstOrNull { it.id == id }?.let { return it }
        val candidates = listOf(
            "knowledge/waqfa/$id.json",
            "knowledge/tadabbur/waqfa/$id.json"
        )
        for (path in candidates) {
            val raw = readAssetText(context, path) ?: continue
            val parsed = runCatching { json.decodeFromString<Waqfa>(raw) }
                .onFailure { Timber.e(it, "Failed to parse %s", path) }
                .getOrNull()
            if (parsed != null) return parsed
        }
        return null
    }

    fun tadabbursForSurah(context: Context, surahNumber: Int): List<TadabburIndexEntry> {
        return loadTadabburIndex(context).filter { surahNumber in it.surahRefs }
    }

    fun waqfaForSurah(context: Context, surahNumber: Int): Waqfa? {
        return loadWaqfaIndex(context).firstOrNull { it.surah == surahNumber }
    }

    fun searchAll(context: Context, query: String): List<KnowledgeSearchItem> {
        val needle = query.trim().lowercase()
        if (needle.isBlank()) return emptyList()

        val tadabburMatches = loadTadabburIndex(context)
            .filter { entry ->
                entry.title.lowercase().contains(needle) ||
                    entry.subtitle.lowercase().contains(needle) ||
                    entry.category.lowercase().contains(needle) ||
                    entry.tags.any { it.lowercase().contains(needle) } ||
                    entry.keywordsAr.any { it.lowercase().contains(needle) }
            }
            .map { KnowledgeSearchItem.TadabburMatch(it) }

        val tahqiqMatches = loadTahqiqIndex(context)
            .filter { entry ->
                entry.title.lowercase().contains(needle) ||
                    entry.category.lowercase().contains(needle) ||
                    entry.tags.any { it.lowercase().contains(needle) } ||
                    entry.keywordsAr.any { it.lowercase().contains(needle) }
            }
            .map { KnowledgeSearchItem.TahqiqMatch(it) }

        val sukunMatches = SukunLoader.search(context, query)
            .map { KnowledgeSearchItem.SukunMatch(it) }

        val journeyMatches = loadJourneyIndex(context)
            .filter { entry ->
                entry.title.lowercase().contains(needle) ||
                    entry.subtitle.lowercase().contains(needle) ||
                    entry.tags.any { it.lowercase().contains(needle) } ||
                    entry.keywordsAr.any { it.lowercase().contains(needle) }
            }
            .map { KnowledgeSearchItem.JourneyMatch(it) }

        val waqfaMatches = loadWaqfaIndex(context)
            .filter { entry ->
                entry.shortTextAr.lowercase().contains(needle) ||
                    entry.refAr.lowercase().contains(needle) ||
                    entry.hashtags.any { it.lowercase().contains(needle) }
            }
            .map { KnowledgeSearchItem.WaqfaMatch(it) }

        return tadabburMatches + tahqiqMatches + sukunMatches + journeyMatches + waqfaMatches
    }

    fun relatedForTadabbur(
        context: Context,
        tadabbur: Tadabbur,
        limit: Int = 3
    ): List<KnowledgeSearchItem> {
        val tokens = (tadabbur.tags + tadabbur.keywordsAr + tadabbur.category)
            .map { it.trim().lowercase() }
            .filter { it.isNotBlank() }
            .toSet()
        return rankRelatedCandidates(
            context = context,
            excludeType = "tadabbur",
            excludeId = tadabbur.id,
            matchTokens = tokens,
            surahRefs = tadabbur.surahRefs.toSet(),
            limit = limit
        )
    }

    fun relatedForTahqiq(
        context: Context,
        tahqiq: Tahqiq,
        limit: Int = 3
    ): List<KnowledgeSearchItem> {
        val tokens = (tahqiq.tags + tahqiq.keywordsAr + tahqiq.category)
            .map { it.trim().lowercase() }
            .filter { it.isNotBlank() }
            .toSet()
        return rankRelatedCandidates(
            context = context,
            excludeType = "tahqiq",
            excludeId = tahqiq.id,
            matchTokens = tokens,
            surahRefs = emptySet(),
            limit = limit
        )
    }

    fun relatedForSukun(
        context: Context,
        sukun: SukunEntry,
        limit: Int = 3
    ): List<KnowledgeSearchItem> {
        val tokens = (sukun.tagsAr + sukun.keywordsAr + sukun.categoryAr)
            .map { it.trim().lowercase() }
            .filter { it.isNotBlank() }
            .toSet()
        return rankRelatedCandidates(
            context = context,
            excludeType = "sukun",
            excludeId = sukun.id,
            matchTokens = tokens,
            surahRefs = emptySet(),
            limit = limit
        )
    }

    private fun rankRelatedCandidates(
        context: Context,
        excludeType: String,
        excludeId: String,
        matchTokens: Set<String>,
        surahRefs: Set<Int>,
        limit: Int
    ): List<KnowledgeSearchItem> {
        val scored = mutableListOf<Pair<Int, KnowledgeSearchItem>>()

        loadTadabburIndex(context).forEach { entry ->
            if (excludeType == "tadabbur" && entry.id == excludeId) return@forEach
            val overlap = (entry.tags + entry.keywordsAr + entry.category)
                .count { it.trim().lowercase() in matchTokens }
            val surahOverlap = entry.surahRefs.count { it in surahRefs } * 3
            val score = overlap + surahOverlap
            if (score > 0) scored += score to KnowledgeSearchItem.TadabburMatch(entry)
        }

        loadTahqiqIndex(context).forEach { entry ->
            if (excludeType == "tahqiq" && entry.id == excludeId) return@forEach
            val score = (entry.tags + entry.keywordsAr + entry.category)
                .count { it.trim().lowercase() in matchTokens }
            if (score > 0) scored += score to KnowledgeSearchItem.TahqiqMatch(entry)
        }

        SukunLoader.loadIndex(context).forEach { entry ->
            if (excludeType == "sukun" && entry.id == excludeId) return@forEach
            val score = (entry.tagsAr + entry.keywordsAr + entry.categoryAr)
                .count { it.trim().lowercase() in matchTokens }
            if (score > 0) scored += score to KnowledgeSearchItem.SukunMatch(entry)
        }

        loadJourneyIndex(context).forEach { entry ->
            val score = (entry.tags + entry.keywordsAr)
                .count { it.trim().lowercase() in matchTokens }
            if (score > 0) scored += score to KnowledgeSearchItem.JourneyMatch(entry)
        }

        return scored
            .sortedByDescending { it.first }
            .map { it.second }
            .take(limit)
    }

    fun totalKnowledgeCount(context: Context): Int {
        return loadTadabburIndex(context).size +
            loadTahqiqIndex(context).size +
            loadJourneyIndex(context).size +
            SukunLoader.loadIndex(context).size
    }

    internal fun clearCacheForTests() {
        synchronized(this) {
            tadabburIndexCache = null
            tahqiqIndexCache = null
            journeyIndexCache = null
            waqfaIndexCache = null
        }
    }

    private fun readAssetText(context: Context, path: String): String? {
        return runCatching {
            context.assets.open(path).bufferedReader(Charsets.UTF_8).use { it.readText() }
        }.onFailure {
            Timber.w("Knowledge asset not found or unreadable: %s", path)
        }.getOrNull()
    }
}
