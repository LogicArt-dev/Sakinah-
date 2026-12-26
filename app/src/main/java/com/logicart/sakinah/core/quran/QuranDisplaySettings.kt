package com.logicart.sakinah.core.quran

enum class WordSpacing(val multiplier: Float) {
    TIGHT(0.85f),
    NORMAL(1.0f),
    WIDE(1.25f)
}

enum class QuranFontChoice {
    AMIRI,      // res/font/amiri_quran.ttf
    SYSTEM      // FontFamily.Default
}

enum class QuranReadingMode {
    NORMAL,
    MEMORIZATION,
    REVIEW,
    NIGHT,
    ROAD,
    DAILY_WIRD
}

enum class PageTurnDirection {
    HORIZONTAL,
    VERTICAL
}

enum class DailyWirdUnit {
    PAGES,
    AYAHS
}

data class QuranReadingPreferences(
    val readingMode: QuranReadingMode = QuranReadingMode.NORMAL,
    val pageTurnDirection: PageTurnDirection = PageTurnDirection.HORIZONTAL,
    val allowRotation: Boolean = false,
    val autoPageTurnEnabled: Boolean = false,
    val autoPageTurnSeconds: Int = 15,
    val keepScreenOn: Boolean = true,
    val nightAutoAtNight: Boolean = false,
    val memoRepeatTarget: Int = 3,
    val memorizedAyahKeys: Set<String> = emptySet(),
    val wirdUnit: DailyWirdUnit = DailyWirdUnit.PAGES,
    val wirdTarget: Int = 2,
    val wirdDateIso: String = "",
    val wirdPagesRead: Set<Int> = emptySet(),
    val wirdAyahsRead: Set<String> = emptySet()
)

