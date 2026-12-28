package com.logicart.sakinah.core.history

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class HistoryArticle(
    val id: String,
    @SerialName("title_ar") val titleAr: String,
    @SerialName("title_en") val titleEn: String,
    @SerialName("era_ar") val eraAr: String = "",
    @SerialName("era_en") val eraEn: String = "",
    @SerialName("country_ar") val countryAr: String = "",
    @SerialName("country_en") val countryEn: String = "",
    @SerialName("tags_ar") val tagsAr: List<String> = emptyList(),
    @SerialName("body_ar") val bodyAr: String,
    @SerialName("body_en") val bodyEn: String = "",
    @SerialName("source_ar") val sourceAr: String = "",
    @SerialName("source_en") val sourceEn: String = ""
)

@Serializable
data class HistoryCategory(
    val id: String,
    @SerialName("title_ar") val titleAr: String,
    @SerialName("title_en") val titleEn: String,
    val icon: String = "",
    @SerialName("description_ar") val descriptionAr: String = "",
    @SerialName("description_en") val descriptionEn: String = "",
    val articles: List<HistoryArticle>
)

@Serializable
data class HistoryFile(
    val categories: List<HistoryCategory>
)
