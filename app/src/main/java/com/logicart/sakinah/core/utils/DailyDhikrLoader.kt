package com.logicart.sakinah.core.utils

import android.content.Context
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class DailyDhikrItem(
    val arabic: String,
    val meaning_en: String
)

@Serializable
data class DailyDhikrFile(val items: List<DailyDhikrItem>)

object DailyDhikrLoader {
    private val json = Json { ignoreUnknownKeys = true }

    @Volatile
    private var cached: List<DailyDhikrItem>? = null

    fun load(context: Context): List<DailyDhikrItem> {
        cached?.let { return it }
        val text = context.assets.open("dhikr/daily_dhikr.json")
            .bufferedReader().use { it.readText() }
        val list = json.decodeFromString<DailyDhikrFile>(text).items
        cached = list
        return list
    }

    fun todayItem(context: Context, dayOfYear: Int): DailyDhikrItem {
        val all = load(context)
        val idx = ((dayOfYear - 1).coerceAtLeast(0)) % all.size
        return all[idx]
    }
}
