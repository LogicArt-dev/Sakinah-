package com.logicart.sakinah.core.hadith

import android.content.Context
import kotlinx.serialization.json.Json

object HadithLoader {
    private val json = Json { ignoreUnknownKeys = true; isLenient = true }
    @Volatile private var nawawiCache: List<NawawiHadith>? = null
    @Volatile private var qudsiCache: List<QudsiHadith>? = null
    @Volatile private var riyadCache: RiyadFile? = null
    @Volatile private var bukhariCache: SahihCollectionFile? = null
    @Volatile private var muslimCache: SahihCollectionFile? = null
    @Volatile private var abudawudCache: SahihCollectionFile? = null
    @Volatile private var tirmidhiCache: SahihCollectionFile? = null
    @Volatile private var nasaiCache: SahihCollectionFile? = null
    @Volatile private var ibnmajahCache: SahihCollectionFile? = null

    fun loadNawawi(context: Context): List<NawawiHadith> {
        nawawiCache?.let { return it }
        return synchronized(this) {
            nawawiCache?.let { return@synchronized it }
            val text = context.assets.open("hadith/nawawi40.json")
                .bufferedReader().use { it.readText() }
            val list = json.decodeFromString<NawawiFile>(text).hadiths
            nawawiCache = list
            list
        }
    }

    fun loadQudsi(context: Context): List<QudsiHadith> {
        qudsiCache?.let { return it }
        return synchronized(this) {
            qudsiCache?.let { return@synchronized it }
            val text = context.assets.open("hadith/qudsi40.json")
                .bufferedReader().use { it.readText() }
            val list = json.decodeFromString<QudsiFile>(text).hadiths
            qudsiCache = list
            list
        }
    }

    fun loadRiyad(context: Context): RiyadFile {
        riyadCache?.let { return it }
        return synchronized(this) {
            riyadCache?.let { return@synchronized it }
            val text = context.assets.open("hadith/riyad.json")
                .bufferedReader().use { it.readText() }
            val parsed = json.decodeFromString<RiyadFile>(text)
            riyadCache = parsed
            parsed
        }
    }

    fun riyadChapters(context: Context): List<RiyadChapter> =
        loadRiyad(context).chapters

    fun riyadHadithsByChapter(context: Context, chapterId: Int): List<RiyadHadith> =
        loadRiyad(context).hadiths.filter { it.chapterId == chapterId }

    fun riyadChapterTitle(context: Context, chapterId: Int, isArabic: Boolean): String {
        val ch = loadRiyad(context).chapters.firstOrNull { it.id == chapterId } ?: return ""
        return if (isArabic) ch.titleAr else ch.titleEn.ifBlank { ch.titleAr }
    }

    fun searchRiyad(context: Context, query: String): List<RiyadHadith> {
        val q = query.trim()
        if (q.isEmpty()) return emptyList()
        val data = loadRiyad(context)
        val matchingChapterIds = data.chapters
            .filter {
                it.titleAr.contains(q, ignoreCase = true) ||
                    it.titleEn.contains(q, ignoreCase = true)
            }
            .mapTo(mutableSetOf()) { it.id }

        return data.hadiths.filter { h ->
            h.arabic.contains(q, ignoreCase = true) ||
                h.translationEn.contains(q, ignoreCase = true) ||
                h.chapterId in matchingChapterIds ||
                h.number.toString() == q
        }.take(100)
    }

    fun loadBukhari(context: Context): SahihCollectionFile {
        bukhariCache?.let { return it }
        return synchronized(this) {
            bukhariCache?.let { return@synchronized it }
            val text = context.assets.open("hadith/bukhari.json")
                .bufferedReader().use { it.readText() }
            val parsed = json.decodeFromString<SahihCollectionFile>(text)
            bukhariCache = parsed
            parsed
        }
    }

    fun loadMuslim(context: Context): SahihCollectionFile {
        muslimCache?.let { return it }
        return synchronized(this) {
            muslimCache?.let { return@synchronized it }
            val text = context.assets.open("hadith/muslim.json")
                .bufferedReader().use { it.readText() }
            val parsed = json.decodeFromString<SahihCollectionFile>(text)
            muslimCache = parsed
            parsed
        }
    }

    fun loadAbuDawud(context: Context): SahihCollectionFile {
        abudawudCache?.let { return it }
        return synchronized(this) {
            abudawudCache?.let { return@synchronized it }
            val text = context.assets.open("hadith/abudawud.json")
                .bufferedReader().use { it.readText() }
            val parsed = json.decodeFromString<SahihCollectionFile>(text)
            abudawudCache = parsed
            parsed
        }
    }

    fun loadTirmidhi(context: Context): SahihCollectionFile {
        tirmidhiCache?.let { return it }
        return synchronized(this) {
            tirmidhiCache?.let { return@synchronized it }
            val text = context.assets.open("hadith/tirmidhi.json")
                .bufferedReader().use { it.readText() }
            val parsed = json.decodeFromString<SahihCollectionFile>(text)
            tirmidhiCache = parsed
            parsed
        }
    }

    fun loadNasai(context: Context): SahihCollectionFile {
        nasaiCache?.let { return it }
        return synchronized(this) {
            nasaiCache?.let { return@synchronized it }
            val text = context.assets.open("hadith/nasai.json")
                .bufferedReader().use { it.readText() }
            val parsed = json.decodeFromString<SahihCollectionFile>(text)
            nasaiCache = parsed
            parsed
        }
    }

    fun loadIbnMajah(context: Context): SahihCollectionFile {
        ibnmajahCache?.let { return it }
        return synchronized(this) {
            ibnmajahCache?.let { return@synchronized it }
            val text = context.assets.open("hadith/ibnmajah.json")
                .bufferedReader().use { it.readText() }
            val parsed = json.decodeFromString<SahihCollectionFile>(text)
            ibnmajahCache = parsed
            parsed
        }
    }

    fun searchSahih(
        data: SahihCollectionFile,
        query: String,
        bookFilterId: Int? = null
    ): List<SahihHadith> {
        val base = if (bookFilterId != null) {
            data.hadiths.filter { it.book == bookFilterId }
        } else {
            data.hadiths
        }
        val q = query.trim()
        if (q.isEmpty()) return base
        val matchingBookIds = data.chapters
            .filter { it.titleEn.contains(q, ignoreCase = true) }
            .mapTo(mutableSetOf()) { it.id }
        return base.filter { h ->
            h.number.toString() == q ||
                h.id.toString() == q ||
                h.book in matchingBookIds ||
                h.arabic.contains(q, ignoreCase = true)
        }.take(250)
    }
}
