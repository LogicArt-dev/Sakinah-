package com.logicart.sakinah.feature.qibla

import android.hardware.SensorManager
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.logicart.sakinah.core.design.SakinahThemeExt
import com.logicart.sakinah.core.qibla.QiblaCalculator
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

fun accuracyMarginDegrees(accuracy: Int): Double = when (accuracy) {
    SensorManager.SENSOR_STATUS_ACCURACY_HIGH -> 5.0
    SensorManager.SENSOR_STATUS_ACCURACY_MEDIUM -> 10.0
    SensorManager.SENSOR_STATUS_ACCURACY_LOW -> 25.0
    else -> 45.0
}

@Composable
fun QiblaCompassCanvas(
    qiblaBearing: Double?,
    deviceAzimuth: Double,
    accuracy: Int,
    contentDescriptionText: String,
    modifier: Modifier = Modifier
) {
    val colors = SakinahThemeExt.colors
    val outlineColor = colors.outline
    val mutedColor = colors.muted
    val primaryColor = MaterialTheme.colorScheme.primary
    val surfaceColor = colors.surface
    val onBackground = MaterialTheme.colorScheme.onBackground
    val textMeasurer = rememberTextMeasurer()

    val targetRelativeAngle = remember(qiblaBearing, deviceAzimuth) {
        if (qiblaBearing != null) {
            ((qiblaBearing - deviceAzimuth + 360.0) % 360.0).toFloat()
        } else {
            0f
        }
    }

    // Unwrap angle continuously so crossing North (359° -> 1°) animates the short way
    var unwrappedAngle by remember { mutableFloatStateOf(targetRelativeAngle) }
    LaunchedEffect(targetRelativeAngle) {
        val currentNormalized = ((unwrappedAngle % 360f) + 360f) % 360f
        val delta = QiblaCalculator.angularDifference(
            currentNormalized.toDouble(),
            targetRelativeAngle.toDouble()
        ).toFloat()
        unwrappedAngle += delta
    }

    val animatedAngle by animateFloatAsState(
        targetValue = unwrappedAngle,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "qibla_pointer_angle"
    )

    val marginDegrees = remember(accuracy) { accuracyMarginDegrees(accuracy).toFloat() }
    val cardinalStyle = remember(mutedColor) {
        TextStyle(color = mutedColor, fontSize = 14.sp, fontWeight = FontWeight.Bold)
    }
    val northStyle = remember(primaryColor) {
        TextStyle(color = primaryColor, fontSize = 14.sp, fontWeight = FontWeight.Bold)
    }

    val isAligned = remember(qiblaBearing, deviceAzimuth) {
        qiblaBearing != null &&
            kotlin.math.abs(QiblaCalculator.angularDifference(deviceAzimuth, qiblaBearing)) <= 5.0
    }
    val successColor = colors.success
    val goldAccent = SakinahThemeExt.tokens.accentGold

    Canvas(
        modifier = modifier
            .size(300.dp)
            .semantics { contentDescription = contentDescriptionText }
    ) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val radius = min(size.width, size.height) / 2f - 24.dp.toPx()

        // 1. Error margin translucent arc (behind rings & pointer)
        if (qiblaBearing != null) {
            val arcRadius = radius * 0.85f
            drawArc(
                color = (if (isAligned) successColor else goldAccent).copy(alpha = if (isAligned) 0.22f else 0.15f),
                startAngle = animatedAngle - marginDegrees - 90f,
                sweepAngle = marginDegrees * 2f,
                useCenter = true,
                topLeft = Offset(center.x - arcRadius, center.y - arcRadius),
                size = Size(arcRadius * 2f, arcRadius * 2f)
            )
        }

        // 2. Outer ring & subtle inner guide ring (highlights when facing Qibla)
        drawCircle(
            color = if (isAligned) successColor else outlineColor,
            radius = radius,
            center = center,
            style = Stroke(width = (if (isAligned) 3.dp else 2.dp).toPx())
        )
        drawCircle(
            color = outlineColor.copy(alpha = 0.45f),
            radius = radius * 0.65f,
            center = center,
            style = Stroke(width = 1.dp.toPx())
        )

        // 3. Tick marks every 15° (cardinal every 90°, medium every 30°, subtle every 15°)
        for (i in 0 until 24) {
            val angleDeg = i * 15.0
            val angleRad = Math.toRadians(angleDeg - 90.0)
            val isCardinal = i % 6 == 0
            val isMajor = i % 2 == 0
            val innerFactor = when {
                isCardinal -> 0.86f
                isMajor -> 0.91f
                else -> 0.95f
            }
            val inner = radius * innerFactor
            val outer = radius
            val start = Offset(
                center.x + (inner * cos(angleRad)).toFloat(),
                center.y + (inner * sin(angleRad)).toFloat()
            )
            val end = Offset(
                center.x + (outer * cos(angleRad)).toFloat(),
                center.y + (outer * sin(angleRad)).toFloat()
            )
            drawLine(
                color = when {
                    i == 0 -> primaryColor
                    isCardinal -> outlineColor
                    else -> outlineColor.copy(alpha = 0.65f)
                },
                start = start,
                end = end,
                strokeWidth = when {
                    isCardinal -> 2.5.dp
                    isMajor -> 1.5.dp
                    else -> 1.dp
                }.toPx(),
                cap = StrokeCap.Round
            )
        }

        // 4. Static device-forward indicator notch at top
        val notchPath = Path().apply {
            val tipY = center.y - radius - 4.dp.toPx()
            val baseY = center.y - radius - 14.dp.toPx()
            val halfW = 5.dp.toPx()
            moveTo(center.x, tipY)
            lineTo(center.x - halfW, baseY)
            lineTo(center.x + halfW, baseY)
            close()
        }
        drawPath(path = notchPath, color = primaryColor)

        // 5. Cardinal labels (N, E, S, W) positioned inside ring
        val cardinals = listOf(
            "N" to -90.0,
            "E" to 0.0,
            "S" to 90.0,
            "W" to 180.0
        )
        val labelRadius = radius * 0.75f
        cardinals.forEach { (label, deg) ->
            val rad = Math.toRadians(deg)
            val measured = textMeasurer.measure(
                text = label,
                style = if (label == "N") northStyle else cardinalStyle
            )
            val x = center.x + (labelRadius * cos(rad)).toFloat() - measured.size.width / 2f
            val y = center.y + (labelRadius * sin(rad)).toFloat() - measured.size.height / 2f
            drawText(measured, topLeft = Offset(x, y))
        }

        // 6. Rotating Qibla pointer + Kaaba emblem at tip
        if (qiblaBearing != null) {
            val qiblaRad = Math.toRadians(animatedAngle.toDouble() - 90.0)
            val pointerEnd = Offset(
                center.x + (radius * 0.85f * cos(qiblaRad)).toFloat(),
                center.y + (radius * 0.85f * sin(qiblaRad)).toFloat()
            )
            drawLine(
                color = goldAccent,
                start = center,
                end = pointerEnd,
                strokeWidth = 4.dp.toPx(),
                cap = StrokeCap.Round
            )
            // Outer gold medallion
            drawCircle(
                color = goldAccent,
                radius = 12.dp.toPx(),
                center = pointerEnd
            )
            // Geometric Kaaba marker inside medallion (crisp across all Android versions)
            val kaabaSize = 10.dp.toPx()
            val kaabaTopLeft = Offset(
                pointerEnd.x - kaabaSize / 2f,
                pointerEnd.y - kaabaSize / 2f
            )
            drawRoundRect(
                color = surfaceColor,
                topLeft = kaabaTopLeft,
                size = Size(kaabaSize, kaabaSize),
                cornerRadius = CornerRadius(1.5.dp.toPx(), 1.5.dp.toPx())
            )
            drawLine(
                color = goldAccent,
                start = Offset(kaabaTopLeft.x + 1.dp.toPx(), kaabaTopLeft.y + kaabaSize * 0.35f),
                end = Offset(kaabaTopLeft.x + kaabaSize - 1.dp.toPx(), kaabaTopLeft.y + kaabaSize * 0.35f),
                strokeWidth = 1.5.dp.toPx()
            )
        }

        // 7. Static center pivot dot
        drawCircle(
            color = onBackground,
            radius = 5.dp.toPx(),
            center = center
        )
        drawCircle(
            color = surfaceColor,
            radius = 2.dp.toPx(),
            center = center
        )
    }
}

/**
 * Offline vector bearing view showing user position and true-North Qibla direction.
 * No external maps, WebView, or networking required.
 */
@Composable
fun QiblaBearingMapCanvas(
    qiblaBearing: Double?,
    contentDescriptionText: String,
    modifier: Modifier = Modifier
) {
    val colors = SakinahThemeExt.colors
    val goldAccent = SakinahThemeExt.tokens.accentGold
    val outlineColor = colors.outline
    val mutedColor = colors.muted
    val primaryColor = MaterialTheme.colorScheme.primary
    val surfaceColor = colors.surface
    val textMeasurer = rememberTextMeasurer()

    val northStyle = remember(primaryColor) {
        TextStyle(color = primaryColor, fontSize = 12.sp, fontWeight = FontWeight.Bold)
    }
    val labelStyle = remember(mutedColor) {
        TextStyle(color = mutedColor, fontSize = 11.sp, fontWeight = FontWeight.Medium)
    }

    Canvas(
        modifier = modifier
            .size(300.dp)
            .semantics { contentDescription = contentDescriptionText }
    ) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val radius = min(size.width, size.height) / 2f - 20.dp.toPx()

        // Subtle offline coordinate grid clipped inside circular bounds
        val step = size.width / 6f
        for (i in 1..5) {
            val pos = step * i
            drawLine(
                color = outlineColor.copy(alpha = 0.35f),
                start = Offset(pos, 16.dp.toPx()),
                end = Offset(pos, size.height - 16.dp.toPx()),
                strokeWidth = 1.dp.toPx()
            )
            drawLine(
                color = outlineColor.copy(alpha = 0.35f),
                start = Offset(16.dp.toPx(), pos),
                end = Offset(size.width - 16.dp.toPx(), pos),
                strokeWidth = 1.dp.toPx()
            )
        }

        // True North axis line
        drawLine(
            color = primaryColor.copy(alpha = 0.45f),
            start = center,
            end = Offset(center.x, center.y - radius),
            strokeWidth = 1.5.dp.toPx(),
            cap = StrokeCap.Round
        )
        val nLabel = textMeasurer.measure("N", northStyle)
        drawText(
            nLabel,
            topLeft = Offset(
                center.x - nLabel.size.width / 2f,
                center.y - radius - nLabel.size.height - 2.dp.toPx()
            )
        )

        // Bearing circle
        drawCircle(
            color = outlineColor,
            radius = radius,
            center = center,
            style = Stroke(width = 2.dp.toPx())
        )

        if (qiblaBearing != null) {
            // Dashed geodesic direction line from user to Kaaba bearing
            val rad = Math.toRadians(qiblaBearing - 90.0)
            val targetEnd = Offset(
                center.x + (radius * 0.85f * cos(rad)).toFloat(),
                center.y + (radius * 0.85f * sin(rad)).toFloat()
            )
            drawLine(
                color = goldAccent,
                start = center,
                end = targetEnd,
                strokeWidth = 3.dp.toPx(),
                cap = StrokeCap.Round,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f))
            )

            // Bearing arc from true North
            val arcRadius = radius * 0.32f
            val sweep = ((qiblaBearing + 360.0) % 360.0).toFloat()
            drawArc(
                color = goldAccent.copy(alpha = 0.25f),
                startAngle = -90f,
                sweepAngle = sweep,
                useCenter = true,
                topLeft = Offset(center.x - arcRadius, center.y - arcRadius),
                size = Size(arcRadius * 2f, arcRadius * 2f)
            )

            // Kaaba destination marker
            drawCircle(color = goldAccent, radius = 12.dp.toPx(), center = targetEnd)
            val kaabaSize = 10.dp.toPx()
            drawRoundRect(
                color = surfaceColor,
                topLeft = Offset(targetEnd.x - kaabaSize / 2f, targetEnd.y - kaabaSize / 2f),
                size = Size(kaabaSize, kaabaSize),
                cornerRadius = CornerRadius(1.5.dp.toPx(), 1.5.dp.toPx())
            )
        }

        // User location pin at center
        drawCircle(color = primaryColor.copy(alpha = 0.2f), radius = 14.dp.toPx(), center = center)
        drawCircle(color = primaryColor, radius = 7.dp.toPx(), center = center)
        val youLabel = textMeasurer.measure("•", labelStyle)
        drawText(youLabel, topLeft = Offset(center.x - youLabel.size.width / 2f, center.y + 16.dp.toPx()))
    }
}
