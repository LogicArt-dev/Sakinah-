package com.logicart.sakinah.core.quran

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class QuranSurah(
    @SerialName("id") val number: Int,
    val name: String,
    @SerialName("transliteration") val nameLatin: String,
    val type: String = "",
    @SerialName("total_verses") val ayahCount: Int,
    @SerialName("verses") val ayahs: List<QuranAyah>
)

@Serializable
data class QuranAyah(
    @SerialName("id") val number: Int,
    val text: String
)
