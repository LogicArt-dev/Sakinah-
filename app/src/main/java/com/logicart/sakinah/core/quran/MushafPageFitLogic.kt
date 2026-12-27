package com.logicart.sakinah.core.quran

data class MushafFitResult(
    val fontSizeSp: Float,
    val lineHeightSp: Float,
    val shouldCenterVertically: Boolean,
    val fillRatio: Float
)

object MushafPageFitLogic {
    const val DEFAULT_USER_FONT_SP = 22f
    const val USER_OFFSET_CLAMP_SP = 2f
    const val BASE_MIN_FONT_SP = 14f
    const val BASE_MAX_FONT_SP = 30f
    const val SHORT_PAGE_MAX_FONT_SP = 34f
    const val FONT_STEP_SP = 0.5f
    const val TARGET_FILL_MIN_RATIO = 0.92f
    const val MIN_LINE_HEIGHT_MULT = 1.35f
    const val MAX_LINE_HEIGHT_MULT = 2.6f
    const val VERTICAL_PAGE_ASPECT_RATIO = 1.35f
    const val MIN_VERTICAL_PAGE_HEIGHT_DP = 360f

    fun computeUserFontOffsetSp(
        userFontSizeSp: Float,
        defaultFontSizeSp: Float = DEFAULT_USER_FONT_SP
    ): Float {
        return (userFontSizeSp - defaultFontSizeSp)
            .coerceIn(-USER_OFFSET_CLAMP_SP, USER_OFFSET_CLAMP_SP)
    }

    fun computeMaxFontSp(
        userFontSizeSp: Float,
        isShortPageExpansion: Boolean = false
    ): Float {
        val offset = computeUserFontOffsetSp(userFontSizeSp)
        val baseMax = if (isShortPageExpansion) SHORT_PAGE_MAX_FONT_SP else BASE_MAX_FONT_SP
        return (baseMax + offset).coerceIn(BASE_MIN_FONT_SP, SHORT_PAGE_MAX_FONT_SP + USER_OFFSET_CLAMP_SP)
    }

    fun computeMinFontSp(userFontSizeSp: Float): Float {
        val offset = computeUserFontOffsetSp(userFontSizeSp)
        return (BASE_MIN_FONT_SP + offset * 0.5f).coerceIn(12f, 18f)
    }

    fun computeDistributedLineHeightSp(
        availableHeightPx: Float,
        lineCount: Int,
        fontSizeSp: Float,
        scaledDensity: Float
    ): Float {
        val safeDensity = scaledDensity.coerceAtLeast(0.5f)
        val minLineHeightSp = fontSizeSp * MIN_LINE_HEIGHT_MULT
        val maxLineHeightSp = fontSizeSp * MAX_LINE_HEIGHT_MULT
        if (availableHeightPx <= 0f || lineCount <= 0) {
            return (fontSizeSp * 1.65f).coerceIn(minLineHeightSp, maxLineHeightSp)
        }
        val rawLineHeightSp = (availableHeightPx / lineCount.toFloat()) / safeDensity
        return rawLineHeightSp.coerceIn(minLineHeightSp, maxLineHeightSp)
    }

    fun shouldCenterShortPage(
        measuredHeightPx: Float,
        availableHeightPx: Float
    ): Boolean {
        if (availableHeightPx <= 0f) return false
        return measuredHeightPx < availableHeightPx * 0.80f
    }

    fun computeVerticalPageHeightDp(availableWidthDp: Float): Float {
        return (availableWidthDp * VERTICAL_PAGE_ASPECT_RATIO)
            .coerceAtLeast(MIN_VERTICAL_PAGE_HEIGHT_DP)
    }

    /**
     * Pure iterative auto-fit solver that uses a caller-provided height measurement lambda:
     * `(fontSizeSp, lineHeightSp) -> Pair(lineCount, measuredHeightPx)`.
     */
    fun solvePageFit(
        availableHeightPx: Float,
        userFontSizeSp: Float,
        scaledDensity: Float,
        measure: (fontSizeSp: Float, lineHeightSp: Float) -> Pair<Int, Float>
    ): MushafFitResult {
        if (availableHeightPx <= 0f) {
            val fallbackFont = userFontSizeSp.coerceIn(BASE_MIN_FONT_SP, BASE_MAX_FONT_SP)
            return MushafFitResult(
                fontSizeSp = fallbackFont,
                lineHeightSp = fallbackFont * 1.65f,
                shouldCenterVertically = false,
                fillRatio = 1f
            )
        }

        val minFont = computeMinFontSp(userFontSizeSp)
        val normalMaxFont = computeMaxFontSp(userFontSizeSp, isShortPageExpansion = false)
        val expandedMaxFont = computeMaxFontSp(userFontSizeSp, isShortPageExpansion = true)

        var chosenFont = minFont
        var chosenLineHeight = minFont * MIN_LINE_HEIGHT_MULT
        var chosenHeightPx = 0f
        var foundFit = false

        var candidate = normalMaxFont
        while (candidate >= minFont - 0.001f) {
            val baseLineHeight = candidate * MIN_LINE_HEIGHT_MULT
            val (lineCount, baseHeightPx) = measure(candidate, baseLineHeight)
            if (baseHeightPx <= availableHeightPx) {
                val distributedLineHeight = computeDistributedLineHeightSp(
                    availableHeightPx = availableHeightPx,
                    lineCount = lineCount,
                    fontSizeSp = candidate,
                    scaledDensity = scaledDensity
                )
                val (_, distributedHeightPx) = measure(candidate, distributedLineHeight)
                val finalLineHeight = if (distributedHeightPx <= availableHeightPx) {
                    distributedLineHeight
                } else {
                    // Gently pull lineHeight down so the page never overflows.
                    val scale = (availableHeightPx / distributedHeightPx).coerceIn(0.7f, 1f)
                    (distributedLineHeight * scale).coerceAtLeast(baseLineHeight)
                }
                val (_, finalHeightPx) = measure(candidate, finalLineHeight)
                if (finalHeightPx <= availableHeightPx || candidate <= minFont + 0.001f) {
                    chosenFont = candidate
                    chosenLineHeight = finalLineHeight
                    chosenHeightPx = finalHeightPx
                    foundFit = true
                    break
                }
            }
            candidate -= FONT_STEP_SP
        }

        if (!foundFit) {
            val (lineCount, fallbackHeight) = measure(minFont, minFont * MIN_LINE_HEIGHT_MULT)
            chosenFont = minFont
            chosenLineHeight = computeDistributedLineHeightSp(
                availableHeightPx = availableHeightPx,
                lineCount = lineCount,
                fontSizeSp = minFont,
                scaledDensity = scaledDensity
            ).coerceAtMost(minFont * 1.55f)
            chosenHeightPx = fallbackHeight
        }

        // If page is still short (< 92% height), try gently enlarging up to expandedMaxFont
        if (chosenHeightPx < availableHeightPx * TARGET_FILL_MIN_RATIO && chosenFont < expandedMaxFont) {
            var growCandidate = (chosenFont + FONT_STEP_SP).coerceAtMost(expandedMaxFont)
            while (growCandidate <= expandedMaxFont + 0.001f) {
                val baseLineHeight = growCandidate * MIN_LINE_HEIGHT_MULT
                val (lineCount, baseHeightPx) = measure(growCandidate, baseLineHeight)
                if (baseHeightPx > availableHeightPx) break

                val distributedLineHeight = computeDistributedLineHeightSp(
                    availableHeightPx = availableHeightPx,
                    lineCount = lineCount,
                    fontSizeSp = growCandidate,
                    scaledDensity = scaledDensity
                )
                val (_, distHeightPx) = measure(growCandidate, distributedLineHeight)
                val safeLineHeight = if (distHeightPx <= availableHeightPx) {
                    distributedLineHeight
                } else {
                    baseLineHeight
                }
                val (_, finalHeightPx) = measure(growCandidate, safeLineHeight)
                chosenFont = growCandidate
                chosenLineHeight = safeLineHeight
                chosenHeightPx = finalHeightPx
                if (finalHeightPx >= availableHeightPx * TARGET_FILL_MIN_RATIO) break
                growCandidate += FONT_STEP_SP
            }
        }

        val fillRatio = (chosenHeightPx / availableHeightPx).coerceIn(0f, 1.5f)
        return MushafFitResult(
            fontSizeSp = chosenFont,
            lineHeightSp = chosenLineHeight,
            shouldCenterVertically = shouldCenterShortPage(chosenHeightPx, availableHeightPx),
            fillRatio = fillRatio
        )
    }

    /**
     * Exact slot height for a printed Mushaf page with [lineCount] lines (typically 15).
     */
    fun computeLineSlotHeightDp(availableHeightDp: Float, lineCount: Int): Float {
        if (availableHeightDp <= 0f || lineCount <= 0) return 0f
        return availableHeightDp / lineCount.toFloat()
    }

    /**
     * Splits a pre-laid Arabic Mushaf line into whitespace-delimited tokens for edge-to-edge
     * justified rendering across a fixed-width single line.
     */
    fun splitArabicWords(lineText: String): List<String> {
        return lineText.trim().split(' ').filter { it.isNotEmpty() }
    }

    /**
     * Finds the largest uniform font size (in sp) such that ALL lines on the page fit inside
     * [availableWidthPx] without wrapping or clipping, and stays bounded vertically inside
     * each equal line slot height.
     */
    fun solveUniformSingleLineFontSizeSp(
        lineCount: Int,
        availableWidthPx: Float,
        slotHeightPx: Float,
        scaledDensity: Float,
        maxFontSp: Float = 28f,
        minFontSp: Float = 10f,
        stepSp: Float = 0.5f,
        widthSafetyRatio: Float = 0.975f,
        measureWidestLinePx: (fontSizeSp: Float) -> Float
    ): Float {
        val safeDensity = scaledDensity.coerceAtLeast(0.5f)
        if (lineCount <= 0 || availableWidthPx <= 0f || slotHeightPx <= 0f) {
            return minFontSp
        }
        // Keep ascenders/descenders/tashkeel comfortably inside the fixed line slot height.
        val heightBoundSp = (slotHeightPx / safeDensity) * 0.66f
        val effectiveMax = minOf(maxFontSp, heightBoundSp).coerceAtLeast(minFontSp)
        val targetWidthPx = availableWidthPx * widthSafetyRatio

        var candidate = effectiveMax
        while (candidate >= minFontSp - 0.001f) {
            val widest = measureWidestLinePx(candidate)
            if (widest <= targetWidthPx) {
                return candidate
            }
            candidate -= stepSp
        }
        return minFontSp
    }

    /**
     * Identifies whether a character index range belongs to an ornate U+06DD + Arabic-Indic
     * ayah-end marker token (used for accent-coloring medallions).
     */
    fun isAyahMarkerToken(token: String): Boolean {
        return token.contains('\u06DD')
    }
}
