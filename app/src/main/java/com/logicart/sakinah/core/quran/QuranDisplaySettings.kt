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
