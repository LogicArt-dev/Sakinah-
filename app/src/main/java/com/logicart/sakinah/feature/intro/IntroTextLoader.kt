package com.logicart.sakinah.feature.intro

import android.content.Context
import timber.log.Timber

object IntroTextLoader {
    const val ASSET_AR = "intro/intro_ar.txt"
    const val ASSET_EN = "intro/intro_en.txt"
    const val FALLBACK_TEXT = "سَكينة — من LogicArt"

    fun assetPathForLocale(isArabic: Boolean): String = if (isArabic) ASSET_AR else ASSET_EN

    fun load(context: Context, isArabic: Boolean): String {
        val path = assetPathForLocale(isArabic)
        return runCatching {
            val content = context.assets.open(path)
                .bufferedReader(Charsets.UTF_8)
                .use { it.readText() }
                .trimEnd('\r', '\n')
            if (content.isBlank()) {
                Timber.w("Intro asset %s is blank; using fallback", path)
                FALLBACK_TEXT
            } else {
                content
            }
        }.getOrElse { error ->
            Timber.w(error, "Intro asset %s missing or unreadable; using fallback", path)
            FALLBACK_TEXT
        }
    }
}

object IntroTypewriterTiming {
    const val TARGET_TOTAL_DURATION_MS = 12_000L
    const val PARAGRAPH_PAUSE_MS = 380L
    const val LINE_PAUSE_MS = 150L
    const val MIN_CHAR_DELAY_MS = 8L
    const val MAX_CHAR_DELAY_MS = 22L

    /**
     * Computes per-character delay so both Arabic and English texts reveal in ~10–14s total.
     */
    fun computeCharDelayMs(text: String): Long {
        if (text.isEmpty()) return 14L
        val paragraphBreaks = countParagraphBreaks(text)
        val singleBreaks = countSingleLineBreaks(text)
        val fixedPauseMs = paragraphBreaks * PARAGRAPH_PAUSE_MS + singleBreaks * LINE_PAUSE_MS
        val remainingMs = (TARGET_TOTAL_DURATION_MS - fixedPauseMs).coerceAtLeast(1_000L)
        return (remainingMs / text.length).coerceIn(MIN_CHAR_DELAY_MS, MAX_CHAR_DELAY_MS)
    }

    fun delayAfterIndex(text: String, index: Int, charDelayMs: Long): Long {
        val current = text.getOrNull(index) ?: return charDelayMs
        if (current != '\n') return charDelayMs
        val next = text.getOrNull(index + 1)
        val prev = text.getOrNull(index - 1)
        return when {
            next == '\n' -> 0L // pause once on the second newline of a paragraph break
            prev == '\n' -> PARAGRAPH_PAUSE_MS
            else -> LINE_PAUSE_MS
        }
    }

    private fun countParagraphBreaks(text: String): Int =
        Regex("\\n\\n+").findAll(text).count()

    private fun countSingleLineBreaks(text: String): Int {
        var count = 0
        for (i in text.indices) {
            if (text[i] == '\n' && text.getOrNull(i - 1) != '\n' && text.getOrNull(i + 1) != '\n') {
                count++
            }
        }
        return count
    }
}
