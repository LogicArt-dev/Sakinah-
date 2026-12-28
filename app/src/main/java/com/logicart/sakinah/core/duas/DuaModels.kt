package com.logicart.sakinah.core.duas

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class DuasFile(
    val categories: List<DuaCategory>
)

@Serializable
data class DuaCategory(
    val id: String,
    @SerialName("title_ar") val titleAr: String,
    @SerialName("title_en") val titleEn: String,
    val icon: String = "favorite_border",
    @SerialName("description_ar") val descriptionAr: String = "",
    @SerialName("description_en") val descriptionEn: String = "",
    val duas: List<Dua> = emptyList()
)

@Serializable
data class Dua(
    val id: String,
    @SerialName("title_ar") val titleAr: String = "",
    @SerialName("title_en") val titleEn: String = "",
    val arabic: String,
    val transliteration: String = "",
    @SerialName("translation_en") val translationEn: String = "",
    @SerialName("reference_ar") val referenceAr: String = "",
    @SerialName("reference_en") val referenceEn: String = "",
    @SerialName("context_ar") val contextAr: String = "",
    @SerialName("context_en") val contextEn: String = ""
)
