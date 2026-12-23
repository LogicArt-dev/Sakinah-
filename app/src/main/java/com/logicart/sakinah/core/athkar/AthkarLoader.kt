package com.logicart.sakinah.core.athkar

import android.content.Context
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.util.concurrent.ConcurrentHashMap

@Serializable
data class AthkarCategory(
    val id: String,
    val title_ar: String,
    val title_en: String,
    val icon: String,
    val description_ar: String,
    val description_en: String,
    val file: String
)

@Serializable
data class AthkarCategoriesFile(val categories: List<AthkarCategory>)

@Serializable
data class AthkarItem(
    val id: String,
    val arabic: String,
    val transliteration: String = "",
    val translation_en: String = "",
    val count: Int,
    val reference: String
)

@Serializable
data class AthkarFile(val id: String, val items: List<AthkarItem>)

object AthkarLoader {
    private val json = Json { ignoreUnknownKeys = true }

    @Volatile
    private var cachedCategories: List<AthkarCategory>? = null
    private val cachedFiles = ConcurrentHashMap<String, AthkarFile>()

    fun loadCategories(context: Context): List<AthkarCategory> {
        cachedCategories?.let { return it }
        val text = context.assets.open("athkar/categories.json")
            .bufferedReader().use { it.readText() }
        val file = json.decodeFromString<AthkarCategoriesFile>(text)
        cachedCategories = file.categories
        return file.categories
    }

    fun loadCategory(context: Context, category: AthkarCategory): AthkarFile {
        cachedFiles[category.id]?.let { return it }
        val text = context.assets.open("athkar/${category.file}")
            .bufferedReader().use { it.readText() }
        val parsed = json.decodeFromString<AthkarFile>(text)
        cachedFiles[category.id] = parsed
        return parsed
    }
}
