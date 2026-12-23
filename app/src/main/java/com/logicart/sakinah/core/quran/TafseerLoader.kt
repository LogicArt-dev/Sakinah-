package com.logicart.sakinah.core.quran

import android.content.Context
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonObject
import timber.log.Timber
import java.util.concurrent.ConcurrentHashMap

/**
 * Loads and caches the merged offline Tafseer Muyassar JSON (Format A: {"surah:ayah": "text"})
 * from assets/tafseer/muyassar.json for O(1) lookup by surah and ayah number.
 */
object TafseerLoader {
    private const val ASSET_PATH = "tafseer/muyassar.json"

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    @Volatile
    private var cachedMap: ConcurrentHashMap<String, String>? = null

    @Volatile
    private var loaded: Boolean = false

    fun ensureLoaded(context: Context) {
        if (loaded) return
        synchronized(this) {
            if (loaded) return
            try {
                val raw = context.assets.open(ASSET_PATH)
                    .bufferedReader(Charsets.UTF_8)
                    .use { it.readText() }
                cachedMap = parseToMap(raw)
                loaded = true
                Timber.d("Tafseer loaded: %d entries", cachedMap?.size ?: 0)
            } catch (e: Exception) {
                Timber.e(e, "Failed to load tafseer from %s", ASSET_PATH)
                cachedMap = ConcurrentHashMap()
                loaded = true
            }
        }
    }

    private fun parseToMap(rawJson: String): ConcurrentHashMap<String, String> {
        val root = json.parseToJsonElement(rawJson).jsonObject
        val map = ConcurrentHashMap<String, String>(root.size)
        root.forEach { (key, value) ->
            val content = (value as? JsonPrimitive)?.content?.trim().orEmpty()
            if (content.isNotEmpty()) {
                map[key] = content
            }
        }
        return map
    }

    fun getTafseer(context: Context, surahNumber: Int, ayahNumber: Int): String? {
        ensureLoaded(context)
        return cachedMap?.get("$surahNumber:$ayahNumber")
    }

    fun getCount(context: Context): Int {
        ensureLoaded(context)
        return cachedMap?.size ?: 0
    }
}
