package com.logicart.sakinah.core.audio

import android.content.Context
import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlin.random.Random

object FlexibleStringSerializer : KSerializer<String> {
    override val descriptor: SerialDescriptor =
        PrimitiveSerialDescriptor("FlexibleString", PrimitiveKind.STRING)

    override fun serialize(encoder: Encoder, value: String) {
        encoder.encodeString(value)
    }

    override fun deserialize(decoder: Decoder): String {
        return if (decoder is JsonDecoder) {
            when (val element = decoder.decodeJsonElement()) {
                is JsonNull -> ""
                is JsonPrimitive -> element.contentOrNull.orEmpty()
                else -> element.toString()
            }
        } else {
            decoder.decodeString()
        }
    }
}

@Serializable
data class QuranRandomClip(
    val file: String,
    @Serializable(with = FlexibleStringSerializer::class)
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
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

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
