package com.logicart.sakinah.core.location

import android.content.Context
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlin.math.abs

@Serializable
data class City(
    val id: Int,
    val name_ar: String,
    val name_en: String,
    val country_ar: String,
    val country_en: String,
    val lat: Double,
    val lng: Double
)

@Serializable
data class CitiesFile(val cities: List<City>)

object CitiesLoader {
    private val json = Json { ignoreUnknownKeys = true }
    private val tashkeelRegex = Regex("[\u064B-\u0652\u0670]")

    @Volatile
    private var cached: List<City>? = null

    fun loadAll(context: Context): List<City> {
        cached?.let { return it }
        synchronized(this) {
            cached?.let { return it }
            val text = context.assets.open("locations/cities.json")
                .bufferedReader().use { it.readText() }
            val file = json.decodeFromString<CitiesFile>(text)
            cached = file.cities
            return file.cities
        }
    }

    /**
     * Search across Arabic name, English name, country_ar, country_en.
     * Case-insensitive for English. Normalizes Arabic diacritics and letter variants.
     */
    fun search(context: Context, query: String): List<City> {
        val all = loadAll(context)
        val q = query.trim().lowercase()
        if (q.isEmpty()) return all
        val qNorm = normalizeArabic(q)
        return all.filter { city ->
            val fields = listOf(
                city.name_ar,
                city.name_en.lowercase(),
                city.country_ar,
                city.country_en.lowercase()
            )
            fields.any { field ->
                normalizeArabic(field.lowercase()).contains(qNorm)
            }
        }
    }

    private fun normalizeArabic(text: String): String {
        return text
            .replace(tashkeelRegex, "")
            .replace("أ", "ا")
            .replace("إ", "ا")
            .replace("آ", "ا")
            .replace("ة", "ه")
            .replace("ى", "ي")
    }

    fun findByCoordinates(
        context: Context,
        lat: Double,
        lng: Double,
        tolerance: Double = 0.5
    ): City? {
        return loadAll(context).minByOrNull { city ->
            abs(city.lat - lat) + abs(city.lng - lng)
        }?.takeIf { city ->
            abs(city.lat - lat) <= tolerance &&
                abs(city.lng - lng) <= tolerance
        }
    }
}
