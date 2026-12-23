package com.logicart.sakinah.core.utils

object ArabicNumerals {
    private val arabicIndicDigits = charArrayOf('٠', '١', '٢', '٣', '٤', '٥', '٦', '٧', '٨', '٩')

    fun toArabicIndic(value: Int): String = toArabicIndic(value.toString())

    fun toArabicIndic(input: String): String = buildString(input.length) {
        for (ch in input) {
            if (ch in '0'..'9') {
                append(arabicIndicDigits[ch - '0'])
            } else {
                append(ch)
            }
        }
    }
}
