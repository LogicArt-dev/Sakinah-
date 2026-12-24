package com.logicart.sakinah.core.quran

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class AyahOfDay(
    val id: Int,
    val surah: Int,
    val ayah: Int,
    @SerialName("tafsir_ar") val tafsirAr: String,
    @SerialName("tadabbur_ar") val tadabburAr: String,
    @SerialName("tadabbur_en") val tadabburEn: String = ""
)

@Serializable
data class AyahOfDayFile(
    val entries: List<AyahOfDay>
)

data class ResolvedAyahOfDay(
    val meta: AyahOfDay,
    val surahNameAr: String,
    val surahNameLatin: String,
    val ayahText: String,
    val translationEn: String = ""
)
