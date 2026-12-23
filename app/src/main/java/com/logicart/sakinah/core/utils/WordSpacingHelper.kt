package com.logicart.sakinah.core.utils

import com.logicart.sakinah.core.quran.WordSpacing

/**
 * Applies word spacing by replacing the regular space with a wider space
 * in the display text. Copy/share always use the original text.
 */
object WordSpacingHelper {
    fun apply(text: String, spacing: WordSpacing): String {
        return when (spacing) {
            WordSpacing.TIGHT -> text  // no change; TIGHT is achieved via lineHeight
            WordSpacing.NORMAL -> text
            WordSpacing.WIDE -> text.replace(" ", "\u2002")  // EN SPACE (wider)
        }
    }
}
