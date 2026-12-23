package com.logicart.sakinah.core.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.logicart.sakinah.core.design.LocalSakinahColors2

/**
 * Branded Sakinah card that adapts distinctly between Logic Mode and Art Mode:
 * - Logic Mode: sharp 12dp corners, flat white surface, thin hairline border, zero shadow/gradient.
 * - Art Mode: rounded 16dp corners, cyber-navy-to-circuit-gray gradient, subtle magenta glow elevation.
 */
@Composable
fun SakinahCard(
    modifier: Modifier = Modifier,
    showPattern: Boolean = false,
    accentBorderColor: Color? = null,
    patternColor: Color? = null,
    patternAlpha: Float? = null,
    containerBrush: Brush? = null,
    containerColor: Color? = null,
    cornerRadius: Dp? = null,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val tokens = LocalSakinahColors2.current
    val resolvedRadius = cornerRadius ?: tokens.cardCornerRadius
    val shape = RoundedCornerShape(resolvedRadius)
    val borderColor = accentBorderColor
        ?: if (tokens.isArtMode) tokens.accentPrimary.copy(alpha = 0.22f) else tokens.cardBorder
    val borderWidth = if (tokens.isArtMode) 1.dp else 1.dp

    val shadowModifier = if (tokens.isArtMode && tokens.cardElevation > 0.dp) {
        Modifier.shadow(
            elevation = tokens.cardElevation,
            shape = shape,
            ambientColor = tokens.glowColor.copy(alpha = 0.24f),
            spotColor = tokens.glowColor.copy(alpha = 0.28f)
        )
    } else {
        Modifier
    }

    val backgroundModifier = when {
        containerBrush != null -> Modifier.background(containerBrush)
        containerColor != null -> Modifier.background(containerColor)
        tokens.isArtMode -> Modifier.background(tokens.cardGradient)
        else -> Modifier.background(tokens.surface)
    }

    Surface(
        modifier = modifier
            .then(shadowModifier),
        shape = shape,
        color = Color.Transparent,
        border = BorderStroke(borderWidth, borderColor),
        tonalElevation = 0.dp,
        shadowElevation = 0.dp
    ) {
        val innerModifier = Modifier
            .fillMaxWidth()
            .then(backgroundModifier)
            .then(
                if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier
            )

        if (showPattern) {
            SakinahPatternBackground(
                modifier = innerModifier,
                tileSize = 64.dp,
                patternColor = patternColor ?: accentBorderColor ?: tokens.patternOverlay,
                alpha = patternAlpha ?: if (tokens.isArtMode) 0.075f else 0.035f,
                content = content
            )
        } else {
            Box(
                modifier = innerModifier,
                content = content
            )
        }
    }
}
