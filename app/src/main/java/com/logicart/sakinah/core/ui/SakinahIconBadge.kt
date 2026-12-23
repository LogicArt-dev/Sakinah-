package com.logicart.sakinah.core.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.logicart.sakinah.core.design.LocalSakinahColors2

/**
 * Circular icon badge with brand-tinted background and icon.
 * In Art Mode it gains a subtle dual-tone gradient fill and tinted border glow.
 */
@Composable
fun SakinahIconBadge(
    icon: ImageVector,
    tint: Color,
    modifier: Modifier = Modifier,
    contentDescription: String? = null,
    size: Dp = 44.dp,
    iconSize: Dp = size * 0.5f,
    containerColor: Color? = null
) {
    val tokens = LocalSakinahColors2.current
    val bgAlpha = if (tokens.isArtMode) 0.18f else 0.13f
    val borderColor = if (tokens.isArtMode) tint.copy(alpha = 0.42f) else tint.copy(alpha = 0.24f)

    Surface(
        modifier = modifier.size(size),
        shape = CircleShape,
        color = Color.Transparent,
        border = BorderStroke(1.dp, borderColor)
    ) {
        val fillModifier = if (containerColor != null) {
            Modifier.background(containerColor)
        } else if (tokens.isArtMode) {
            Modifier.background(
                Brush.radialGradient(
                    colors = listOf(
                        tint.copy(alpha = 0.28f),
                        tint.copy(alpha = 0.10f)
                    )
                )
            )
        } else {
            Modifier.background(tint.copy(alpha = bgAlpha))
        }
        Box(
            modifier = fillModifier,
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = tint,
                modifier = Modifier.size(iconSize)
            )
        }
    }
}
