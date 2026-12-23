package com.logicart.sakinah.core.quran

import android.content.Context
import kotlinx.serialization.json.Json

object QuranDataLoader {
    private const val QURAN_ASSET_PATH = "quran/quran.json"

    private val json = Json { ignoreUnknownKeys = true }

    @Volatile
    private var cached: List<QuranSurah>? = null

    fun loadAll(context: Context): List<QuranSurah> {
        cached?.let { return it }
        synchronized(this) {
            cached?.let { return it }
            val text = context.applicationContext.assets.open(QURAN_ASSET_PATH)
                .bufferedReader().use { it.readText() }
            val surahs = json.decodeFromString<List<QuranSurah>>(text)
            cached = surahs
            return surahs
        }
    }

    fun getSurah(context: Context, number: Int): QuranSurah? {
        return loadAll(context).firstOrNull { it.number == number }
    }
}
