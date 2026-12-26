package com.logicart.sakinah.feature.ruqyah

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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Repeat
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import com.logicart.sakinah.core.data.prefs.SettingsRepository
import com.logicart.sakinah.core.design.CairoFamily
import com.logicart.sakinah.core.design.LogicBlack
import com.logicart.sakinah.core.design.QuranFontFamily
import com.logicart.sakinah.core.design.SakinahThemeExt
import com.logicart.sakinah.core.ui.SakinahCard
import com.logicart.sakinah.core.ui.SakinahIconBadge
import com.logicart.sakinah.core.ui.isArabicLocale
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun RuqyahPlayerScreen(
    onBack: () -> Unit,
    viewModel: RuqyahViewModel = hiltViewModel()
) {
    val playback by viewModel.playbackState.collectAsStateWithLifecycle()
    val settings by viewModel.ruqyahSettings.collectAsStateWithLifecycle()
    val sections by viewModel.sections.collectAsStateWithLifecycle()

    val tokens = SakinahThemeExt.tokens
    val accent = tokens.accentViolet
    val gold = tokens.accentGold
    val isArabic = isArabicLocale()

    val effectiveLoop = if (playback.isPlaying || playback.isPaused) playback.loopEnabled else settings.loopEnabled
    val effectiveSpeed = if (playback.isPlaying || playback.isPaused) playback.speed else settings.playbackSpeed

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
                    SakinahCard(
                        showPattern = true,
                        patternColor = accent,
                        accentBorderColor = accent.copy(alpha = 0.55f),
                        modifier = Modifier.testTag("ruqyah_player_card")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                SakinahIconBadge(
                                    icon = Icons.Outlined.GraphicEq,
                                    tint = accent,
                                    size = 46.dp,
                                    iconSize = 24.dp
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stringResource(R.string.ruqyah_reciter_name),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = tokens.textPrimary
                                    )
                                    Text(
                                        text = stringResource(R.string.ruqyah_audio_subtitle),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = tokens.textSecondary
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

                            val durationFloat = playback.durationMs.coerceAtLeast(1L).toFloat()
                            val displayedPosMs = if (playback.isPlaying || playback.isPaused) {
                                playback.positionMs
                            } else {
                                settings.lastPositionMs
                            }
                            Slider(
                                value = displayedPosMs.coerceIn(0L, playback.durationMs.coerceAtLeast(1L)).toFloat(),
                                onValueChange = { viewModel.seekTo(it.toInt()) },
                                valueRange = 0f..durationFloat,
                                enabled = playback.durationMs > 0L,
                                colors = SliderDefaults.colors(
                                    thumbColor = accent,
                                    activeTrackColor = accent
                                ),
                                modifier = Modifier.testTag("ruqyah_seek_slider")
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = formatRuqyahMs(displayedPosMs),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = FontFamily.Monospace,
                                    color = tokens.textSecondary
                                )
                                Text(
                                    text = formatRuqyahMs(playback.durationMs),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = FontFamily.Monospace,
                                    color = tokens.textSecondary
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                FilledIconButton(
                                    onClick = { viewModel.togglePlayPause() },
                                    enabled = playback.assetAvailable,
                                    colors = IconButtonDefaults.filledIconButtonColors(
                                        containerColor = accent,
                                        contentColor = LogicBlack
                                    ),
                                    modifier = Modifier
                                        .size(56.dp)
                                        .testTag("ruqyah_play_pause_button")
                                ) {
                                    Icon(
                                        imageVector = if (playback.isPlaying) {
                                            Icons.Outlined.Pause
                                        } else {
                                            Icons.Outlined.PlayArrow
                                        },
                                        contentDescription = stringResource(
                                            if (playback.isPlaying) R.string.radio_pause else R.string.radio_play
                                        ),
                                        modifier = Modifier.size(28.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(16.dp))
                                IconButton(
                                    onClick = { viewModel.stop() },
                                    enabled = playback.isPlaying || playback.isPaused,
                                    modifier = Modifier.testTag("ruqyah_stop_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Stop,
                                        contentDescription = stringResource(R.string.radio_stop),
                                        tint = if (playback.isPlaying || playback.isPaused) {
                                            MaterialTheme.colorScheme.error
                                        } else {
                                            tokens.textSecondary
                                        },
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = stringResource(R.string.ruqyah_speed_label),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = tokens.textPrimary
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    SettingsRepository.RUQYAH_SPEED_OPTIONS.forEach { spd ->
                                        val isSelected = kotlin.math.abs(effectiveSpeed - spd) < 0.05f
                                        FilterChip(
                                            selected = isSelected,
                                            onClick = { viewModel.setSpeed(spd) },
                                            label = { Text("${spd}x") },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = accent.copy(alpha = 0.2f),
                                                selectedLabelColor = accent
                                            ),
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .testTag("ruqyah_speed_$spd")
                                        )
                                    }
                                    FilterChip(
                                        selected = effectiveLoop,
                                        onClick = { viewModel.setLoopEnabled(!effectiveLoop) },
                                        label = { Text(stringResource(R.string.ruqyah_loop_label)) },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.Outlined.Repeat,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = gold.copy(alpha = 0.2f),
                                            selectedLabelColor = gold
                                        ),
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("ruqyah_loop_chip")
                                    )
                                }
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Outlined.Timer,
                                            contentDescription = null,
                                            tint = gold,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = stringResource(R.string.ruqyah_timer_label),
                                            style = MaterialTheme.typography.labelLarge,
                                            color = tokens.textPrimary
                                        )
                                    }
                                    if (playback.sleepTimerRemainingSec > 0) {
                                        Text(
                                            text = stringResource(
                                                R.string.radio_sleep_remaining,
                                                formatRuqyahMs(playback.sleepTimerRemainingSec * 1000L)
                                            ),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = gold
                                        )
                                    }
                                }
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    FilterChip(
                                        selected = playback.sleepTimerRemainingSec == 0,
                                        onClick = { viewModel.setSleepTimerMinutes(0) },
                                        label = { Text(stringResource(R.string.radio_sleep_timer_off)) },
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("ruqyah_sleep_off")
                                    )
                                    SettingsRepository.RUQYAH_SLEEP_TIMER_OPTIONS.forEach { mins ->
                                        FilterChip(
                                            selected = false,
                                            onClick = { viewModel.setSleepTimerMinutes(mins) },
                                            label = {
                                                Text(stringResource(R.string.settings_pre_adhan_minutes_value, mins))
                                            },
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .testTag("ruqyah_sleep_$mins")
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                item {
                    Text(
                        text = stringResource(R.string.ruqyah_sections_title, sections.size),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = gold,
                        modifier = Modifier.padding(horizontal = 4.dp)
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

private fun formatRuqyahMs(ms: Long): String {
    val totalSec = (ms.coerceAtLeast(0L) / 1000L).toInt()
    val min = totalSec / 60
    val sec = totalSec % 60
    return String.format(Locale.US, "%02d:%02d", min, sec)
}
