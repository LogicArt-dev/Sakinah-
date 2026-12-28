package com.logicart.sakinah.core.knowledge

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
enum class TahqiqVerdict {
    AUTHENTIC,
    FAMOUS,
    DISPUTED,
    WEAK,
    MIXED,
    FABRICATED
}

@Serializable
data class TahqiqVerseRef(
    val surah: Int,
    val ayah: Int,
    @SerialName("surah_name") val surahName: String = "",
    @SerialName("text_ar") val textAr: String = ""
)

@Serializable
data class TahqiqItem(
    val label: String,
    val value: String,
    val verdict: TahqiqVerdict = TahqiqVerdict.AUTHENTIC,
    val note: String = "",
    val verse: TahqiqVerseRef? = null
)

@Serializable
data class TahqiqSection(
    val heading: String,
    val items: List<TahqiqItem> = emptyList(),
    val note: String = ""
)

@Serializable
data class TahqiqIndexEntry(
    val id: String,
    val title: String,
    val category: String = "",
    val verdict: TahqiqVerdict = TahqiqVerdict.AUTHENTIC,
    @SerialName("reading_time_min") val readingTimeMin: Int = 4,
    val tags: List<String> = emptyList(),
    @SerialName("keywords_ar") val keywordsAr: List<String> = emptyList()
)

@Serializable
data class TahqiqIndex(
    val items: List<TahqiqIndexEntry> = emptyList()
)

@Serializable
data class Tahqiq(
    val id: String,
    val title: String,
    val category: String = "",
    val verdict: TahqiqVerdict = TahqiqVerdict.AUTHENTIC,
    @SerialName("reading_time_min") val readingTimeMin: Int = 4,
    val tags: List<String> = emptyList(),
    @SerialName("keywords_ar") val keywordsAr: List<String> = emptyList(),
    val claim: String = "",
    val intro: String = "",
    val sections: List<TahqiqSection> = emptyList(),
    @SerialName("key_points") val keyPoints: List<String> = emptyList(),
    val closing: String = "",
    val sources: List<String> = emptyList(),
    @SerialName("source_list_ar") val sourceListAr: List<String> = emptyList(),
    val hashtags: List<String> = emptyList()
) {
    fun resolvedSources(): List<String> = (sources + sourceListAr).distinct()
}
