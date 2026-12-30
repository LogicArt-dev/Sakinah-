package com.logicart.sakinah.feature.ruqyah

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
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.FastForward
import androidx.compose.material.icons.outlined.FastRewind
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Repeat
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.logicart.sakinah.R
import com.logicart.sakinah.core.audio.RuqyahPlaybackState
import com.logicart.sakinah.core.data.prefs.SettingsRepository
import com.logicart.sakinah.core.design.ArtMagenta
import com.logicart.sakinah.core.design.CairoFamily
import com.logicart.sakinah.core.design.CreativeViolet
import com.logicart.sakinah.core.design.CyberNavy
import com.logicart.sakinah.core.design.LogicBlack
import com.logicart.sakinah.core.design.MutedGray
import com.logicart.sakinah.core.design.PureWhite
import com.logicart.sakinah.core.design.QuranFontFamily
import com.logicart.sakinah.core.design.SakinahGold
import com.logicart.sakinah.core.design.SakinahThemeExt
import com.logicart.sakinah.core.packs.PackIds
import com.logicart.sakinah.core.packs.ui.PackDownloadCard
import com.logicart.sakinah.core.ui.SakinahCard
import com.logicart.sakinah.core.ui.isArabicLocale
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

private const val SKIP_STEP_MS = 15_000L

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun RuqyahPlayerScreen(
    onBack: () -> Unit,
    viewModel: RuqyahViewModel = hiltViewModel()
) {
    val playback by viewModel.playbackState.collectAsStateWithLifecycle()
    val ruqyahPackState by viewModel.ruqyahPackState.collectAsStateWithLifecycle()
    val settings by viewModel.ruqyahSettings.collectAsStateWithLifecycle()
    val sections by viewModel.sections.collectAsStateWithLifecycle()

    val tokens = SakinahThemeExt.tokens
    val gold = tokens.accentGold
    val isArabic = isArabicLocale()

    val effectiveLoop = if (playback.isPlaying || playback.isPaused) playback.loopEnabled else settings.loopEnabled
    val effectiveSpeed = if (playback.isPlaying || playback.isPaused) playback.speed else settings.playbackSpeed
    val displayedPosMs = if (playback.isPlaying || playback.isPaused) {
        playback.positionMs
    } else {
        settings.lastPositionMs
    }

    var selectedSleepMinutes by remember { mutableIntStateOf(0) }
    LaunchedEffect(playback.sleepTimerRemainingSec) {
        if (playback.sleepTimerRemainingSec <= 0) {
            selectedSleepMinutes = 0
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = tokens.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.ruqyah_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = tokens.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("ruqyah_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.back),
                            tint = tokens.textPrimary
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = tokens.background)
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 36.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    if (playback.assetAvailable) {
                        RuqyahHeroPlayerCard(
                            playback = playback,
                            displayedPosMs = displayedPosMs,
                            effectiveSpeed = effectiveSpeed,
                            effectiveLoop = effectiveLoop,
                            selectedSleepMinutes = selectedSleepMinutes,
                            onTogglePlayPause = { viewModel.togglePlayPause() },
                            onStop = {
                                selectedSleepMinutes = 0
                                viewModel.stop()
                            },
                            onSeekTo = { viewModel.seekTo(it) },
                            onSkipBack = {
                                val target = (displayedPosMs - SKIP_STEP_MS).coerceAtLeast(0L)
                                viewModel.seekTo(target.toInt())
                            },
                            onSkipForward = {
                                val maxDur = playback.durationMs.coerceAtLeast(0L)
                                val target = if (maxDur > 0L) {
                                    (displayedPosMs + SKIP_STEP_MS).coerceAtMost(maxDur)
                                } else {
                                    displayedPosMs + SKIP_STEP_MS
                                }
                                viewModel.seekTo(target.toInt())
                            },
                            onSelectSpeed = { viewModel.setSpeed(it) },
                            onToggleLoop = { viewModel.setLoopEnabled(!effectiveLoop) },
                            onSelectSleepMinutes = { mins ->
                                selectedSleepMinutes = mins
                                viewModel.setSleepTimerMinutes(mins)
                            }
                        )
                    } else {
                        PackDownloadCard(
                            packId = PackIds.RUQYAH_MAHER,
                            packState = ruqyahPackState,
                            packMeta = viewModel.ruqyahPackMeta,
                            titleOverride = stringResource(R.string.pack_ruqyah_missing_title),
                            bodyOverride = stringResource(R.string.pack_ruqyah_missing_body),
                            onDownload = { viewModel.downloadRuqyahAudio() },
                            onCancel = { viewModel.cancelRuqyahDownload() },
                            onRetry = { viewModel.retryRuqyahDownload() }
                        )
                    }
                }

                item {
                    Text(
                        text = stringResource(R.string.ruqyah_sections_title, sections.size),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = gold,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                    )
                }

                items(
                    items = sections,
                    key = { it.id }
                ) { section ->
                    SakinahCard(
                        showPattern = false,
                        accentBorderColor = gold.copy(alpha = 0.32f),
                        modifier = Modifier.testTag("ruqyah_section_${section.id}")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = if (isArabic) section.titleAr else section.titleEn,
                                fontFamily = if (isArabic) CairoFamily else MaterialTheme.typography.titleMedium.fontFamily,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = gold
                            )
                            Text(
                                text = if (isArabic) section.referenceAr else section.referenceEn,
                                style = MaterialTheme.typography.labelMedium,
                                color = tokens.textSecondary
                            )
                            if (section.bodyAr.isNotBlank()) {
                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                    Text(
                                        text = section.bodyAr,
                                        fontFamily = QuranFontFamily,
                                        fontSize = 20.sp,
                                        lineHeight = 36.sp,
                                        color = tokens.textPrimary,
                                        textAlign = TextAlign.Justify,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                            if (!isArabic && !section.bodyEn.isNullOrBlank()) {
                                Text(
                                    text = section.bodyEn,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = tokens.textSecondary
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RuqyahHeroPlayerCard(
    playback: RuqyahPlaybackState,
    displayedPosMs: Long,
    effectiveSpeed: Float,
    effectiveLoop: Boolean,
    selectedSleepMinutes: Int,
    onTogglePlayPause: () -> Unit,
    onStop: () -> Unit,
    onSeekTo: (Int) -> Unit,
    onSkipBack: () -> Unit,
    onSkipForward: () -> Unit,
    onSelectSpeed: (Float) -> Unit,
    onToggleLoop: () -> Unit,
    onSelectSleepMinutes: (Int) -> Unit
) {
    val cardShape = RoundedCornerShape(24.dp)
    val cardGradient = Brush.linearGradient(
        colors = listOf(
            CyberNavy,
            CreativeViolet.copy(alpha = 0.24f),
            LogicBlack
        )
    )
    val borderBrush = Brush.linearGradient(
        colors = listOf(
            ArtMagenta.copy(alpha = 0.55f),
            CreativeViolet.copy(alpha = 0.5f),
            SakinahGold.copy(alpha = 0.35f)
        )
    )

    val infiniteTransition = rememberInfiniteTransition(label = "ruqyah_ornaments")
    val breathProgress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "ruqyah_breath"
    )
    val starPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 6000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ruqyah_stars"
    )
    val wavePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ruqyah_wave"
    )

    val badgeScale = if (playback.isPlaying) 0.96f + 0.08f * breathProgress else 1f
    val ringScale = if (playback.isPlaying) 0.92f + 0.16f * breathProgress else 0.96f
    val ringAlpha = if (playback.isPlaying) 0.55f - 0.30f * breathProgress else 0.14f

    val safeDuration = playback.durationMs.coerceAtLeast(1L)
    val clampedPos = displayedPosMs.coerceIn(0L, safeDuration)
    val progressFraction = (clampedPos.toFloat() / safeDuration.toFloat()).coerceIn(0f, 1f)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(cardShape)
            .background(cardGradient)
            .border(BorderStroke(1.dp, borderBrush), cardShape)
            .testTag("ruqyah_player_card")
    ) {
        // Subtle animated arabesque geometric star pattern (4–6% opacity)
        Canvas(modifier = Modifier.matchParentSize()) {
            val w = size.width
            val h = size.height
            val starCoords = listOf(
                Triple(w * 0.12f, h * 0.16f, 0.0f),
                Triple(w * 0.88f, h * 0.14f, 1.3f),
                Triple(w * 0.92f, h * 0.44f, 2.4f),
                Triple(w * 0.07f, h * 0.54f, 3.8f),
                Triple(w * 0.80f, h * 0.82f, 5.1f),
                Triple(w * 0.22f, h * 0.88f, 0.9f)
            )
            starCoords.forEachIndexed { idx, (cx, cy, offset) ->
                val twinkle = if (playback.isPlaying) {
                    0.04f + 0.03f * ((sin(starPhase + offset) + 1f) / 2f)
                } else {
                    0.04f
                }
                val r = if (idx % 2 == 0) 9.dp.toPx() else 6.dp.toPx()
                val tint = if (idx % 2 == 0) SakinahGold else ArtMagenta
                drawArabesqueDiamond(
                    center = Offset(cx, cy),
                    radius = r,
                    color = tint.copy(alpha = twinkle)
                )
            }
            // Faint concentric glow behind header badge
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        CreativeViolet.copy(alpha = if (playback.isPlaying) 0.16f else 0.08f),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.5f, h * 0.42f),
                    radius = w * 0.48f
                ),
                radius = w * 0.48f,
                center = Offset(w * 0.5f, h * 0.42f)
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // ── Header Row ──
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(50.dp)
                        .graphicsLayer {
                            scaleX = badgeScale
                            scaleY = badgeScale
                        }
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                colors = listOf(
                                    ArtMagenta.copy(alpha = 0.25f),
                                    CreativeViolet.copy(alpha = 0.35f)
                                )
                            )
                        )
                        .border(1.dp, ArtMagenta.copy(alpha = 0.55f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    if (playback.isPlaying) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(2.5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            listOf(0f, 1.1f, 2.2f, 3.3f).forEach { phase ->
                                val barFrac = 0.35f + 0.65f * ((sin(wavePhase + phase) + 1f) / 2f)
                                Box(
                                    modifier = Modifier
                                        .width(3.dp)
                                        .height((18f * barFrac).dp)
                                        .clip(RoundedCornerShape(99.dp))
                                        .background(SakinahGold)
                                )
                            }
                        }
                    } else {
                        Icon(
                            imageVector = Icons.Outlined.GraphicEq,
                            contentDescription = null,
                            tint = SakinahGold,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.ruqyah_reciter_name),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = PureWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = stringResource(R.string.ruqyah_audio_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MutedGray,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (playback.isPlaying) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .graphicsLayer {
                                alpha = 0.45f + 0.55f * breathProgress
                            }
                            .clip(CircleShape)
                            .background(SakinahGold)
                    )
                }
            }

            if (!playback.assetAvailable) {
                Text(
                    text = stringResource(R.string.ruqyah_audio_missing),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.testTag("ruqyah_missing_asset_text")
                )
            }

            // ── Sleek Thin Gradient Progress Track + Interactive Slider ──
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp)
                            .height(4.dp)
                            .clip(RoundedCornerShape(99.dp))
                            .background(PureWhite.copy(alpha = 0.14f))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(progressFraction)
                                .height(4.dp)
                                .clip(RoundedCornerShape(99.dp))
                                .background(
                                    Brush.horizontalGradient(
                                        colors = listOf(ArtMagenta, SakinahGold)
                                    )
                                )
                        )
                    }
                    Slider(
                        value = clampedPos.toFloat(),
                        onValueChange = { onSeekTo(it.toInt()) },
                        valueRange = 0f..safeDuration.toFloat(),
                        enabled = playback.durationMs > 0L,
                        colors = SliderDefaults.colors(
                            thumbColor = SakinahGold,
                            activeTrackColor = Color.Transparent,
                            inactiveTrackColor = Color.Transparent,
                            disabledThumbColor = MutedGray.copy(alpha = 0.4f),
                            disabledActiveTrackColor = Color.Transparent,
                            disabledInactiveTrackColor = Color.Transparent
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("ruqyah_seek_slider")
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = formatRuqyahMs(clampedPos),
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = FontFamily.Monospace,
                        color = PureWhite.copy(alpha = 0.85f)
                    )
                    Text(
                        text = formatRuqyahMs(playback.durationMs),
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = FontFamily.Monospace,
                        color = MutedGray
                    )
                }
            }

            // ── Main Transport Controls Row ──
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onStop,
                    enabled = playback.isPlaying || playback.isPaused,
                    modifier = Modifier.testTag("ruqyah_stop_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Stop,
                        contentDescription = stringResource(R.string.ruqyah_stop),
                        tint = if (playback.isPlaying || playback.isPaused) {
                            PureWhite.copy(alpha = 0.85f)
                        } else {
                            MutedGray.copy(alpha = 0.35f)
                        },
                        modifier = Modifier.size(22.dp)
                    )
                }

                Spacer(modifier = Modifier.width(6.dp))

                IconButton(
                    onClick = onSkipBack,
                    enabled = playback.durationMs > 0L,
                    modifier = Modifier.testTag("ruqyah_skip_back_15")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.FastRewind,
                        contentDescription = stringResource(R.string.ruqyah_seek_back_15),
                        tint = if (playback.durationMs > 0L) PureWhite else MutedGray.copy(alpha = 0.35f),
                        modifier = Modifier.size(24.dp)
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                // Central breathing halo + gradient Play/Pause button
                Box(
                    modifier = Modifier.size(76.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .graphicsLayer {
                                scaleX = ringScale
                                scaleY = ringScale
                                alpha = ringAlpha
                            }
                            .clip(CircleShape)
                            .border(
                                width = 1.5.dp,
                                brush = Brush.linearGradient(listOf(ArtMagenta, SakinahGold)),
                                shape = CircleShape
                            )
                    )
                    Box(
                        modifier = Modifier
                            .size(60.dp)
                            .clip(CircleShape)
                            .background(
                                if (playback.assetAvailable) {
                                    Brush.linearGradient(listOf(ArtMagenta, CreativeViolet))
                                } else {
                                    Brush.linearGradient(
                                        listOf(MutedGray.copy(alpha = 0.35f), MutedGray.copy(alpha = 0.25f))
                                    )
                                }
                            )
                            .clickable(
                                enabled = playback.assetAvailable,
                                onClick = onTogglePlayPause
                            )
                            .testTag("ruqyah_play_pause_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (playback.isPlaying) {
                                Icons.Outlined.Pause
                            } else {
                                Icons.Outlined.PlayArrow
                            },
                            contentDescription = stringResource(
                                if (playback.isPlaying) R.string.ruqyah_pause else R.string.ruqyah_play
                            ),
                            tint = PureWhite,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                IconButton(
                    onClick = onSkipForward,
                    enabled = playback.durationMs > 0L,
                    modifier = Modifier.testTag("ruqyah_skip_forward_15")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.FastForward,
                        contentDescription = stringResource(R.string.ruqyah_seek_forward_15),
                        tint = if (playback.durationMs > 0L) PureWhite else MutedGray.copy(alpha = 0.35f),
                        modifier = Modifier.size(24.dp)
                    )
                }

                Spacer(modifier = Modifier.width(6.dp))

                // Quick Loop icon toggle to balance the row symmetrically
                IconButton(
                    onClick = onToggleLoop,
                    modifier = Modifier.testTag("ruqyah_loop_chip")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Repeat,
                        contentDescription = stringResource(R.string.ruqyah_loop_label),
                        tint = if (effectiveLoop) SakinahGold else MutedGray.copy(alpha = 0.65f),
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            HorizontalDivider(color = PureWhite.copy(alpha = 0.10f))

            // ── Compact Speed Pills ──
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Speed,
                    contentDescription = stringResource(R.string.ruqyah_speed_label),
                    tint = MutedGray,
                    modifier = Modifier.size(16.dp)
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    SettingsRepository.RUQYAH_SPEED_OPTIONS.forEach { spd ->
                        val isSelected = abs(effectiveSpeed - spd) < 0.05f
                        RuqyahPillChip(
                            label = "${spd}x",
                            selected = isSelected,
                            selectedColor = ArtMagenta,
                            testTag = "ruqyah_speed_$spd",
                            onClick = { onSelectSpeed(spd) }
                        )
                    }
                }
            }

            // ── Compact Sleep Timer Pills ──
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Timer,
                            contentDescription = null,
                            tint = SakinahGold,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = stringResource(R.string.ruqyah_timer_label),
                            style = MaterialTheme.typography.labelMedium,
                            color = PureWhite.copy(alpha = 0.85f)
                        )
                    }
                    if (playback.sleepTimerRemainingSec > 0) {
                        Text(
                            text = stringResource(
                                R.string.ruqyah_sleep_remaining,
                                formatRuqyahMs(playback.sleepTimerRemainingSec * 1000L)
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = FontFamily.Monospace,
                            color = SakinahGold
                        )
                    }
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    RuqyahPillChip(
                        label = stringResource(R.string.ruqyah_sleep_timer_off),
                        selected = playback.sleepTimerRemainingSec == 0,
                        selectedColor = SakinahGold,
                        testTag = "ruqyah_sleep_off",
                        onClick = { onSelectSleepMinutes(0) }
                    )
                    SettingsRepository.RUQYAH_SLEEP_TIMER_OPTIONS.forEach { mins ->
                        val isActive = playback.sleepTimerRemainingSec > 0 && selectedSleepMinutes == mins
                        RuqyahPillChip(
                            label = stringResource(R.string.settings_pre_adhan_minutes_value, mins),
                            selected = isActive,
                            selectedColor = SakinahGold,
                            testTag = "ruqyah_sleep_$mins",
                            onClick = { onSelectSleepMinutes(mins) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RuqyahPillChip(
    label: String,
    selected: Boolean,
    selectedColor: Color,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = if (selected) selectedColor.copy(alpha = 0.22f) else PureWhite.copy(alpha = 0.06f),
        border = if (selected) BorderStroke(1.dp, selectedColor.copy(alpha = 0.65f)) else null,
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .heightIn(min = 34.dp)
            .clip(RoundedCornerShape(999.dp))
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) PureWhite else MutedGray,
                maxLines = 1
            )
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawArabesqueDiamond(
    center: Offset,
    radius: Float,
    color: Color
) {
    val path = Path().apply {
        val points = 8
        for (i in 0 until points) {
            val angle = (i * 2.0 * PI / points) - (PI / 2.0)
            val r = if (i % 2 == 0) radius else radius * 0.42f
            val x = center.x + (r * cos(angle)).toFloat()
            val y = center.y + (r * sin(angle)).toFloat()
            if (i == 0) moveTo(x, y) else lineTo(x, y)
        }
        close()
    }
    drawPath(path = path, color = color)
}

private fun formatRuqyahMs(ms: Long): String {
    val totalSec = (ms.coerceAtLeast(0L) / 1000L).toInt()
    val min = totalSec / 60
    val sec = totalSec % 60
    return String.format(Locale.US, "%02d:%02d", min, sec)
}
