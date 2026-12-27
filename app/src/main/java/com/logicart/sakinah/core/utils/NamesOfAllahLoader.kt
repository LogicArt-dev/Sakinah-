package com.logicart.sakinah.core.utils

import android.content.Context
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class AllahName(
    val number: Int,
    val arabic: String,
    val transliteration: String,
    val meaning_ar: String,
    val meaning_en: String,
    @SerialName("description_ar") val descriptionAr: String = "",
    @SerialName("description_en") val descriptionEn: String = ""
)

object NamesOfAllahLoader {
    private val json = Json { ignoreUnknownKeys = true }

    @Volatile
    private var cached: List<AllahName>? = null

    fun load(context: Context): List<AllahName> {
        cached?.let { return it }
        val text = context.assets.open("names_of_allah/99_names.json")
            .bufferedReader().use { it.readText() }
        val list = json.decodeFromString<List<AllahName>>(text)
        cached = list
        return list
    }

    /**
     * Rotate by day-of-year. Same name shown all day, changes next day.
     * Uses (dayOfYear - 1) % list.size for 1-indexed feel.
     */
    fun todayName(context: Context, dayOfYear: Int): AllahName {
        val all = load(context)
        val idx = (dayOfYear - 1).coerceAtLeast(0) % all.size
        return all[idx]
    }
}
