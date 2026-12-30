package com.logicart.sakinah.core.design

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

// Extended color palette beyond Material 3's standard roles
data class SakinahExtendedColors(
    val background: Color,
    val surface: Color,
    val surfaceVariant: Color,
    val card: Color,
    val outline: Color,
    val primaryAccent: Color,
    val secondaryAccent: Color,
    val tertiaryAccent: Color,
    val muted: Color,
    val success: Color
)

val LocalSakinahColors = staticCompositionLocalOf {
    SakinahExtendedColors(
        background = LogicBlack,
        surface = CyberNavy,
        surfaceVariant = CircuitGray,
        card = CircuitGray,
        outline = OutlineDark,
        primaryAccent = ArtMagenta,
        secondaryAccent = CreativeViolet,
        tertiaryAccent = LogicCyan,
        muted = MutedGray,
        success = SignalLime
    )
}

private val LogicColorScheme = lightColorScheme(
    primary = LogicCyanDark,
    onPrimary = PureWhite,
    primaryContainer = LogicCyan.copy(alpha = 0.14f),
    onPrimaryContainer = LogicBlack,
    secondary = SignalLimeDark,
    onSecondary = PureWhite,
    tertiary = SakinahOrangeDark,
    onTertiary = PureWhite,
    background = PureWhite,
    onBackground = LogicBlack,
    surface = PureWhite,
    onSurface = LogicBlack,
    surfaceVariant = SurfaceLight,
    onSurfaceVariant = LogicBlack,
    outline = OutlineLight,
    error = ErrorLogicDark,
    onError = PureWhite
)

private val LogicExtendedColors = SakinahExtendedColors(
    background = PureWhite,
    surface = PureWhite,
    surfaceVariant = SurfaceLight,
    card = SurfaceLight,
    outline = OutlineLight,
    primaryAccent = LogicCyanDark,
    secondaryAccent = SignalLimeDark,
    tertiaryAccent = SakinahOrangeDark,
    muted = MutedGrayDarker,
    success = SignalLimeDark
)

private val ArtColorScheme = darkColorScheme(
    primary = ArtMagenta,
    onPrimary = PureWhite,
    primaryContainer = ArtMagenta.copy(alpha = 0.20f),
    onPrimaryContainer = PureWhite,
    secondary = CreativeViolet,
    onSecondary = PureWhite,
    tertiary = LogicCyan,
    onTertiary = LogicBlack,
    background = LogicBlack,
    onBackground = PureWhite,
    surface = CyberNavy,
    onSurface = PureWhite,
    surfaceVariant = CircuitGray,
    onSurfaceVariant = PureWhite,
    outline = OutlineDark,
    error = ErrorDark,
    onError = PureWhite
)

private val ArtExtendedColors = SakinahExtendedColors(
    background = LogicBlack,
    surface = CyberNavy,
    surfaceVariant = CircuitGray,
    card = CircuitGray,
    outline = OutlineDark,
    primaryAccent = ArtMagenta,
    secondaryAccent = CreativeViolet,
    tertiaryAccent = LogicCyan,
    muted = MutedGray,
    success = SignalLime
)

@Composable
fun SakinahTheme(
    mode: ThemeMode = ThemeMode.ART,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val config = context.resources.configuration

    val isArabic = remember(config) {
        val locales = config.locales
        !locales.isEmpty && locales[0].language.equals("ar", ignoreCase = true)
    }
    val typography = if (isArabic) ArabicTypography else EnglishTypography

    val colorScheme = when (mode) {
        ThemeMode.LOGIC -> LogicColorScheme
        ThemeMode.ART -> ArtColorScheme
    }
    val extendedColors = when (mode) {
        ThemeMode.LOGIC -> LogicExtendedColors
        ThemeMode.ART -> ArtExtendedColors
    }
    val tokens = when (mode) {
        ThemeMode.LOGIC -> LogicColors
        ThemeMode.ART -> ArtColors
    }
    val isArtMode = mode == ThemeMode.ART

    CompositionLocalProvider(
        LocalSakinahColors provides extendedColors,
        LocalSakinahColors2 provides tokens,
        LocalIsArtMode provides isArtMode
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            content = content
        )
    }
}

// Convenience accessor
object SakinahThemeExt {
    val colors: SakinahExtendedColors
        @Composable get() = LocalSakinahColors.current

    val tokens: SakinahColors
        @Composable get() = LocalSakinahColors2.current

    val isArtMode: Boolean
        @Composable get() = LocalIsArtMode.current
}

