package com.logicart.sakinah.core.quran

data class MushafPage(
    val pageNumber: Int, // 1..604
    val startSurah: Int,
    val startAyah: Int,
    val endSurah: Int,
    val endAyah: Int,
    val juzNumber: Int?
)

data class PageAyahRef(
    val surahNumber: Int,
    val ayahNumber: Int
)
