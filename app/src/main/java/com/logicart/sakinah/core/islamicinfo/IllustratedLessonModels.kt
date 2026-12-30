package com.logicart.sakinah.core.islamicinfo

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class IllustratedLesson(
    val id: String,
    @SerialName("title_ar") val titleAr: String,
    @SerialName("title_en") val titleEn: String,
    @SerialName("subtitle_ar") val subtitleAr: String = "",
    @SerialName("subtitle_en") val subtitleEn: String = "",
    val icon: String = "menu_book",
    val steps: List<IllustratedStep> = emptyList()
)

@Serializable
data class IllustratedStep(
    @SerialName("step_number") val stepNumber: Int,
    @SerialName("title_ar") val titleAr: String,
    @SerialName("title_en") val titleEn: String,
    @SerialName("description_ar") val descriptionAr: String,
    @SerialName("description_en") val descriptionEn: String,
    @SerialName("dua_ar") val duaAr: String = "",
    @SerialName("dua_en") val duaEn: String = "",
    @SerialName("tip_ar") val tipAr: String = "",
    @SerialName("tip_en") val tipEn: String = "",
    @SerialName("illustration_res_name") val illustrationResName: String
)
