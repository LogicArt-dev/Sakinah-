package com.logicart.sakinah.core.design

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Extended brand token palette for Sakinah Phase 10.
 * Zero raw hex literals are used here — every color derives from [Color.kt].
 */
data class SakinahColors(
    val isArtMode: Boolean,
    val background: Color,
    val surface: Color,
    val surfaceVariant: Color,
    val cardBorder: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textTertiary: Color,
    val accentPrimary: Color,
    val accentSecondary: Color,
    val accentWarm: Color,
    val accentGold: Color,
    val accentViolet: Color,
    val accentSuccess: Color,
    val accentMagenta: Color,
    val accentCyan: Color,
    val accentLime: Color,
    val patternOverlay: Color,
    val patternAlpha: Float,
    val cardCornerRadius: Dp,
    val cardElevation: Dp,
    val heroCornerRadius: Dp,
    val heroGradient: Brush,
    val cardGradient: Brush,
    val accentGradient: Brush,
    val dailyNameAccent: Color,
    val glowColor: Color,
    val onAccentPrimary: Color
)

val LogicColors = SakinahColors(
    isArtMode = false,
    background = PureWhite,
    surface = PureWhite,
    surfaceVariant = SurfaceLight,
    cardBorder = OutlineLight,
    textPrimary = LogicBlack,
    textSecondary = MutedGrayDarker,
    textTertiary = MutedGrayDark,
    accentPrimary = LogicCyanDark,
    accentSecondary = SignalLimeDark,
    accentWarm = SakinahOrangeDark,
    accentGold = SakinahGoldDark,
    accentViolet = CreativeVioletDark,
    accentSuccess = SignalLimeDark,
    accentMagenta = ArtMagentaDark,
    accentCyan = LogicCyanDark,
    accentLime = SignalLimeDark,
    patternOverlay = LogicCyanDark,
    patternAlpha = 0.045f,
    cardCornerRadius = 12.dp,
    cardElevation = 0.dp,
    heroCornerRadius = 24.dp,
    heroGradient = Brush.verticalGradient(
        colors = listOf(
            LogicCyanDark.copy(alpha = 0.14f),
            SignalLimeDark.copy(alpha = 0.09f),
            PureWhite
        )
    ),
    cardGradient = Brush.verticalGradient(
        colors = listOf(
            PureWhite,
            PureWhite
        )
    ),
    accentGradient = Brush.linearGradient(
        colors = listOf(
            LogicCyanDark,
            SignalLimeDark
        )
    ),
    dailyNameAccent = SakinahOrangeDark,
    glowColor = Color.Transparent,
    onAccentPrimary = PureWhite
)

val ArtColors = SakinahColors(
    isArtMode = true,
    background = LogicBlack,
    surface = CyberNavy,
    surfaceVariant = CircuitGray,
    cardBorder = OutlineDark,
    textPrimary = PureWhite,
    textSecondary = MutedGray,
    textTertiary = MutedGray.copy(alpha = 0.8f),
    accentPrimary = ArtMagenta,
    accentSecondary = SakinahGold,
    accentWarm = SakinahOrange,
    accentGold = SakinahGold,
    accentViolet = CreativeViolet,
    accentSuccess = SignalLime,
    accentMagenta = ArtMagenta,
    accentCyan = LogicCyan,
    accentLime = SakinahLimeGreen,
    patternOverlay = SakinahGold,
    patternAlpha = 0.08f,
    cardCornerRadius = 16.dp,
    cardElevation = 4.dp,
    heroCornerRadius = 32.dp,
    heroGradient = Brush.verticalGradient(
        colors = listOf(
            CreativeViolet.copy(alpha = 0.42f),
            ArtMagenta.copy(alpha = 0.26f),
            CyberNavy,
            LogicBlack
        )
    ),
    cardGradient = Brush.linearGradient(
        colors = listOf(
            CyberNavy,
            CircuitGray
        )
    ),
    accentGradient = Brush.linearGradient(
        colors = listOf(
            ArtMagenta,
            CreativeViolet,
            LogicCyan
        )
    ),
    dailyNameAccent = SakinahGold,
    glowColor = ArtMagenta,
    onAccentPrimary = PureWhite
)

val LocalSakinahColors2 = staticCompositionLocalOf { LogicColors }
val LocalIsArtMode = staticCompositionLocalOf { false }

/**
 * Rotating LogicArt + Sakinah brand accent palette used for Quran Juz badges,
 * Surah rows, and multi-color sections.
 */
fun SakinahColors.brandAccentCycle(): List<Color> = listOf(
    accentCyan,
    accentLime,
    accentWarm,
    accentViolet,
    accentMagenta,
    accentGold,
    accentSuccess
)

fun SakinahColors.juzColor(juzNumber: Int): Color {
    val cycle = brandAccentCycle()
    val index = ((juzNumber - 1).coerceAtLeast(0)) % cycle.size
    return cycle[index]
}
