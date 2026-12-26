package com.logicart.sakinah.feature.quran

import kotlin.math.roundToInt

data class EvaluatedWord(
    val displayText: String,
    val normalizedText: String,
    val isMatched: Boolean
)

data class RecitationEvaluation(
    val expectedNormalized: String,
    val spokenNormalized: String,
    val evaluatedWords: List<EvaluatedWord>,
    val extraWords: List<String>,
    val matchedCount: Int,
    val totalExpected: Int,
    val scorePercent: Int
)

object QuranRecitationEvaluator {

    private val diacriticsAndMarksRegex = Regex(
        "[\u0610-\u061A\u064B-\u065F\u0670\u06D6-\u06DC\u06DF-\u06E8\u06EA-\u06ED\u0640]"
    )
    private val verseMarkerRegex = Regex("﴿[٠-٩0-9]+﴾")
    private val nonArabicWordCharsRegex = Regex("[^\\p{L}\\p{Nd}\\s]")
    private val multiSpaceRegex = Regex("\\s+")

    fun normalizeArabicForRecitation(raw: String): String {
        if (raw.isBlank()) return ""
        val cleaned = raw
            .replace(verseMarkerRegex, " ")
            .replace(diacriticsAndMarksRegex, "")
            .replace('\u0623', '\u0627') // أ -> ا
            .replace('\u0625', '\u0627') // إ -> ا
            .replace('\u0622', '\u0627') // آ -> ا
            .replace('\u0671', '\u0627') // ٱ -> ا
            .replace('\u0649', '\u064A') // ى -> ي
            .replace('\u0626', '\u064A') // ئ -> ي
            .replace('\u0629', '\u0647') // ة -> ه
            .replace(nonArabicWordCharsRegex, " ")
            .replace(multiSpaceRegex, " ")
            .trim()
        return cleaned
    }

    fun evaluate(expectedRaw: String, spokenRaw: String): RecitationEvaluation {
        val displayWords = expectedRaw
            .replace(verseMarkerRegex, " ")
            .trim()
            .split(multiSpaceRegex)
            .filter { it.isNotBlank() }

        val expectedNormTokens = displayWords.map { normalizeArabicForRecitation(it) }
            .filter { it.isNotBlank() }
        val filteredDisplayWords = displayWords.filter { normalizeArabicForRecitation(it).isNotBlank() }

        val spokenNorm = normalizeArabicForRecitation(spokenRaw)
        val spokenWords = if (spokenNorm.isBlank()) {
            emptyList()
        } else {
            spokenNorm.split(multiSpaceRegex).filter { it.isNotBlank() }
        }

        val m = expectedNormTokens.size
        val n = spokenWords.size

        if (m == 0) {
            return RecitationEvaluation(
                expectedNormalized = "",
                spokenNormalized = spokenNorm,
                evaluatedWords = emptyList(),
                extraWords = spokenWords,
                matchedCount = 0,
                totalExpected = 0,
                scorePercent = if (spokenWords.isEmpty()) 100 else 0
            )
        }

        // LCS DP table for order-preserving word-by-word matching
        val dp = Array(m + 1) { IntArray(n + 1) }
        for (i in 1..m) {
            for (j in 1..n) {
                dp[i][j] = if (expectedNormTokens[i - 1] == spokenWords[j - 1]) {
                    dp[i - 1][j - 1] + 1
                } else {
                    maxOf(dp[i - 1][j], dp[i][j - 1])
                }
            }
        }

        val matchedExpected = BooleanArray(m)
        val matchedSpoken = BooleanArray(n)
        var i = m
        var j = n
        while (i > 0 && j > 0) {
            if (expectedNormTokens[i - 1] == spokenWords[j - 1]) {
                matchedExpected[i - 1] = true
                matchedSpoken[j - 1] = true
                i--
                j--
            } else if (dp[i - 1][j] >= dp[i][j - 1]) {
                i--
            } else {
                j--
            }
        }

        val evaluated = filteredDisplayWords.indices.map { idx ->
            EvaluatedWord(
                displayText = filteredDisplayWords[idx],
                normalizedText = expectedNormTokens[idx],
                isMatched = matchedExpected[idx]
            )
        }
        val extra = spokenWords.indices
            .filter { !matchedSpoken[it] }
            .map { spokenWords[it] }

        val matchedCount = matchedExpected.count { it }
        val denominator = maxOf(m, n)
        val scorePercent = ((matchedCount.toFloat() / denominator.toFloat()) * 100f)
            .roundToInt()
            .coerceIn(0, 100)

        return RecitationEvaluation(
            expectedNormalized = expectedNormTokens.joinToString(" "),
            spokenNormalized = spokenNorm,
            evaluatedWords = evaluated,
            extraWords = extra,
            matchedCount = matchedCount,
            totalExpected = m,
            scorePercent = scorePercent
        )
    }
}
