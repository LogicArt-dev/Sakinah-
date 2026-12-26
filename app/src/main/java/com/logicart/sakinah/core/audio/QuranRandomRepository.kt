package com.logicart.sakinah.core.audio

import android.content.Context
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlin.random.Random

@Serializable
data class QuranRandomClip(
    val file: String,
    val surah: String = "",
    val ayah: Int = 0,
    @SerialName("text_ar") val textAr: String = "",
    @SerialName("text_en") val textEn: String? = null,
    val reciter: String? = null,
    val category: String? = null
)

object QuranRandomRepository {
    const val INDEX_ASSET_PATH = "audio/quran_random/index.json"
    const val AUDIO_DIR = "audio/quran_random"
    private val json = Json { ignoreUnknownKeys = true }

    fun parseIndexJson(raw: String): List<QuranRandomClip> {
        return runCatching { json.decodeFromString<List<QuranRandomClip>>(raw) }
            .getOrDefault(emptyList())
            .filter { it.file.isNotBlank() }
    }

    fun loadClips(context: Context): List<QuranRandomClip> {
        val raw = runCatching {
            context.assets.open(INDEX_ASSET_PATH).bufferedReader().use { it.readText() }
        }.getOrNull() ?: return emptyList()

        val parsed = parseIndexJson(raw)
        if (parsed.isEmpty()) return emptyList()

        val existingFiles = runCatching { context.assets.list(AUDIO_DIR) }.getOrNull().orEmpty().toSet()
        return parsed.filter { clip ->
            val fileName = clip.file.substringAfterLast('/')
            fileName in existingFiles
        }
    }

    fun filterClips(
        clips: List<QuranRandomClip>,
        selectedFilters: Set<String>
    ): List<QuranRandomClip> {
        if (selectedFilters.isEmpty()) return clips
        val filtered = clips.filter { clip ->
            (!clip.category.isNullOrBlank() && clip.category in selectedFilters) ||
                (!clip.reciter.isNullOrBlank() && clip.reciter in selectedFilters)
        }
        return filtered.ifEmpty { clips }
    }

    fun availableFilterTags(clips: List<QuranRandomClip>): List<String> {
        return clips
            .flatMap { listOfNotNull(it.category?.takeIf { c -> c.isNotBlank() }, it.reciter?.takeIf { r -> r.isNotBlank() }) }
            .distinct()
            .sorted()
    }

    fun pickRandomClip(
        clips: List<QuranRandomClip>,
        selectedFilters: Set<String> = emptySet(),
        random: Random = Random.Default
    ): QuranRandomClip? {
        val candidates = filterClips(clips, selectedFilters)
        if (candidates.isEmpty()) return null
        return candidates[random.nextInt(candidates.size)]
    }
}
