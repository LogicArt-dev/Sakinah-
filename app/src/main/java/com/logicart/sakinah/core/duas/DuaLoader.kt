package com.logicart.sakinah.core.duas

import android.content.Context
import kotlinx.serialization.json.Json

object DuaLoader {
    private val json = Json { ignoreUnknownKeys = true; isLenient = true }
    private val arabicDiacriticsRegex = Regex("[\\u0610-\\u061A\\u064B-\\u065F\\u0670\\u06D6-\\u06ED]")
    @Volatile private var cache: List<DuaCategory>? = null

    fun loadAll(context: Context): List<DuaCategory> {
        cache?.let { return it }
        return synchronized(this) {
            cache?.let { return@synchronized it }
            val text = context.assets.open("duas/duas.json")
                .bufferedReader().use { it.readText() }
            val categories = json.decodeFromString<DuasFile>(text).categories
            cache = categories
            categories
        }
    }

    fun getCategory(context: Context, categoryId: String): DuaCategory? =
        loadAll(context).firstOrNull { it.id == categoryId }

    fun getDua(context: Context, categoryId: String, duaId: String): Pair<DuaCategory, Dua>? {
        val category = getCategory(context, categoryId) ?: return null
        val dua = category.duas.firstOrNull { it.id == duaId } ?: return null
        return category to dua
    }

    fun searchAll(context: Context, query: String): List<Dua> =
        searchAllWithCategory(context, query).map { it.second }

    fun searchAllWithCategory(context: Context, query: String): List<Pair<DuaCategory, Dua>> {
        val q = query.trim()
        if (q.isEmpty()) return emptyList()
        val normalizedQ = stripDiacritics(q)
        return loadAll(context).flatMap { category ->
            category.duas
                .filter { dua -> matches(dua, q, normalizedQ) }
                .map { dua -> category to dua }
        }
    }

    private fun matches(dua: Dua, query: String, normalizedQuery: String): Boolean {
        if (dua.titleAr.contains(query, ignoreCase = true) ||
            dua.titleEn.contains(query, ignoreCase = true) ||
            dua.arabic.contains(query, ignoreCase = true) ||
            dua.transliteration.contains(query, ignoreCase = true) ||
            dua.translationEn.contains(query, ignoreCase = true) ||
            dua.contextAr.contains(query, ignoreCase = true) ||
            dua.contextEn.contains(query, ignoreCase = true)
        ) {
            return true
        }
        return stripDiacritics(dua.arabic).contains(normalizedQuery, ignoreCase = true) ||
            stripDiacritics(dua.titleAr).contains(normalizedQuery, ignoreCase = true) ||
            stripDiacritics(dua.contextAr).contains(normalizedQuery, ignoreCase = true)
    }

    private fun stripDiacritics(text: String): String =
        arabicDiacriticsRegex.replace(text, "")
}
