package com.logicart.sakinah.core.quran

data class DailyWirdProgress(
    val unit: DailyWirdUnit,
    val readCount: Int,
    val targetCount: Int,
    val remainingCount: Int,
    val isCompleted: Boolean,
    val progressFraction: Float
)

object DailyWirdLogic {
    val PAGE_TARGET_OPTIONS = listOf(1, 2, 4, 5, 10)
    val AYAH_TARGET_OPTIONS = listOf(10, 20, 30, 50, 100)

    fun sanitizeTarget(unit: DailyWirdUnit, rawTarget: Int): Int = when (unit) {
        DailyWirdUnit.PAGES -> rawTarget.coerceIn(1, 100)
        DailyWirdUnit.AYAHS -> rawTarget.coerceIn(1, 500)
    }

    fun resolveForDate(
        storedDateIso: String,
        todayIso: String,
        storedPages: Set<Int>,
        storedAyahs: Set<String>
    ): Pair<Set<Int>, Set<String>> {
        return if (storedDateIso == todayIso) {
            storedPages to storedAyahs
        } else {
            emptySet<Int>() to emptySet()
        }
    }

    fun computeProgress(
        unit: DailyWirdUnit,
        target: Int,
        pagesReadToday: Int,
        ayahsReadToday: Int
    ): DailyWirdProgress {
        val safeTarget = sanitizeTarget(unit, target)
        val rawRead = when (unit) {
            DailyWirdUnit.PAGES -> pagesReadToday.coerceAtLeast(0)
            DailyWirdUnit.AYAHS -> ayahsReadToday.coerceAtLeast(0)
        }
        val remaining = (safeTarget - rawRead).coerceAtLeast(0)
        val fraction = (rawRead.toFloat() / safeTarget.toFloat()).coerceIn(0f, 1f)
        return DailyWirdProgress(
            unit = unit,
            readCount = rawRead,
            targetCount = safeTarget,
            remainingCount = remaining,
            isCompleted = remaining == 0,
            progressFraction = fraction
        )
    }
}

object NightModeHelper {
    fun isNightHour(hourOfDay: Int): Boolean {
        val h = hourOfDay.coerceIn(0, 23)
        return h >= 20 || h < 5
    }

    fun isNightOverlayActive(
        mode: QuranReadingMode,
        autoAtNight: Boolean,
        hourOfDay: Int
    ): Boolean {
        return mode == QuranReadingMode.NIGHT || (autoAtNight && isNightHour(hourOfDay))
    }
}

object AutoPageTurnLogic {
    val SPEED_OPTIONS = listOf(5, 10, 15, 20, 30, 45, 60)
    val REPEAT_COUNT_OPTIONS = listOf(3, 5, 10)
    const val DEFAULT_SPEED_SECONDS = 15
    const val ROAD_DEFAULT_SPEED_SECONDS = 20
    const val INTERACTION_PAUSE_MS = 5_000L

    fun sanitizeSpeedSeconds(seconds: Int): Int = seconds.coerceIn(5, 60)

    fun effectiveSpeedSeconds(mode: QuranReadingMode, configuredSeconds: Int): Int {
        val clean = sanitizeSpeedSeconds(configuredSeconds)
        return if (mode == QuranReadingMode.ROAD && configuredSeconds == DEFAULT_SPEED_SECONDS) {
            ROAD_DEFAULT_SPEED_SECONDS
        } else {
            clean
        }
    }

    fun isAutoTurnEnabled(
        mode: QuranReadingMode,
        autoTurnSettingEnabled: Boolean
    ): Boolean {
        return autoTurnSettingEnabled || mode == QuranReadingMode.ROAD
    }

    fun shouldAdvanceTick(
        autoTurnActive: Boolean,
        repeatPageLock: Boolean,
        isUserPaused: Boolean,
        currentPageIndex: Int,
        lastPageIndex: Int
    ): Boolean {
        if (!autoTurnActive || repeatPageLock || isUserPaused) return false
        return currentPageIndex < lastPageIndex
    }

    fun nextPageIndex(
        currentIndex: Int,
        lastPageIndex: Int,
        repeatCurrentPage: Boolean
    ): Int? {
        if (repeatCurrentPage) return currentIndex.coerceIn(0, lastPageIndex.coerceAtLeast(0))
        return if (currentIndex < lastPageIndex) currentIndex + 1 else null
    }

    fun interactionCooldownRemainingMs(
        lastInteractionMs: Long,
        nowMs: Long,
        pauseWindowMs: Long = INTERACTION_PAUSE_MS
    ): Long {
        if (lastInteractionMs <= 0L) return 0L
        val elapsed = (nowMs - lastInteractionMs).coerceAtLeast(0L)
        return (pauseWindowMs - elapsed).coerceAtLeast(0L)
    }
}

object MemorizationProgressLogic {
    fun keyFor(surahNumber: Int, ayahNumber: Int): String = "$surahNumber:$ayahNumber"

    fun countMemorizedInSurah(keys: Set<String>, surahNumber: Int): Int {
        val prefix = "$surahNumber:"
        return keys.count { it.startsWith(prefix) }
    }

    fun memorizedAyahsInSurah(keys: Set<String>, surahNumber: Int): Set<Int> {
        val prefix = "$surahNumber:"
        return keys.mapNotNull { key ->
            if (key.startsWith(prefix)) key.removePrefix(prefix).toIntOrNull() else null
        }.toSet()
    }
}
