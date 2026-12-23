package com.logicart.sakinah.core.islamicinfo

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class IslamicInfoFile(
    val categories: List<IslamicInfoCategory>
)

@Serializable
data class IslamicInfoCategory(
    val id: String,
    @SerialName("title_ar") val titleAr: String,
    @SerialName("title_en") val titleEn: String,
    val icon: String = "info",
    @SerialName("description_ar") val descriptionAr: String = "",
    @SerialName("description_en") val descriptionEn: String = "",
    val articles: List<IslamicInfoArticle> = emptyList()
)

@Serializable
data class IslamicInfoArticle(
    val id: String,
    @SerialName("title_ar") val titleAr: String,
    @SerialName("title_en") val titleEn: String,
    @SerialName("body_ar") val bodyAr: String,
    @SerialName("body_en") val bodyEn: String,
    @SerialName("reference_ar") val referenceAr: String
)
