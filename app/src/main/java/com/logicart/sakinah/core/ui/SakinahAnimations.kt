package com.logicart.sakinah.core.ui

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import kotlinx.coroutines.delay

/**
 * Gentle breathing alpha animation (0.85 -> 1.0 over 1.8s) used for Art Mode hero countdowns.
 */
@Composable
fun rememberBreathingAlpha(
    enabled: Boolean = true,
    minAlpha: Float = 0.85f,
    maxAlpha: Float = 1f,
    durationMillis: Int = 1800,
    label: String = "breathing_alpha"
): Float {
    if (!enabled) return 1f
    val transition = rememberInfiniteTransition(label = label)
    val value by transition.animateFloat(
        initialValue = minAlpha,
        targetValue = maxAlpha,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = durationMillis, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "${label}_value"
    )
    return value
}

/**
 * Infinite gentle scale pulse (e.g., 1.0 -> 1.3 over 2.0s for the next-prayer dot indicator).
 */
@Composable
fun rememberPulseScale(
    enabled: Boolean = true,
    minScale: Float = 1f,
    maxScale: Float = 1.3f,
    durationMillis: Int = 2000,
    label: String = "pulse_scale"
): Float {
    if (!enabled) return 1f
    val transition = rememberInfiniteTransition(label = label)
    val scale by transition.animateFloat(
        initialValue = minScale,
        targetValue = maxScale,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = durationMillis, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "${label}_value"
    )
    return scale
}

/**
 * Staggered entrance fade + vertical slide-up animation (400ms, FastOutSlowInEasing).
 */
@Composable
fun StaggeredFadeIn(
    index: Int,
    modifier: Modifier = Modifier,
    staggerDelayMs: Long = 55L,
    slideOffsetPx: Float = 26f,
    content: @Composable () -> Unit
) {
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(index) {
        val cappedDelay = (index.coerceIn(0, 10)) * staggerDelayMs
        if (cappedDelay > 0L) delay(cappedDelay)
        visible = true
    }

    val alpha by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = tween(durationMillis = 400, easing = FastOutSlowInEasing),
        label = "stagger_alpha_$index"
    )
    val translationY by animateFloatAsState(
        targetValue = if (visible) 0f else slideOffsetPx,
        animationSpec = tween(durationMillis = 400, easing = FastOutSlowInEasing),
        label = "stagger_offset_$index"
    )

    Box(
        modifier = modifier.graphicsLayer {
            this.alpha = alpha
            this.translationY = translationY
        }
    ) {
        content()
    }
}
