package com.logicart.sakinah.core.knowledge

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class TadabburBlock(
    val type: String, // "paragraph" | "verse" | "hadith" | "bullets" | "numbered" | "callout" | "subsection" | "quote" | "dua"
    val text: String = "",
    val surah: Int? = null,
    val ayah: Int? = null,
    @SerialName("surah_name") val surahName: String? = null,
    val source: String? = null,
    val items: List<String> = emptyList(),
    @SerialName("callout_type") val calloutType: String? = null, // "lesson" | "warning" | "nudge" | "info"
    val title: String? = null,
    val style: String? = null, // e.g., "literary"
    val blocks: List<TadabburBlock> = emptyList()
)

@Serializable
data class TadabburSection(
    val type: String, // "hook" | "section" | "closing"
    val title: String = "",
    val blocks: List<TadabburBlock> = emptyList()
)

@Serializable
data class TadabburIndexEntry(
    val id: String,
    val title: String,
    val subtitle: String = "",
    val category: String = "",
    val icon: String = "menu_book",
    @SerialName("surah_refs") val surahRefs: List<Int> = emptyList(),
    @SerialName("reading_time_min") val readingTimeMin: Int = 5,
    val tags: List<String> = emptyList(),
    @SerialName("keywords_ar") val keywordsAr: List<String> = emptyList()
)

@Serializable
data class TadabburIndex(
    val items: List<TadabburIndexEntry> = emptyList()
)

@Serializable
data class Tadabbur(
    val id: String,
    val title: String,
    val subtitle: String = "",
    val category: String = "",
    @SerialName("surah_refs") val surahRefs: List<Int> = emptyList(),
    @SerialName("reading_time_min") val readingTimeMin: Int = 5,
    val tags: List<String> = emptyList(),
    @SerialName("keywords_ar") val keywordsAr: List<String> = emptyList(),
    val sections: List<TadabburSection> = emptyList(),
    @SerialName("closing_dua") val closingDua: String = "",
    @SerialName("source_list_ar") val sourceListAr: List<String> = emptyList(),
    val hashtags: List<String> = emptyList()
)
