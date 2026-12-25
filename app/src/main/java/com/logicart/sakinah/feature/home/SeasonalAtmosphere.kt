package com.logicart.sakinah.feature.home

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.logicart.sakinah.R
import com.logicart.sakinah.core.design.CairoFamily
import com.logicart.sakinah.core.design.SakinahThemeExt
import com.logicart.sakinah.core.occasions.Occasion
import com.logicart.sakinah.core.occasions.OccasionState
import com.logicart.sakinah.core.ui.SakinahCard
import com.logicart.sakinah.core.utils.ArabicNumerals

private data class FloatingParticleSeed(
    val xFraction: Float,
    val yOffsetFraction: Float,
    val radiusDp: Float,
    val speedMultiplier: Float,
    val colorIndex: Int
)

@Composable
fun SeasonalHeroOverlay(
    occasionState: OccasionState,
    animationsEnabled: Boolean,
    modifier: Modifier = Modifier
) {
    val occasion = occasionState.primaryOccasion
    if (occasion == Occasion.NONE) return

    val tokens = SakinahThemeExt.tokens
    val transition = if (animationsEnabled) {
        rememberInfiniteTransition(label = "seasonal_hero_overlay")
    } else {
        null
    }

    val swingAngle by if (transition != null) {
        transition.animateFloat(
            initialValue = -6f,
            targetValue = 6f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 3000, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "lantern_swing"
        )
    } else {
        remember { androidx.compose.runtime.mutableFloatStateOf(0f) }
    }

    val twinkleAlpha by if (transition != null) {
        transition.animateFloat(
            initialValue = 0.35f,
            targetValue = 0.9f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2200, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "star_twinkle"
        )
    } else {
        remember { androidx.compose.runtime.mutableFloatStateOf(0.65f) }
    }

    val particleProgress by if (transition != null) {
        transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 9000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "particle_drift"
        )
    } else {
        remember { androidx.compose.runtime.mutableFloatStateOf(0.35f) }
    }

    val particleSeeds = remember {
        listOf(
            FloatingParticleSeed(0.08f, 0.15f, 2.2f, 1.0f, 0),
            FloatingParticleSeed(0.16f, 0.55f, 1.8f, 1.3f, 1),
            FloatingParticleSeed(0.24f, 0.82f, 2.5f, 0.8f, 2),
            FloatingParticleSeed(0.35f, 0.32f, 1.6f, 1.1f, 0),
            FloatingParticleSeed(0.68f, 0.22f, 1.8f, 1.2f, 1),
            FloatingParticleSeed(0.78f, 0.68f, 2.4f, 0.9f, 2),
            FloatingParticleSeed(0.88f, 0.40f, 2.0f, 1.4f, 0),
            FloatingParticleSeed(0.93f, 0.85f, 2.2f, 1.0f, 1)
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .testTag("seasonal_hero_overlay")
    ) {
        // Lightweight particle backdrop on Ramadan & Eid Fitr
        if (occasion == Occasion.RAMADAN || occasion == Occasion.EID_FITR) {
            val palette = if (occasion == Occasion.RAMADAN) {
                listOf(tokens.accentGold, tokens.accentWarm, tokens.accentMagenta)
            } else {
                listOf(tokens.accentGold, tokens.accentMagenta, tokens.accentCyan)
            }
            Canvas(modifier = Modifier.fillMaxSize()) {
                val h = size.height
                val w = size.width
                particleSeeds.forEach { seed ->
                    val rawY = (seed.yOffsetFraction - particleProgress * seed.speedMultiplier)
                    val wrappedY = ((rawY % 1f) + 1f) % 1f
                    val center = Offset(x = w * seed.xFraction, y = h * wrappedY)
                    val radiusPx = seed.radiusDp.dp.toPx()
                    val color = palette[seed.colorIndex % palette.size]
                    drawCircle(
                        color = color.copy(alpha = 0.26f),
                        radius = radiusPx,
                        center = center
                    )
                }
            }
        }

        when (occasion) {
            Occasion.RAMADAN -> {
                // Hanging Lanterns at top corners
                Icon(
                    painter = painterResource(id = R.drawable.fanous_lantern),
                    contentDescription = null,
                    tint = tokens.accentGold,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(start = 16.dp, top = 4.dp)
                        .size(width = 40.dp, height = 60.dp)
                        .graphicsLayer {
                            rotationZ = swingAngle
                            transformOrigin = TransformOrigin(0.5f, 0f)
                        }
                )
                Icon(
                    painter = painterResource(id = R.drawable.fanous_lantern),
                    contentDescription = null,
                    tint = tokens.accentWarm,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(end = 16.dp, top = 4.dp)
                        .size(width = 36.dp, height = 54.dp)
                        .graphicsLayer {
                            rotationZ = -swingAngle
                            transformOrigin = TransformOrigin(0.5f, 0f)
                        }
                )
                Icon(
                    painter = painterResource(id = R.drawable.crescent_moon),
                    contentDescription = null,
                    tint = tokens.accentGold.copy(alpha = twinkleAlpha),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(end = 64.dp, top = 14.dp)
                        .size(22.dp)
                )
                Icon(
                    painter = painterResource(id = R.drawable.star_eight),
                    contentDescription = null,
                    tint = tokens.accentGold.copy(alpha = twinkleAlpha),
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(start = 24.dp, bottom = 18.dp)
                        .size(16.dp)
                )
                Icon(
                    painter = painterResource(id = R.drawable.star_eight),
                    contentDescription = null,
                    tint = tokens.accentWarm.copy(alpha = 1.15f - twinkleAlpha),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 24.dp, bottom = 18.dp)
                        .size(14.dp)
                )
            }

            Occasion.EID_FITR -> {
                Icon(
                    painter = painterResource(id = R.drawable.crescent_moon),
                    contentDescription = null,
                    tint = tokens.accentGold,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(start = 18.dp, top = 16.dp)
                        .size(30.dp)
                )
                Icon(
                    painter = painterResource(id = R.drawable.star_eight),
                    contentDescription = null,
                    tint = tokens.accentMagenta.copy(alpha = twinkleAlpha),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(end = 20.dp, top = 18.dp)
                        .size(24.dp)
                )
                Icon(
                    painter = painterResource(id = R.drawable.star_eight),
                    contentDescription = null,
                    tint = tokens.accentCyan.copy(alpha = 1.1f - twinkleAlpha),
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(start = 22.dp, bottom = 18.dp)
                        .size(18.dp)
                )
            }

            Occasion.EID_ADHA -> {
                Icon(
                    painter = painterResource(id = R.drawable.crescent_moon),
                    contentDescription = null,
                    tint = tokens.accentGold,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(start = 18.dp, top = 16.dp)
                        .size(28.dp)
                )
                Icon(
                    painter = painterResource(id = R.drawable.star_eight),
                    contentDescription = null,
                    tint = tokens.accentLime.copy(alpha = twinkleAlpha),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(end = 18.dp, top = 16.dp)
                        .size(24.dp)
                )
                Icon(
                    painter = painterResource(id = R.drawable.star_eight),
                    contentDescription = null,
                    tint = tokens.accentGold.copy(alpha = 0.7f),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 22.dp, bottom = 18.dp)
                        .size(18.dp)
                )
            }

            Occasion.ARAFAH, Occasion.HIJRI_NEW_YEAR, Occasion.ASHURA -> {
                Icon(
                    painter = painterResource(id = R.drawable.crescent_moon),
                    contentDescription = null,
                    tint = tokens.accentGold.copy(alpha = twinkleAlpha),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(start = 18.dp, top = 16.dp)
                        .size(26.dp)
                )
                Icon(
                    painter = painterResource(id = R.drawable.star_eight),
                    contentDescription = null,
                    tint = tokens.accentCyan.copy(alpha = twinkleAlpha),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(end = 20.dp, top = 18.dp)
                        .size(20.dp)
                )
            }

            Occasion.FRIDAY -> {
                Icon(
                    painter = painterResource(id = R.drawable.star_eight),
                    contentDescription = null,
                    tint = tokens.accentGold.copy(alpha = 0.5f),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(end = 18.dp, top = 16.dp)
                        .size(20.dp)
                )
            }

            Occasion.NONE -> Unit
        }
    }
}

private data class SeasonalBannerVisuals(
    @StringRes val titleRes: Int,
    @StringRes val subtitleRes: Int,
    @DrawableRes val iconRes: Int,
    val accent: Color,
    val formatWithHijriYear: Boolean = false
)

@Composable
fun SeasonalGreetingBanner(
    occasionState: OccasionState,
    hijriYear: Int,
    isArabic: Boolean,
    modifier: Modifier = Modifier
) {
    val occasion = occasionState.primaryOccasion
    if (occasion == Occasion.NONE) return

    val tokens = SakinahThemeExt.tokens
    val visuals = when (occasion) {
        Occasion.RAMADAN -> SeasonalBannerVisuals(
            titleRes = R.string.ramadan_greeting_title,
            subtitleRes = R.string.ramadan_greeting_subtitle,
            iconRes = R.drawable.fanous_lantern,
            accent = tokens.accentGold
        )
        Occasion.EID_FITR -> SeasonalBannerVisuals(
            titleRes = R.string.eid_fitr_greeting_title,
            subtitleRes = R.string.eid_fitr_greeting_subtitle,
            iconRes = R.drawable.crescent_moon,
            accent = if (tokens.isArtMode) tokens.accentMagenta else tokens.accentGold
        )
        Occasion.EID_ADHA -> SeasonalBannerVisuals(
            titleRes = R.string.eid_adha_greeting_title,
            subtitleRes = R.string.eid_adha_takbeer_subtitle,
            iconRes = R.drawable.star_eight,
            accent = tokens.accentLime
        )
        Occasion.ARAFAH -> SeasonalBannerVisuals(
            titleRes = R.string.arafah_greeting_title,
            subtitleRes = R.string.arafah_dua_subtitle,
            iconRes = R.drawable.crescent_moon,
            accent = tokens.accentGold
        )
        Occasion.HIJRI_NEW_YEAR -> SeasonalBannerVisuals(
            titleRes = R.string.hijri_new_year_greeting_title,
            subtitleRes = R.string.hijri_new_year_greeting_subtitle,
            iconRes = R.drawable.crescent_moon,
            accent = tokens.accentCyan,
            formatWithHijriYear = true
        )
        Occasion.ASHURA -> SeasonalBannerVisuals(
            titleRes = R.string.ashura_greeting_title,
            subtitleRes = R.string.ashura_greeting_subtitle,
            iconRes = R.drawable.star_eight,
            accent = tokens.accentViolet
        )
        Occasion.FRIDAY -> SeasonalBannerVisuals(
            titleRes = R.string.friday_greeting_title,
            subtitleRes = R.string.friday_greeting_subtitle,
            iconRes = R.drawable.star_eight,
            accent = tokens.accentGold
        )
        Occasion.NONE -> return
    }

    val yearStr = if (isArabic) ArabicNumerals.toArabicIndic(hijriYear) else hijriYear.toString()
    val titleText = if (visuals.formatWithHijriYear) {
        stringResource(visuals.titleRes, yearStr)
    } else {
        stringResource(visuals.titleRes)
    }
    val subtitleText = stringResource(visuals.subtitleRes)

    SakinahCard(
        showPattern = true,
        patternColor = visuals.accent,
        patternAlpha = if (tokens.isArtMode) 0.09f else 0.045f,
        accentBorderColor = visuals.accent.copy(alpha = 0.55f),
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 16.dp)
            .testTag("home_seasonal_banner")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .background(
                        color = visuals.accent.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(12.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(id = visuals.iconRes),
                    contentDescription = null,
                    tint = visuals.accent,
                    modifier = Modifier.size(24.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = titleText,
                    fontFamily = if (isArabic) CairoFamily else MaterialTheme.typography.titleSmall.fontFamily,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = visuals.accent
                )
                Text(
                    text = subtitleText,
                    fontFamily = if (isArabic) CairoFamily else MaterialTheme.typography.bodySmall.fontFamily,
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.textSecondary
                )
            }
            if (occasionState.isFriday && occasion != Occasion.FRIDAY) {
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = tokens.accentGold.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, tokens.accentGold.copy(alpha = 0.55f))
                ) {
                    Text(
                        text = stringResource(R.string.home_jumuah_badge),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = tokens.accentGold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
        }
    }
}
