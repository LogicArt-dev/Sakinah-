package com.logicart.sakinah.core.stories

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class Story(
    val id: String,
    @SerialName("title_ar") val titleAr: String,
    @SerialName("title_en") val titleEn: String,
    @SerialName("subtitle_ar") val subtitleAr: String = "",
    @SerialName("subtitle_en") val subtitleEn: String = "",
    @SerialName("source_ar") val sourceAr: String = "",
    @SerialName("source_en") val sourceEn: String = "",
    @SerialName("body_ar") val bodyAr: String,
    @SerialName("body_en") val bodyEn: String = "",
    val category: String = "prophet"
)

@Serializable
data class StoryFile(val stories: List<Story>)
