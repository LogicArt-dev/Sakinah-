package com.logicart.sakinah.core.history

import android.content.Context
import kotlinx.serialization.json.Json

object HistoryLoader {
    private val json = Json { ignoreUnknownKeys = true; isLenient = true }
    @Volatile private var cache: List<HistoryCategory>? = null

    fun loadAll(context: Context): List<HistoryCategory> {
        cache?.let { return it }
        return synchronized(this) {
            cache?.let { return@synchronized it }
            val text = context.assets.open("history/history.json")
                .bufferedReader().use { it.readText() }
            val list = json.decodeFromString<HistoryFile>(text).categories
            cache = list
            list
        }
    }

    fun getCategory(context: Context, id: String): HistoryCategory? =
        loadAll(context).firstOrNull { it.id == id }

    fun getArticle(context: Context, categoryId: String, articleId: String): HistoryArticle? =
        getCategory(context, categoryId)?.articles?.firstOrNull { it.id == articleId }
}
