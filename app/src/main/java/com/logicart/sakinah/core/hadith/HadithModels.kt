package com.logicart.sakinah.core.hadith

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class NawawiHadith(
    val number: Int,
    val arabic: String,
    @SerialName("translation_en") val translationEn: String = "",
    @SerialName("narrator_ar") val narratorAr: String = "",
    @SerialName("narrator_en") val narratorEn: String = "",
    @SerialName("reference_ar") val referenceAr: String = ""
)

@Serializable
data class NawawiFile(val hadiths: List<NawawiHadith>)

@Serializable
data class QudsiHadith(
    val number: Int,
    val arabic: String,
    @SerialName("translation_en") val translationEn: String = "",
    @SerialName("reference_ar") val referenceAr: String = ""
)

@Serializable
data class QudsiFile(val hadiths: List<QudsiHadith>)

@Serializable
data class RiyadChapter(
    val id: Int,
    @SerialName("title_ar") val titleAr: String,
    @SerialName("title_en") val titleEn: String = ""
)

@Serializable
data class RiyadHadith(
    val number: Int,
    val arabic: String,
    @SerialName("translation_en") val translationEn: String = "",
    @SerialName("chapter_id") val chapterId: Int,
    @SerialName("reference_ar") val referenceAr: String = ""
)

@Serializable
data class RiyadFile(
    val chapters: List<RiyadChapter>,
    val hadiths: List<RiyadHadith>
)

@Serializable
data class SahihChapter(
    val id: Int,
    @SerialName("title_en") val titleEn: String = ""
)

@Serializable
data class SahihHadith(
    val id: Int,
    val number: Int,
    val book: Int = 0,
    val arabic: String,
    val grade: String = "",
    @SerialName("grade_source") val gradeSource: String = ""
)

@Serializable
data class SahihCollectionFile(
    @SerialName("collection_ar") val collectionAr: String = "",
    @SerialName("collection_en") val collectionEn: String = "",
    val chapters: List<SahihChapter> = emptyList(),
    val hadiths: List<SahihHadith> = emptyList()
)
