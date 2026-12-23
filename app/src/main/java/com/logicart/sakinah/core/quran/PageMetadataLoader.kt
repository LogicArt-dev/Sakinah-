package com.logicart.sakinah.core.quran

import android.content.Context
import android.util.Xml
import org.xmlpull.v1.XmlPullParser
import timber.log.Timber

/**
 * Parses standard Tanzil quran-data.xml (604 Madinah Mushaf page boundaries) once and builds:
 * - Ordered list of 604 [MushafPage] entries with resolved end boundaries and Juz numbers
 * - Complete 6,236-entry ayah-to-page lookup map ("surah:ayah" -> page 1..604)
 * - Surah starting page map (1..114 -> page 1..604)
 */
object PageMetadataLoader {
    private const val ASSET_PATH = "quran/quran-data.xml"
    private const val TOTAL_PAGES = 604

    @Volatile
    private var loaded: Boolean = false

    @Volatile
    private var pages: List<MushafPage>? = null

    @Volatile
    private var ayahToPage: Map<String, Int>? = null

    @Volatile
    private var surahStartPages: Map<Int, Int>? = null

    fun ensureLoaded(context: Context) {
        if (loaded) return
        synchronized(this) {
            if (loaded) return
            try {
                val appContext = context.applicationContext
                val startPoints = parseStartPoints(appContext)
                val surahs = QuranDataLoader.loadAll(appContext)
                val surahAyahCounts = surahs.associate { it.number to it.ayahCount }

                val builtPages = buildPages(startPoints, surahAyahCounts)
                val ayahMap = buildAyahToPageMap(startPoints, surahs)
                val surahStarts = buildSurahStartPages(ayahMap)

                pages = builtPages
                ayahToPage = ayahMap
                surahStartPages = surahStarts
                loaded = true

                Timber.d(
                    "Mushaf metadata loaded: pages=%d ayahsMapped=%d surahsMapped=%d",
                    builtPages.size,
                    ayahMap.size,
                    surahStarts.size
                )
            } catch (e: Exception) {
                Timber.e(e, "Failed to load Mushaf page metadata from %s", ASSET_PATH)
                pages = emptyList()
                ayahToPage = emptyMap()
                surahStartPages = emptyMap()
                loaded = true
            }
        }
    }

    private fun parseStartPoints(context: Context): List<Triple<Int, Int, Int>> {
        val points = mutableListOf<Triple<Int, Int, Int>>()
        context.assets.open(ASSET_PATH).use { input ->
            val parser = Xml.newPullParser()
            parser.setInput(input, "UTF-8")
            var event = parser.eventType
            while (event != XmlPullParser.END_DOCUMENT) {
                if (event == XmlPullParser.START_TAG && parser.name == "page") {
                    val index = parser.getAttributeValue(null, "index")?.toIntOrNull()
                    val sura = parser.getAttributeValue(null, "sura")?.toIntOrNull()
                    val aya = parser.getAttributeValue(null, "aya")?.toIntOrNull()
                    if (index != null && sura != null && aya != null) {
                        points.add(Triple(index, sura, aya))
                    }
                }
                event = parser.next()
            }
        }
        return points.sortedBy { it.first }
    }

    private fun buildPages(
        startPoints: List<Triple<Int, Int, Int>>,
        surahAyahCounts: Map<Int, Int>
    ): List<MushafPage> {
        val result = ArrayList<MushafPage>(startPoints.size)
        for (i in startPoints.indices) {
            val (pageNum, startSura, startAya) = startPoints[i]
            val endSura: Int
            val endAya: Int
            if (i + 1 < startPoints.size) {
                val (_, nextSura, nextAya) = startPoints[i + 1]
                if (nextAya > 1) {
                    endSura = nextSura
                    endAya = nextAya - 1
                } else {
                    endSura = nextSura - 1
                    endAya = surahAyahCounts[endSura] ?: 1
                }
            } else {
                endSura = 114
                endAya = surahAyahCounts[114] ?: 6
            }
            val juz = findJuzForAyah(startSura, startAya)
            result.add(
                MushafPage(
                    pageNumber = pageNum,
                    startSurah = startSura,
                    startAyah = startAya,
                    endSurah = endSura,
                    endAyah = endAya,
                    juzNumber = juz
                )
            )
        }
        return result
    }

    private fun buildAyahToPageMap(
        startPoints: List<Triple<Int, Int, Int>>,
        surahs: List<QuranSurah>
    ): Map<String, Int> {
        if (startPoints.isEmpty()) return emptyMap()
        val map = HashMap<String, Int>(6236)
        var pageIndex = 0
        for (surah in surahs.sortedBy { it.number }) {
            for (ayah in surah.ayahs) {
                val currentKey = sortKey(surah.number, ayah.number)
                while (
                    pageIndex + 1 < startPoints.size &&
                    sortKey(startPoints[pageIndex + 1].second, startPoints[pageIndex + 1].third) <= currentKey
                ) {
                    pageIndex++
                }
                map["${surah.number}:${ayah.number}"] = startPoints[pageIndex].first
            }
        }
        return map
    }

    private fun buildSurahStartPages(ayahMap: Map<String, Int>): Map<Int, Int> {
        val map = HashMap<Int, Int>(114)
        for (surahNumber in 1..114) {
            ayahMap["$surahNumber:1"]?.let { page ->
                map[surahNumber] = page
            }
        }
        return map
    }

    private fun findJuzForAyah(surah: Int, ayah: Int): Int? {
        val key = sortKey(surah, ayah)
        return JuzData.all.firstOrNull { boundary ->
            key in sortKey(boundary.startSurah, boundary.startAyah)..sortKey(boundary.endSurah, boundary.endAyah)
        }?.number
    }

    private fun sortKey(surah: Int, ayah: Int): Int = surah * 1000 + ayah

    fun getPages(context: Context): List<MushafPage> {
        ensureLoaded(context)
        return pages ?: emptyList()
    }

    fun getPage(context: Context, pageNumber: Int): MushafPage? {
        ensureLoaded(context)
        return pages?.firstOrNull { it.pageNumber == pageNumber }
    }

    fun getPageForAyah(context: Context, surahNumber: Int, ayahNumber: Int): Int? {
        ensureLoaded(context)
        return ayahToPage?.get("$surahNumber:$ayahNumber")
    }

    fun getStartPageOfSurah(context: Context, surahNumber: Int): Int? {
        ensureLoaded(context)
        return surahStartPages?.get(surahNumber)
    }

    fun getMappedAyahCount(context: Context): Int {
        ensureLoaded(context)
        return ayahToPage?.size ?: 0
    }

    fun getTotalPages(): Int = TOTAL_PAGES
}
