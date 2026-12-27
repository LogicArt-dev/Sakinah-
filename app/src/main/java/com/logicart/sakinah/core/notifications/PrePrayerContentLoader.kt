package com.logicart.sakinah.core.notifications

import android.content.Context
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import timber.log.Timber
import java.util.Locale

@Serializable
data class PrePrayerVerse(
    @SerialName("text_ar") val textAr: String,
    @SerialName("ref_ar") val refAr: String,
    @SerialName("ref_en") val refEn: String = ""
)

@Serializable
data class PrePrayerHadith(
    @SerialName("text_ar") val textAr: String,
    @SerialName("narrator_ar") val narratorAr: String = "",
    @SerialName("ref_ar") val refAr: String
)

@Serializable
data class PrePrayerDua(
    @SerialName("text_ar") val textAr: String,
    @SerialName("ref_ar") val refAr: String
)

@Serializable
data class PrePrayerDhikr(
    @SerialName("text_ar") val textAr: String,
    @SerialName("count") val count: Int = 33,
    @SerialName("ref_ar") val refAr: String = ""
)

@Serializable
data class PrePrayerNudge(
    @SerialName("text_ar") val textAr: String,
    @SerialName("text_en") val textEn: String = ""
)

data class PrePrayerSelection(
    val verseIndex: Int = 0,
    val hadithIndex: Int = 0,
    val duaIndex: Int = 0,
    val dhikrIndex: Int = 0,
    val nudgeIndex: Int = 0
)

@Serializable
data class PrePrayerEntry(
    @SerialName("prayer_key") val prayerKey: String,
    @SerialName("prayer_ar") val prayerAr: String,
    @SerialName("prayer_en") val prayerEn: String,
    @SerialName("title_ar") val titleAr: String = "",
    @SerialName("title_en") val titleEn: String = "",
    @SerialName("previous_prayer_ar") val previousPrayerAr: String,
    @SerialName("previous_prayer_en") val previousPrayerEn: String,
    @SerialName("question_ar") val questionAr: String = "",
    @SerialName("question_en") val questionEn: String = "",
    @SerialName("verse_text") val verseText: String = "",
    @SerialName("verse_ref") val verseRef: String = "",
    @SerialName("hadith_text") val hadithText: String = "",
    @SerialName("hadith_ref") val hadithRef: String = "",
    @SerialName("istighfar_hadith_text") val istighfarHadithText: String = "",
    @SerialName("istighfar_hadith_ref") val istighfarHadithRef: String = "",
    @SerialName("dhikr_text") val dhikrText: String = "أستغفرُ الله",
    @SerialName("dhikr_targets") val dhikrTargets: List<Int> = listOf(20, 33, 100),
    @SerialName("default_target") val defaultTarget: Int = 33,
    @SerialName("verses") val verses: List<PrePrayerVerse> = emptyList(),
    @SerialName("hadiths") val hadiths: List<PrePrayerHadith> = emptyList(),
    @SerialName("duas") val duas: List<PrePrayerDua> = emptyList(),
    @SerialName("adhkar") val adhkar: List<PrePrayerDhikr> = emptyList(),
    @SerialName("nudges") val nudges: List<PrePrayerNudge> = emptyList()
) {
    fun resolvedQuestion(isArabic: Boolean): String {
        return if (isArabic) {
            questionAr.ifBlank { "هل صليت $previousPrayerAr؟" }
        } else {
            questionEn.ifBlank { "Have you prayed $previousPrayerEn?" }
        }
    }

    fun resolvedTitle(isArabic: Boolean): String {
        return if (isArabic) {
            titleAr.ifBlank { "استعد لصلاة $prayerAr" }
        } else {
            titleEn.ifBlank { "Prepare for $prayerEn" }
        }
    }

    fun effectiveVerses(): List<PrePrayerVerse> =
        verses.ifEmpty {
            if (verseText.isNotBlank()) listOf(PrePrayerVerse(verseText, verseRef, verseRef))
            else emptyList()
        }

    fun effectiveHadiths(): List<PrePrayerHadith> =
        hadiths.ifEmpty {
            if (hadithText.isNotBlank()) listOf(PrePrayerHadith(hadithText, "", hadithRef))
            else emptyList()
        }

    fun effectiveDuas(): List<PrePrayerDua> =
        duas.ifEmpty {
            listOf(PrePrayerDua("اللَّهُمَّ أَعِنِّي عَلَى ذِكْرِكَ، وَشُكْرِكَ، وَحُسْنِ عِبَادَتِكَ", "سنن أبي داود (1522)"))
        }

    fun effectiveAdhkar(): List<PrePrayerDhikr> =
        adhkar.ifEmpty {
            listOf(PrePrayerDhikr(dhikrText, defaultTarget, istighfarHadithRef))
        }

    fun effectiveNudges(): List<PrePrayerNudge> =
        nudges.ifEmpty {
            listOf(PrePrayerNudge("دقائق قليلة تصنع يومك كلّه.", "A few quiet minutes shape your whole day."))
        }
}

@Serializable
data class PrePrayerContentFile(
    val entries: Map<String, PrePrayerEntry> = emptyMap()
)

object PrePrayerContentLoader {
    const val ASSET_PATH = "pre_prayer/content.json"
    private val json = Json { ignoreUnknownKeys = true }

    @Volatile
    private var cached: Map<String, PrePrayerEntry>? = null

    fun parseJson(raw: String): Map<String, PrePrayerEntry> {
        return runCatching {
            json.decodeFromString<PrePrayerContentFile>(raw).entries
        }.getOrDefault(emptyMap())
    }

    fun loadAll(context: Context): Map<String, PrePrayerEntry> {
        cached?.let { return it }
        synchronized(this) {
            cached?.let { return it }
            val loaded = runCatching {
                context.assets.open(ASSET_PATH).bufferedReader().use { it.readText() }
            }.map { parseJson(it) }
                .onFailure { Timber.w(it, "Failed to load %s", ASSET_PATH) }
                .getOrDefault(emptyMap())
            cached = loaded
            return loaded
        }
    }

    fun keyFor(prayerName: String, isFriday: Boolean): String {
        val norm = prayerName.trim().uppercase(Locale.ROOT)
        return when {
            norm == "DHUHR" && isFriday -> "jumuah"
            norm == "JUMUAH" -> "jumuah"
            norm == "FAJR" -> "fajr"
            norm == "DHUHR" -> "dhuhr"
            norm == "ASR" -> "asr"
            norm == "MAGHRIB" -> "maghrib"
            norm == "ISHA" -> "isha"
            norm == "QIYAM" -> "qiyam"
            else -> "fajr"
        }
    }

    fun getEntry(context: Context, prayerName: String, isFriday: Boolean): PrePrayerEntry {
        val key = keyFor(prayerName, isFriday)
        val all = loadAll(context)
        return all[key] ?: all["fajr"] ?: fallbackEntry()
    }

    fun previousPrayerName(prayerName: String, isFriday: Boolean): String {
        return when (prayerName.trim().uppercase(Locale.ROOT)) {
            "FAJR" -> "QIYAM"
            "DHUHR", "JUMUAH" -> "FAJR"
            "ASR" -> if (isFriday) "JUMUAH" else "DHUHR"
            "MAGHRIB" -> "ASR"
            "ISHA" -> "MAGHRIB"
            "QIYAM" -> "ISHA"
            else -> "FAJR"
        }
    }

    /**
     * Picks the next pool index while guaranteeing no immediate repeat whenever [poolSize] > 1.
     */
    fun nextRotatedIndex(lastIndex: Int, poolSize: Int, stepOffset: Int = 1): Int {
        if (poolSize <= 1) return 0
        if (lastIndex !in 0 until poolSize) {
            return ((stepOffset % poolSize) + poolSize) % poolSize
        }
        val normalizedStep = ((stepOffset % poolSize) + poolSize) % poolSize
        val safeStep = if (normalizedStep == 0) 1 else normalizedStep
        return (lastIndex + safeStep) % poolSize
    }

    fun formatCountdown(remainingMillis: Long): Pair<Long, Long> {
        val safeSec = (remainingMillis.coerceAtLeast(0L)) / 1000L
        val hours = safeSec / 3600L
        val minutes = (safeSec % 3600L) / 60L
        return hours to minutes
    }

    fun formatCountdownFull(remainingMillis: Long): Triple<Long, Long, Long> {
        val safeSec = (remainingMillis.coerceAtLeast(0L)) / 1000L
        val hours = safeSec / 3600L
        val minutes = (safeSec % 3600L) / 60L
        val seconds = safeSec % 60L
        return Triple(hours, minutes, seconds)
    }

    private fun fallbackEntry(): PrePrayerEntry = PrePrayerEntry(
        prayerKey = "fajr",
        prayerAr = "الفجر",
        prayerEn = "Fajr",
        titleAr = "اقترب الفجر — لحظة سكينة",
        titleEn = "Fajr draws near — a moment of stillness",
        previousPrayerAr = "قيام الليل",
        previousPrayerEn = "Qiyam al-Layl",
        questionAr = "هل صليت قيام الليل؟",
        questionEn = "Have you prayed Qiyam al-Layl?",
        verseText = "﴿وَالَّذِينَ يُمَسِّكُونَ بِالْكِتَابِ وَأَقَامُوا الصَّلَاةَ إِنَّا لَا نُضِيعُ أَجْرَ الْمُصْلِحِينَ﴾",
        verseRef = "سورة الأعراف: 170",
        hadithText = "«الصَّلَوَاتُ الْخَمْسُ، وَالْجُمُعَةُ إِلَى الْجُمُعَةِ، كَفَّارَاتٌ لِمَا بَيْنَهُنَّ، مَا لَمْ تُغْشَ الْكَبَائِرُ»",
        hadithRef = "صحيح مسلم (233)",
        istighfarHadithText = "«إِنِّي لَأَسْتَغْفِرُ اللَّهَ وَأَتُوبُ إِلَيْهِ فِي الْيَوْمِ مِائَةَ مَرَّةٍ»",
        istighfarHadithRef = "رواه النسائي (السنن الكبرى) وأصل الحديث في صحيح مسلم (2702)",
        dhikrText = "أستغفرُ الله",
        dhikrTargets = listOf(20, 33, 100),
        defaultTarget = 33
    )
}
