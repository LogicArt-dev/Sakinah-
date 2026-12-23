package com.logicart.sakinah.core.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.logicart.sakinah.core.design.LocalSakinahColors2
import kotlin.math.cos
import kotlin.math.sin

/**
 * Renders a crisp, seamlessly tiled Islamic 8-pointed star (Khatam / Rub el Hizb)
 * geometric background overlay behind [content].
 *
 * Uses pure Compose Canvas geometry so tiling scales sharply across all DPIs
 * and never relies on unsupported ContentScale modes.
 */
@Composable
fun SakinahPatternBackground(
    modifier: Modifier = Modifier,
    tileSize: Dp = 68.dp,
    patternColor: Color? = null,
    alpha: Float? = null,
    strokeWidth: Dp = 0.85.dp,
    content: @Composable BoxScope.() -> Unit
) {
    val tokens = LocalSakinahColors2.current
    val resolvedColor = patternColor ?: tokens.patternOverlay
    val resolvedAlpha = alpha ?: tokens.patternAlpha

    Box(modifier = modifier) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val step = tileSize.toPx().coerceAtLeast(24f)
            val radius = step * 0.36f
            val innerRadius = radius * 0.44f
            val stroke = Stroke(width = strokeWidth.toPx().coerceAtLeast(0.75f))
            val tint = resolvedColor.copy(alpha = resolvedAlpha)
            val starPath = Path()
            val diamondPath = Path()

            var y = step / 2f
            var rowIndex = 0
            while (y - radius < size.height) {
                val xOffset = if (rowIndex % 2 == 1) step / 2f else 0f
                var x = -step / 2f + xOffset
                while (x - radius < size.width) {
                    if (x + radius > 0f && y + radius > 0f) {
                        // Draw 8-pointed Islamic star
                        starPath.reset()
                        for (i in 0 until 16) {
                            val angleRad = Math.toRadians(i * 22.5)
                            val r = if (i % 2 == 0) radius else radius * 0.68f
                            val px = x + r * cos(angleRad).toFloat()
                            val py = y + r * sin(angleRad).toFloat()
                            if (i == 0) starPath.moveTo(px, py) else starPath.lineTo(px, py)
                        }
                        starPath.close()
                        drawPath(path = starPath, color = tint, style = stroke)

                        // Draw subtle inner diamond
                        diamondPath.reset()
                        diamondPath.moveTo(x, y - innerRadius)
                        diamondPath.lineTo(x + innerRadius, y)
                        diamondPath.lineTo(x, y + innerRadius)
                        diamondPath.lineTo(x - innerRadius, y)
                        diamondPath.close()
                        drawPath(path = diamondPath, color = tint, style = stroke)
                    }
                    x += step
                }
                y += step * 0.88f
                rowIndex++
            }
        }
        content()
    }
}
