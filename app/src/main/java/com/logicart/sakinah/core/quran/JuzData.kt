package com.logicart.sakinah.core.quran

data class JuzBoundary(
    val number: Int,
    val startSurah: Int,
    val startAyah: Int,
    val endSurah: Int,
    val endAyah: Int
)

/**
 * Standard 30 Juz boundaries across Madinah Mushaf editions,
 * representing the first and last ayah of each Juz.
 */
object JuzData {
    val all: List<JuzBoundary> = listOf(
        JuzBoundary(1, 1, 1, 2, 141),
        JuzBoundary(2, 2, 142, 2, 252),
        JuzBoundary(3, 2, 253, 3, 92),
        JuzBoundary(4, 3, 93, 4, 23),
        JuzBoundary(5, 4, 24, 4, 147),
        JuzBoundary(6, 4, 148, 5, 81),
        JuzBoundary(7, 5, 82, 6, 110),
        JuzBoundary(8, 6, 111, 7, 87),
        JuzBoundary(9, 7, 88, 8, 40),
        JuzBoundary(10, 8, 41, 9, 92),
        JuzBoundary(11, 9, 93, 11, 5),
        JuzBoundary(12, 11, 6, 12, 52),
        JuzBoundary(13, 12, 53, 14, 52),
        JuzBoundary(14, 15, 1, 16, 128),
        JuzBoundary(15, 17, 1, 18, 74),
        JuzBoundary(16, 18, 75, 20, 135),
        JuzBoundary(17, 21, 1, 22, 78),
        JuzBoundary(18, 23, 1, 25, 20),
        JuzBoundary(19, 25, 21, 27, 55),
        JuzBoundary(20, 27, 56, 29, 45),
        JuzBoundary(21, 29, 46, 33, 30),
        JuzBoundary(22, 33, 31, 36, 27),
        JuzBoundary(23, 36, 28, 39, 31),
        JuzBoundary(24, 39, 32, 41, 46),
        JuzBoundary(25, 41, 47, 45, 37),
        JuzBoundary(26, 46, 1, 51, 30),
        JuzBoundary(27, 51, 31, 57, 29),
        JuzBoundary(28, 58, 1, 66, 12),
        JuzBoundary(29, 67, 1, 77, 50),
        JuzBoundary(30, 78, 1, 114, 6)
    )

    private val arabicOrdinals = arrayOf(
        "",
        "الأول", "الثاني", "الثالث", "الرابع", "الخامس",
        "السادس", "السابع", "الثامن", "التاسع", "العاشر",
        "الحادي عشر", "الثاني عشر", "الثالث عشر", "الرابع عشر", "الخامس عشر",
        "السادس عشر", "السابع عشر", "الثامن عشر", "التاسع عشر", "العشرون",
        "الحادي والعشرون", "الثاني والعشرون", "الثالث والعشرون", "الرابع والعشرون", "الخامس والعشرون",
        "السادس والعشرون", "السابع والعشرون", "الثامن والعشرون", "التاسع والعشرون", "الثلاثون"
    )

    fun arabicTitle(juzNumber: Int): String {
        val ordinal = arabicOrdinals.getOrNull(juzNumber)
        return if (!ordinal.isNullOrEmpty()) "الجزء $ordinal" else "الجزء $juzNumber"
    }

    fun juzForAyah(surahNumber: Int, ayahNumber: Int): Int {
        for (juz in all) {
            val afterStart = surahNumber > juz.startSurah ||
                (surahNumber == juz.startSurah && ayahNumber >= juz.startAyah)
            val beforeEnd = surahNumber < juz.endSurah ||
                (surahNumber == juz.endSurah && ayahNumber <= juz.endAyah)
            if (afterStart && beforeEnd) return juz.number
        }
        return 1
    }
}

