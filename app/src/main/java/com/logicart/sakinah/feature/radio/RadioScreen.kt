package com.logicart.sakinah.feature.radio

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Radio
import androidx.compose.material.icons.outlined.Repeat
import androidx.compose.material.icons.outlined.Shuffle
import androidx.compose.material.icons.outlined.SkipNext
import androidx.compose.material.icons.outlined.SkipPrevious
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.logicart.sakinah.R
import com.logicart.sakinah.core.data.prefs.SettingsRepository
import com.logicart.sakinah.core.design.LogicBlack
import com.logicart.sakinah.core.design.SakinahThemeExt
import com.logicart.sakinah.core.ui.SakinahCard
import com.logicart.sakinah.core.ui.SakinahIconBadge
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun RadioScreen(
    onBack: () -> Unit,
    viewModel: RadioViewModel = hiltViewModel()
) {
    val state by viewModel.playbackState.collectAsStateWithLifecycle()
    val settings by viewModel.radioSettings.collectAsStateWithLifecycle()
    val tokens = SakinahThemeExt.tokens
    val accent = tokens.accentCyan
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshTracks()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val effectiveLoop = if (state.isPlaying || state.isPaused) state.loopEnabled else settings.loopEnabled
    val effectiveShuffle = if (state.isPlaying || state.isPaused) state.shuffleEnabled else settings.shuffleEnabled
    val effectiveVolume = if (state.isPlaying || state.isPaused) state.volume else settings.volume

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = tokens.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.radio_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = tokens.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("radio_back_button")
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
                if (state.tracks.isEmpty()) {
                    item {
                        SakinahCard(
                            showPattern = true,
                            patternColor = accent,
                            accentBorderColor = accent.copy(alpha = 0.45f),
                            modifier = Modifier.testTag("radio_empty_state")
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                SakinahIconBadge(
                                    icon = Icons.Outlined.Radio,
                                    tint = accent,
                                    size = 56.dp,
                                    iconSize = 28.dp
                                )
                                Text(
                                    text = stringResource(R.string.radio_title),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = tokens.textPrimary
                                )
                                Text(
                                    text = stringResource(R.string.radio_empty_state),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = tokens.textSecondary
                                )
                            }
                        }
                    }
                } else {
                    val currentTrack = state.tracks.getOrNull(state.currentIndex)
                    item {
                        SakinahCard(
                            showPattern = true,
                            patternColor = accent,
                            accentBorderColor = accent.copy(alpha = 0.55f),
                            modifier = Modifier.testTag("radio_player_card")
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
                                        icon = Icons.Outlined.Radio,
                                        tint = accent,
                                        size = 46.dp,
                                        iconSize = 24.dp
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = stringResource(R.string.radio_now_playing),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = accent
                                        )
                                        Text(
                                            text = currentTrack?.displayTitle ?: stringResource(R.string.radio_title),
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = tokens.textPrimary,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }

                                val durationFloat = state.durationMs.coerceAtLeast(1L).toFloat()
                                val progressFloat = state.positionMs.coerceIn(0L, state.durationMs.coerceAtLeast(1L)).toFloat()
                                Slider(
                                    value = progressFloat,
                                    onValueChange = { viewModel.seekTo(it.toInt()) },
                                    valueRange = 0f..durationFloat,
                                    enabled = state.durationMs > 0L,
                                    colors = SliderDefaults.colors(
                                        thumbColor = accent,
                                        activeTrackColor = accent
                                    ),
                                    modifier = Modifier.testTag("radio_seek_slider")
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = formatDurationMs(state.positionMs),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontFamily = FontFamily.Monospace,
                                        color = tokens.textSecondary
                                    )
                                    Text(
                                        text = formatDurationMs(state.durationMs),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontFamily = FontFamily.Monospace,
                                        color = tokens.textSecondary
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceEvenly,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    IconButton(
                                        onClick = { viewModel.previous() },
                                        modifier = Modifier.testTag("radio_prev_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.SkipPrevious,
                                            contentDescription = stringResource(R.string.radio_prev),
                                            tint = tokens.textPrimary,
                                            modifier = Modifier.size(26.dp)
                                        )
                                    }
                                    FilledIconButton(
                                        onClick = { viewModel.togglePlayPause() },
                                        colors = IconButtonDefaults.filledIconButtonColors(
                                            containerColor = accent,
                                            contentColor = LogicBlack
                                        ),
                                        modifier = Modifier
                                            .size(56.dp)
                                            .testTag("radio_play_pause_button")
                                    ) {
                                        Icon(
                                            imageVector = if (state.isPlaying) Icons.Outlined.Pause else Icons.Outlined.PlayArrow,
                                            contentDescription = stringResource(
                                                if (state.isPlaying) R.string.radio_pause else R.string.radio_play
                                            ),
                                            modifier = Modifier.size(28.dp)
                                        )
                                    }
                                    IconButton(
                                        onClick = { viewModel.next() },
                                        modifier = Modifier.testTag("radio_next_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.SkipNext,
                                            contentDescription = stringResource(R.string.radio_next),
                                            tint = tokens.textPrimary,
                                            modifier = Modifier.size(26.dp)
                                        )
                                    }
                                    IconButton(
                                        onClick = { viewModel.stop() },
                                        enabled = state.isPlaying || state.isPaused,
                                        modifier = Modifier.testTag("radio_stop_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Stop,
                                            contentDescription = stringResource(R.string.radio_stop),
                                            tint = if (state.isPlaying || state.isPaused) {
                                                MaterialTheme.colorScheme.error
                                            } else {
                                                tokens.textSecondary
                                            },
                                            modifier = Modifier.size(24.dp)
                                        )
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    FilterChip(
                                        selected = effectiveLoop,
                                        onClick = { viewModel.setLoopEnabled(!effectiveLoop) },
                                        label = { Text(stringResource(R.string.radio_loop)) },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.Outlined.Repeat,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = accent.copy(alpha = 0.2f),
                                            selectedLabelColor = accent
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .testTag("radio_loop_chip")
                                    )
                                    FilterChip(
                                        selected = effectiveShuffle,
                                        onClick = { viewModel.setShuffleEnabled(!effectiveShuffle) },
                                        label = { Text(stringResource(R.string.radio_shuffle)) },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.Outlined.Shuffle,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = accent.copy(alpha = 0.2f),
                                            selectedLabelColor = accent
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .testTag("radio_shuffle_chip")
                                    )
                                }

                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Outlined.VolumeUp,
                                            contentDescription = null,
                                            tint = accent,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = stringResource(R.string.radio_volume_label),
                                            style = MaterialTheme.typography.labelLarge,
                                            color = tokens.textPrimary
                                        )
                                    }
                                    Slider(
                                        value = effectiveVolume,
                                        onValueChange = { viewModel.setVolume(it) },
                                        valueRange = 0f..1f,
                                        colors = SliderDefaults.colors(
                                            thumbColor = accent,
                                            activeTrackColor = accent
                                        ),
                                        modifier = Modifier.testTag("radio_volume_slider")
                                    )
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
                                                tint = accent,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = stringResource(R.string.radio_sleep_timer_label),
                                                style = MaterialTheme.typography.labelLarge,
                                                color = tokens.textPrimary
                                            )
                                        }
                                        if (state.sleepTimerRemainingSec > 0) {
                                            Text(
                                                text = stringResource(
                                                    R.string.radio_sleep_remaining,
                                                    formatDurationMs(state.sleepTimerRemainingSec * 1000L)
                                                ),
                                                style = MaterialTheme.typography.labelMedium,
                                                color = accent
                                            )
                                        }
                                    }
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        FilterChip(
                                            selected = state.sleepTimerRemainingSec == 0,
                                            onClick = { viewModel.setSleepTimerMinutes(0) },
                                            label = { Text(stringResource(R.string.radio_sleep_timer_off)) },
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .testTag("radio_sleep_off")
                                        )
                                        SettingsRepository.RADIO_SLEEP_TIMER_OPTIONS.forEach { mins ->
                                            FilterChip(
                                                selected = false,
                                                onClick = { viewModel.setSleepTimerMinutes(mins) },
                                                label = {
                                                    Text(stringResource(R.string.settings_pre_adhan_minutes_value, mins))
                                                },
                                                modifier = Modifier
                                                    .heightIn(min = 48.dp)
                                                    .testTag("radio_sleep_$mins")
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    item {
                        Text(
                            text = stringResource(R.string.radio_playlist_title, state.tracks.size),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = tokens.accentGold,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        )
                    }

                    itemsIndexed(
                        items = state.tracks,
                        key = { _, track -> track.assetPath }
                    ) { index, track ->
                        val isCurrent = index == state.currentIndex
                        SakinahCard(
                            showPattern = false,
                            accentBorderColor = if (isCurrent) accent.copy(alpha = 0.65f) else tokens.cardBorder,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("radio_track_$index")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 56.dp)
                                    .clickable { viewModel.playTrack(index) }
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                SakinahIconBadge(
                                    icon = Icons.Outlined.MusicNote,
                                    tint = if (isCurrent) accent else tokens.accentGold,
                                    size = 36.dp,
                                    iconSize = 18.dp
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = track.displayTitle,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isCurrent) accent else tokens.textPrimary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Icon(
                                    imageVector = if (isCurrent && state.isPlaying) {
                                        Icons.Outlined.Pause
                                    } else {
                                        Icons.Outlined.PlayArrow
                                    },
                                    contentDescription = stringResource(R.string.radio_play),
                                    tint = accent,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun formatDurationMs(ms: Long): String {
    val totalSec = (ms.coerceAtLeast(0L) / 1000L).toInt()
    val min = totalSec / 60
    val sec = totalSec % 60
    return String.format(Locale.US, "%02d:%02d", min, sec)
}
