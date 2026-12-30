package com.logicart.sakinah.core.hadith

import android.content.Context
import com.logicart.sakinah.core.packs.PackIds
import com.logicart.sakinah.core.packs.PackStorage
import kotlinx.serialization.json.Json
import java.io.InputStream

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

    fun packIdForSource(source: String): String? = when (source.lowercase()) {
        "riyad" -> PackIds.HADITH_RIYAD
        "bukhari" -> PackIds.HADITH_BUKHARI
        "muslim" -> PackIds.HADITH_MUSLIM
        "abudawud", "tirmidhi", "nasai", "ibnmajah" -> PackIds.HADITH_SUNAN_4
        else -> null
    }

    fun relativePathForSource(source: String): String? = when (source.lowercase()) {
        "nawawi", "nawawi40" -> "hadith/nawawi40.json"
        "qudsi", "qudsi40" -> "hadith/qudsi40.json"
        "riyad" -> "hadith/riyad.json"
        "bukhari" -> "hadith/bukhari.json"
        "muslim" -> "hadith/muslim.json"
        "abudawud" -> "hadith/abudawud.json"
        "tirmidhi" -> "hadith/tirmidhi.json"
        "nasai" -> "hadith/nasai.json"
        "ibnmajah" -> "hadith/ibnmajah.json"
        else -> null
    }

    fun isSourceAvailable(context: Context, source: String): Boolean {
        val relPath = relativePathForSource(source) ?: return false
        val packId = packIdForSource(source)
        if (packId != null && PackStorage.packFile(context, packId, relPath) != null) {
            return true
        }
        return hasAsset(context, relPath)
    }

    fun invalidateForPack(packId: String) {
        synchronized(this) {
            when (packId) {
                PackIds.HADITH_RIYAD -> riyadCache = null
                PackIds.HADITH_BUKHARI -> bukhariCache = null
                PackIds.HADITH_MUSLIM -> muslimCache = null
                PackIds.HADITH_SUNAN_4 -> {
                    abudawudCache = null
                    tirmidhiCache = null
                    nasaiCache = null
                    ibnmajahCache = null
                }
            }
        }
    }

    private fun openPackOrAsset(context: Context, packId: String, relativePath: String): InputStream? {
        PackStorage.packFile(context, packId, relativePath)?.let { file ->
            return file.inputStream()
        }
        return runCatching { context.assets.open(relativePath) }.getOrNull()
    }

    private fun hasAsset(context: Context, relativePath: String): Boolean {
        val dir = relativePath.substringBeforeLast('/', "")
        val fileName = relativePath.substringAfterLast('/')
        val files = runCatching { context.assets.list(dir) }.getOrNull().orEmpty()
        return files.contains(fileName)
    }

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

    fun loadRiyad(context: Context): RiyadFile? {
        riyadCache?.let { return it }
        return synchronized(this) {
            riyadCache?.let { return@synchronized it }
            val stream = openPackOrAsset(context, PackIds.HADITH_RIYAD, "hadith/riyad.json")
                ?: return@synchronized null
            val parsed = runCatching {
                val text = stream.bufferedReader().use { it.readText() }
                json.decodeFromString<RiyadFile>(text)
            }.getOrNull()
            riyadCache = parsed
            parsed
        }
    }

    fun riyadChapters(context: Context): List<RiyadChapter> =
        loadRiyad(context)?.chapters.orEmpty()

    fun riyadHadithsByChapter(context: Context, chapterId: Int): List<RiyadHadith> =
        loadRiyad(context)?.hadiths?.filter { it.chapterId == chapterId }.orEmpty()

    fun riyadChapterTitle(context: Context, chapterId: Int, isArabic: Boolean): String {
        val ch = loadRiyad(context)?.chapters?.firstOrNull { it.id == chapterId } ?: return ""
        return if (isArabic) ch.titleAr else ch.titleEn.ifBlank { ch.titleAr }
    }

    fun searchRiyad(context: Context, query: String): List<RiyadHadith> {
        val q = query.trim()
        if (q.isEmpty()) return emptyList()
        val data = loadRiyad(context) ?: return emptyList()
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

    fun loadBukhari(context: Context): SahihCollectionFile? {
        bukhariCache?.let { return it }
        return synchronized(this) {
            bukhariCache?.let { return@synchronized it }
            val stream = openPackOrAsset(context, PackIds.HADITH_BUKHARI, "hadith/bukhari.json")
                ?: return@synchronized null
            val parsed = runCatching {
                val text = stream.bufferedReader().use { it.readText() }
                json.decodeFromString<SahihCollectionFile>(text)
            }.getOrNull()
            bukhariCache = parsed
            parsed
        }
    }

    fun loadMuslim(context: Context): SahihCollectionFile? {
        muslimCache?.let { return it }
        return synchronized(this) {
            muslimCache?.let { return@synchronized it }
            val stream = openPackOrAsset(context, PackIds.HADITH_MUSLIM, "hadith/muslim.json")
                ?: return@synchronized null
            val parsed = runCatching {
                val text = stream.bufferedReader().use { it.readText() }
                json.decodeFromString<SahihCollectionFile>(text)
            }.getOrNull()
            muslimCache = parsed
            parsed
        }
    }

    fun loadAbuDawud(context: Context): SahihCollectionFile? {
        abudawudCache?.let { return it }
        return synchronized(this) {
            abudawudCache?.let { return@synchronized it }
            val stream = openPackOrAsset(context, PackIds.HADITH_SUNAN_4, "hadith/abudawud.json")
                ?: return@synchronized null
            val parsed = runCatching {
                val text = stream.bufferedReader().use { it.readText() }
                json.decodeFromString<SahihCollectionFile>(text)
            }.getOrNull()
            abudawudCache = parsed
            parsed
        }
    }

    fun loadTirmidhi(context: Context): SahihCollectionFile? {
        tirmidhiCache?.let { return it }
        return synchronized(this) {
            tirmidhiCache?.let { return@synchronized it }
            val stream = openPackOrAsset(context, PackIds.HADITH_SUNAN_4, "hadith/tirmidhi.json")
                ?: return@synchronized null
            val parsed = runCatching {
                val text = stream.bufferedReader().use { it.readText() }
                json.decodeFromString<SahihCollectionFile>(text)
            }.getOrNull()
            tirmidhiCache = parsed
            parsed
        }
    }

    fun loadNasai(context: Context): SahihCollectionFile? {
        nasaiCache?.let { return it }
        return synchronized(this) {
            nasaiCache?.let { return@synchronized it }
            val stream = openPackOrAsset(context, PackIds.HADITH_SUNAN_4, "hadith/nasai.json")
                ?: return@synchronized null
            val parsed = runCatching {
                val text = stream.bufferedReader().use { it.readText() }
                json.decodeFromString<SahihCollectionFile>(text)
            }.getOrNull()
            nasaiCache = parsed
            parsed
        }
    }

    fun loadIbnMajah(context: Context): SahihCollectionFile? {
        ibnmajahCache?.let { return it }
        return synchronized(this) {
            ibnmajahCache?.let { return@synchronized it }
            val stream = openPackOrAsset(context, PackIds.HADITH_SUNAN_4, "hadith/ibnmajah.json")
                ?: return@synchronized null
            val parsed = runCatching {
                val text = stream.bufferedReader().use { it.readText() }
                json.decodeFromString<SahihCollectionFile>(text)
            }.getOrNull()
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
