package com.logicart.sakinah.core.knowledge

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class JourneyVerseRef(
    val surah: Int,
    val ayah: Int,
    @SerialName("surah_name") val surahName: String = "",
    @SerialName("text_ar") val textAr: String = ""
)

@Serializable
data class JourneyDay(
    val day: Int,
    val title: String,
    val content: String = "",
    val verses: List<JourneyVerseRef> = emptyList(),
    @SerialName("reflection_question") val reflectionQuestion: String = "",
    val dua: String = "",
    @SerialName("tadabbur_id") val tadabburId: String? = null
)

@Serializable
data class JourneyIndexEntry(
    val id: String,
    val title: String,
    val subtitle: String = "",
    @SerialName("days_count") val daysCount: Int = 0,
    val icon: String = "route",
    val tags: List<String> = emptyList(),
    @SerialName("keywords_ar") val keywordsAr: List<String> = emptyList()
)

@Serializable
data class JourneyIndex(
    val items: List<JourneyIndexEntry> = emptyList()
)

@Serializable
data class Journey(
    val id: String,
    val title: String,
    val subtitle: String = "",
    @SerialName("days_count") val daysCount: Int = 0,
    val days: List<JourneyDay> = emptyList()
)
