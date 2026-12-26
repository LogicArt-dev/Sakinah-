package com.logicart.sakinah.core.ruqyah

import android.content.Context
import com.logicart.sakinah.core.quran.QuranDataLoader
import com.logicart.sakinah.core.utils.ArabicNumerals
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class RuqyahSectionSpec(
    val id: Int,
    @SerialName("title_ar") val titleAr: String,
    @SerialName("title_en") val titleEn: String,
    @SerialName("surah_number") val surahNumber: Int? = null,
    @SerialName("ayah_start") val ayahStart: Int? = null,
    @SerialName("ayah_end") val ayahEnd: Int? = null,
    @SerialName("custom_text_ar") val customTextAr: String? = null,
    @SerialName("custom_text_en") val customTextEn: String? = null
)

data class RuqyahSection(
    val id: Int,
    val titleAr: String,
    val titleEn: String,
    val referenceAr: String,
    val referenceEn: String,
    val bodyAr: String,
    val bodyEn: String?
)

object RuqyahTextLoader {
    const val RUQYAH_TEXT_ASSET_PATH = "ruqyah/ruqyah_text.json"
    private val json = Json { ignoreUnknownKeys = true }

    fun parseSpecs(jsonString: String): List<RuqyahSectionSpec> {
        return runCatching { json.decodeFromString<List<RuqyahSectionSpec>>(jsonString) }
            .getOrDefault(emptyList())
    }

    fun loadSections(context: Context): List<RuqyahSection> {
        val raw = runCatching {
            context.applicationContext.assets.open(RUQYAH_TEXT_ASSET_PATH)
                .bufferedReader().use { it.readText() }
        }.getOrNull() ?: return emptyList()

        val specs = parseSpecs(raw)
        if (specs.isEmpty()) return emptyList()

        val surahsByNumber = runCatching {
            QuranDataLoader.loadAll(context).associateBy { it.number }
        }.getOrDefault(emptyMap())

        return specs.map { spec ->
            val surahNum = spec.surahNumber
            val start = spec.ayahStart ?: 1
            val end = spec.ayahEnd ?: start
            val surah = surahNum?.let { surahsByNumber[it] }

            if (surah != null) {
                val ayahs = surah.ayahs.filter { it.number in start..end }
                val verseText = ayahs.joinToString(" ") { ayah ->
                    "${ayah.text} ﴿${ArabicNumerals.toArabicIndic(ayah.number)}﴾"
                }
                val refAr = if (start == end) {
                    "سورة ${surah.name} - آية ${ArabicNumerals.toArabicIndic(start)}"
                } else {
                    "سورة ${surah.name} - الآيات ${ArabicNumerals.toArabicIndic(start)}-${ArabicNumerals.toArabicIndic(end)}"
                }
                val refEn = if (start == end) {
                    "${surah.nameLatin} (${surah.number}:$start)"
                } else {
                    "${surah.nameLatin} (${surah.number}:$start-$end)"
                }
                RuqyahSection(
                    id = spec.id,
                    titleAr = spec.titleAr,
                    titleEn = spec.titleEn,
                    referenceAr = refAr,
                    referenceEn = refEn,
                    bodyAr = verseText,
                    bodyEn = spec.customTextEn
                )
            } else {
                RuqyahSection(
                    id = spec.id,
                    titleAr = spec.titleAr,
                    titleEn = spec.titleEn,
                    referenceAr = spec.titleAr,
                    referenceEn = spec.titleEn,
                    bodyAr = spec.customTextAr.orEmpty(),
                    bodyEn = spec.customTextEn
                )
            }
        }
    }
}
