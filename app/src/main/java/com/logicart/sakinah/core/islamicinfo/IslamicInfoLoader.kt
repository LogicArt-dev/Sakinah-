package com.logicart.sakinah.core.islamicinfo

import android.content.Context
import kotlinx.serialization.json.Json

object IslamicInfoLoader {
    private val json = Json { ignoreUnknownKeys = true; isLenient = true }
    @Volatile private var cache: List<IslamicInfoCategory>? = null

    fun loadAll(context: Context): List<IslamicInfoCategory> {
        cache?.let { return it }
        return synchronized(this) {
            cache?.let { return@synchronized it }
            val text = context.assets.open("islamic_info/info.json")
                .bufferedReader().use { it.readText() }
            val categories = json.decodeFromString<IslamicInfoFile>(text).categories
            cache = categories
            categories
        }
    }

    fun getCategory(context: Context, categoryId: String): IslamicInfoCategory? =
        loadAll(context).firstOrNull { it.id == categoryId }

    fun getArticle(
        context: Context,
        categoryId: String,
        articleId: String
    ): Pair<IslamicInfoCategory, IslamicInfoArticle>? {
        val category = getCategory(context, categoryId) ?: return null
        val article = category.articles.firstOrNull { it.id == articleId } ?: return null
        return category to article
    }

    fun findCategoryForArticle(context: Context, articleId: String): String? =
        loadAll(context).firstOrNull { cat -> cat.articles.any { it.id == articleId } }?.id
}
