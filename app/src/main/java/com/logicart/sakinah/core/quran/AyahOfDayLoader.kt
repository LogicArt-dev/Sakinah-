package com.logicart.sakinah.core.quran

import android.content.Context
import kotlinx.serialization.json.Json

object AyahOfDayLoader {
    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    @Volatile
    private var cached: List<AyahOfDay>? = null

    fun loadAll(context: Context): List<AyahOfDay> {
        cached?.let { return it }
        return synchronized(this) {
            cached?.let { return@synchronized it }
            val text = context.applicationContext.assets.open("quran/ayah_of_day.json")
                .bufferedReader().use { it.readText() }
            val list = json.decodeFromString<AyahOfDayFile>(text).entries.sortedBy { it.id }
            cached = list
            list
        }
    }

    fun todayAyah(context: Context, dayOfYear: Int): AyahOfDay? {
        val all = loadAll(context)
        if (all.isEmpty()) return null
        val idx = ((dayOfYear - 1).coerceAtLeast(0)) % all.size
        return all[idx]
    }

    fun resolve(context: Context, meta: AyahOfDay): ResolvedAyahOfDay? {
        val surah = QuranDataLoader.getSurah(context, meta.surah) ?: return null
        val ayah = surah.ayahs.firstOrNull { it.number == meta.ayah } ?: return null
        return ResolvedAyahOfDay(
            meta = meta,
            surahNameAr = surah.name,
            surahNameLatin = surah.nameLatin,
            ayahText = ayah.text,
            translationEn = ""
        )
    }
}
