package com.logicart.sakinah.feature.quran

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import android.view.WindowManager
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.automirrored.outlined.NavigateBefore
import androidx.compose.material.icons.automirrored.outlined.NavigateNext
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.Bookmark
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.NightsStay
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Repeat
import androidx.compose.material.icons.outlined.Replay
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.logicart.sakinah.R
import com.logicart.sakinah.core.design.MushafNightAmberTint
import com.logicart.sakinah.core.design.MushafNightSurface
import com.logicart.sakinah.core.design.SakinahThemeExt
import com.logicart.sakinah.core.quran.AutoPageTurnLogic
import com.logicart.sakinah.core.quran.DailyWirdLogic
import com.logicart.sakinah.core.quran.DailyWirdUnit
import com.logicart.sakinah.core.quran.PageTurnDirection
import com.logicart.sakinah.core.quran.QuranReadingMode
import com.logicart.sakinah.core.quran.QuranReadingPreferences

tailrec fun Context.findActivityOrNull(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivityOrNull()
    else -> null
}

@Composable
fun KeepScreenOnEffect(enabled: Boolean) {
    val context = LocalContext.current
    DisposableEffect(context, enabled) {
        val window = context.findActivityOrNull()?.window
        if (enabled) {
            window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }
}

@Composable
fun MushafOrientationEffect(allowRotation: Boolean) {
    val context = LocalContext.current
    DisposableEffect(context, allowRotation) {
        val activity = context.findActivityOrNull()
        activity?.requestedOrientation = if (allowRotation) {
            ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        } else {
            ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        }
        onDispose {
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        }
    }
}

@Composable
fun NightReadingOverlay(
    visible: Boolean,
    modifier: Modifier = Modifier
) {
    if (!visible) return
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MushafNightSurface.copy(alpha = 0.28f))
            .background(MushafNightAmberTint.copy(alpha = 0.11f))
            .testTag("quran_night_overlay")
    )
}

fun readingModeLabelRes(mode: QuranReadingMode): Int = when (mode) {
    QuranReadingMode.NORMAL -> R.string.quran_mode_normal
    QuranReadingMode.MEMORIZATION -> R.string.quran_mode_memorization
    QuranReadingMode.REVIEW -> R.string.quran_mode_review
    QuranReadingMode.NIGHT -> R.string.quran_mode_night
    QuranReadingMode.ROAD -> R.string.quran_mode_road
    QuranReadingMode.DAILY_WIRD -> R.string.quran_mode_daily_wird
}

fun readingModeDescRes(mode: QuranReadingMode): Int = when (mode) {
    QuranReadingMode.NORMAL -> R.string.quran_mode_normal_desc
    QuranReadingMode.MEMORIZATION -> R.string.quran_mode_memorization_desc
    QuranReadingMode.REVIEW -> R.string.quran_mode_review_desc
    QuranReadingMode.NIGHT -> R.string.quran_mode_night_desc
    QuranReadingMode.ROAD -> R.string.quran_mode_road_desc
    QuranReadingMode.DAILY_WIRD -> R.string.quran_mode_daily_wird_desc
}

fun readingModeIcon(mode: QuranReadingMode): ImageVector = when (mode) {
    QuranReadingMode.NORMAL -> Icons.AutoMirrored.Outlined.MenuBook
    QuranReadingMode.MEMORIZATION -> Icons.Outlined.School
    QuranReadingMode.REVIEW -> Icons.Outlined.Bookmark
    QuranReadingMode.NIGHT -> Icons.Outlined.NightsStay
    QuranReadingMode.ROAD -> Icons.Outlined.DirectionsCar
    QuranReadingMode.DAILY_WIRD -> Icons.Outlined.AutoStories
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ReadingModeBottomSheet(
    prefs: QuranReadingPreferences,
    showPageReaderControls: Boolean,
    onSelectMode: (QuranReadingMode) -> Unit,
    onSelectDirection: (PageTurnDirection) -> Unit,
    onToggleAllowRotation: (Boolean) -> Unit,
    onToggleAutoTurn: (Boolean) -> Unit,
    onSelectAutoTurnSpeed: (Int) -> Unit,
    onToggleKeepScreenOn: (Boolean) -> Unit,
    onToggleNightAuto: (Boolean) -> Unit,
    onOpenWirdTargetDialog: () -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = SakinahThemeExt.tokens
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = tokens.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
                .testTag("quran_reading_mode_sheet"),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = stringResource(R.string.quran_reading_mode_title),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = tokens.accentCyan
            )

            QuranReadingMode.entries.forEach { mode ->
                val selected = prefs.readingMode == mode
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (selected) tokens.accentCyan.copy(alpha = 0.14f) else tokens.surfaceVariant,
                    border = BorderStroke(
                        1.dp,
                        if (selected) tokens.accentCyan else tokens.cardBorder
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .clickable {
                            onSelectMode(mode)
                            onDismiss()
                        }
                        .testTag("reading_mode_option_${mode.name.lowercase()}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = readingModeIcon(mode),
                            contentDescription = null,
                            tint = if (selected) tokens.accentCyan else tokens.textSecondary,
                            modifier = Modifier.size(22.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(readingModeLabelRes(mode)),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = tokens.textPrimary
                            )
                            Text(
                                text = stringResource(readingModeDescRes(mode)),
                                style = MaterialTheme.typography.bodySmall,
                                color = tokens.textSecondary
                            )
                        }
                        if (selected) {
                            Icon(
                                imageVector = Icons.Outlined.Check,
                                contentDescription = null,
                                tint = tokens.accentCyan
                            )
                        }
                    }
                }
            }

            if (prefs.readingMode == QuranReadingMode.DAILY_WIRD) {
                TextButton(
                    onClick = {
                        onDismiss()
                        onOpenWirdTargetDialog()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("reading_mode_wird_target_button")
                ) {
                    Text(text = stringResource(R.string.quran_wird_target_label))
                }
            }

            HorizontalDivider(color = tokens.cardBorder)

            if (showPageReaderControls) {
                Text(
                    text = stringResource(R.string.quran_page_turn_direction_title),
                    style = MaterialTheme.typography.labelLarge,
                    color = tokens.textPrimary
                )
                SingleChoiceSegmentedButtonRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                ) {
                    val directions = listOf(
                        PageTurnDirection.HORIZONTAL to stringResource(R.string.quran_direction_horizontal),
                        PageTurnDirection.VERTICAL to stringResource(R.string.quran_direction_vertical)
                    )
                    directions.forEachIndexed { idx, (dir, label) ->
                        SegmentedButton(
                            selected = prefs.pageTurnDirection == dir,
                            onClick = { onSelectDirection(dir) },
                            shape = SegmentedButtonDefaults.itemShape(idx, directions.size),
                            modifier = Modifier.testTag("page_turn_dir_${dir.name.lowercase()}")
                        ) {
                            Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }

                SheetSwitchRow(
                    title = stringResource(R.string.quran_allow_rotation_title),
                    checked = prefs.allowRotation,
                    testTag = "mushaf_allow_rotation_switch",
                    onCheckedChange = onToggleAllowRotation
                )

                SheetSwitchRow(
                    title = stringResource(R.string.quran_auto_turn_title),
                    checked = prefs.autoPageTurnEnabled,
                    testTag = "mushaf_auto_turn_switch",
                    onCheckedChange = onToggleAutoTurn
                )
                if (prefs.autoPageTurnEnabled || prefs.readingMode == QuranReadingMode.ROAD) {
                    Text(
                        text = stringResource(R.string.quran_auto_turn_speed_title),
                        style = MaterialTheme.typography.labelMedium,
                        color = tokens.textSecondary
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        AutoPageTurnLogic.SPEED_OPTIONS.forEach { sec ->
                            val selected = prefs.autoPageTurnSeconds == sec
                            FilterChip(
                                selected = selected,
                                onClick = { onSelectAutoTurnSpeed(sec) },
                                label = { Text(stringResource(R.string.quran_auto_turn_seconds_value, sec)) },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("mushaf_auto_speed_$sec")
                            )
                        }
                    }
                }
            }

            SheetSwitchRow(
                title = stringResource(R.string.quran_keep_screen_on_title),
                checked = prefs.keepScreenOn,
                testTag = "quran_keep_screen_on_switch",
                onCheckedChange = onToggleKeepScreenOn
            )
            SheetSwitchRow(
                title = stringResource(R.string.quran_night_auto_title),
                checked = prefs.nightAutoAtNight,
                testTag = "quran_night_auto_switch",
                onCheckedChange = onToggleNightAuto
            )
        }
    }
}

@Composable
private fun SheetSwitchRow(
    title: String,
    checked: Boolean,
    testTag: String,
    onCheckedChange: (Boolean) -> Unit
) {
    val tokens = SakinahThemeExt.tokens
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyMedium,
            color = tokens.textPrimary,
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp)
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag)
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MemorizationModeBar(
    repeatTarget: Int,
    currentRepeat: Int,
    hideText: Boolean,
    repeatPageLock: Boolean?,
    memorizedCountLabel: String,
    isCurrentMemorized: Boolean?,
    onStepRepeat: () -> Unit,
    onResetRepeat: () -> Unit,
    onSelectRepeatTarget: (Int) -> Unit,
    onToggleHideText: () -> Unit,
    onToggleRepeatPageLock: (() -> Unit)? = null,
    onToggleMarkMemorized: (() -> Unit)? = null,
    onOpenRecitationReview: (() -> Unit)? = null
) {
    val tokens = SakinahThemeExt.tokens
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = tokens.surfaceVariant.copy(alpha = 0.96f),
        border = BorderStroke(1.dp, tokens.accentCyan.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .testTag("quran_memorization_bar")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = memorizedCountLabel,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = tokens.accentCyan
                )
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    AutoPageTurnLogic.REPEAT_COUNT_OPTIONS.forEach { opt ->
                        FilterChip(
                            selected = repeatTarget == opt,
                            onClick = { onSelectRepeatTarget(opt) },
                            label = { Text("${opt}x") },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("memo_repeat_option_$opt")
                        )
                    }
                }
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilterChip(
                    selected = currentRepeat >= repeatTarget,
                    onClick = onStepRepeat,
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Outlined.Repeat,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    label = {
                        Text(
                            "${stringResource(R.string.quran_memo_repeat_label)} ${
                                stringResource(R.string.quran_memo_repeat_count, currentRepeat, repeatTarget)
                            }"
                        )
                    },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("memo_repeat_step_chip")
                )
                if (currentRepeat > 0) {
                    IconButton(
                        onClick = onResetRepeat,
                        modifier = Modifier.testTag("memo_repeat_reset_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Replay,
                            contentDescription = stringResource(R.string.quran_memo_repeat_label),
                            tint = tokens.textSecondary
                        )
                    }
                }
                FilterChip(
                    selected = hideText,
                    onClick = onToggleHideText,
                    leadingIcon = {
                        Icon(
                            imageVector = if (hideText) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    label = {
                        Text(
                            stringResource(
                                if (hideText) R.string.quran_memo_show_text
                                else R.string.quran_memo_hide_text
                            )
                        )
                    },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("memo_hide_text_chip")
                )
                if (repeatPageLock != null && onToggleRepeatPageLock != null) {
                    FilterChip(
                        selected = repeatPageLock,
                        onClick = onToggleRepeatPageLock,
                        label = { Text(stringResource(R.string.quran_memo_repeat_page)) },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("memo_repeat_page_chip")
                    )
                }
                if (isCurrentMemorized != null && onToggleMarkMemorized != null) {
                    FilterChip(
                        selected = isCurrentMemorized,
                        onClick = onToggleMarkMemorized,
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Outlined.CheckCircle,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        label = {
                            Text(
                                stringResource(
                                    if (isCurrentMemorized) R.string.quran_memo_memorized_badge
                                    else R.string.quran_memo_mark_memorized
                                )
                            )
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("memo_mark_memorized_chip")
                    )
                }
                if (onOpenRecitationReview != null) {
                    FilterChip(
                        selected = false,
                        onClick = onOpenRecitationReview,
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Outlined.Mic,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        label = { Text(stringResource(R.string.quran_recitation_review_title)) },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("memo_bar_recitation_review_chip")
                    )
                }
            }
        }
    }
}

@Composable
fun ReviewModeBar(
    bookmarkCount: Int,
    currentIndex: Int,
    label: String,
    onPrevBookmark: () -> Unit,
    onNextBookmark: () -> Unit
) {
    val tokens = SakinahThemeExt.tokens
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = tokens.surfaceVariant.copy(alpha = 0.96f),
        border = BorderStroke(1.dp, tokens.accentMagenta.copy(alpha = 0.5f)),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .testTag("quran_review_bar")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(
                onClick = onPrevBookmark,
                enabled = bookmarkCount > 0,
                modifier = Modifier.testTag("review_prev_bookmark_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.NavigateBefore,
                    contentDescription = stringResource(R.string.quran_review_prev),
                    tint = tokens.accentMagenta
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = if (bookmarkCount > 0) {
                        stringResource(R.string.quran_review_title, currentIndex + 1, bookmarkCount)
                    } else {
                        stringResource(R.string.quran_review_last_position)
                    },
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = tokens.accentMagenta,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (bookmarkCount > 0) label else stringResource(R.string.quran_review_empty),
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(
                onClick = onNextBookmark,
                enabled = bookmarkCount > 0,
                modifier = Modifier.testTag("review_next_bookmark_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.NavigateNext,
                    contentDescription = stringResource(R.string.quran_review_next),
                    tint = tokens.accentMagenta
                )
            }
        }
    }
}

@Composable
fun DailyWirdBar(
    prefs: QuranReadingPreferences,
    onConfigureTarget: () -> Unit
) {
    val tokens = SakinahThemeExt.tokens
    val progress = DailyWirdLogic.computeProgress(
        unit = prefs.wirdUnit,
        target = prefs.wirdTarget,
        pagesReadToday = prefs.wirdPagesRead.size,
        ayahsReadToday = prefs.wirdAyahsRead.size
    )
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = tokens.surfaceVariant.copy(alpha = 0.96f),
        border = BorderStroke(
            1.dp,
            (if (progress.isCompleted) tokens.accentSuccess else tokens.accentGold).copy(alpha = 0.55f)
        ),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .clickable(onClick = onConfigureTarget)
            .testTag("quran_daily_wird_bar")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (progress.isCompleted) {
                        stringResource(R.string.quran_wird_completed)
                    } else if (progress.unit == DailyWirdUnit.PAGES) {
                        stringResource(
                            R.string.quran_wird_progress_pages,
                            progress.readCount,
                            progress.targetCount,
                            progress.remainingCount
                        )
                    } else {
                        stringResource(
                            R.string.quran_wird_progress_ayahs,
                            progress.readCount,
                            progress.targetCount,
                            progress.remainingCount
                        )
                    },
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = if (progress.isCompleted) tokens.accentSuccess else tokens.accentGold,
                    modifier = Modifier.weight(1f)
                )
                TextButton(
                    onClick = onConfigureTarget,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text(stringResource(R.string.quran_wird_target_label))
                }
            }
            LinearProgressIndicator(
                progress = { progress.progressFraction },
                color = if (progress.isCompleted) tokens.accentSuccess else tokens.accentGold,
                trackColor = tokens.cardBorder,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
fun AutoPageTurnPill(
    speedSeconds: Int,
    isPaused: Boolean,
    isRoadMode: Boolean,
    onTogglePause: () -> Unit
) {
    val tokens = SakinahThemeExt.tokens
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = tokens.surfaceVariant.copy(alpha = 0.94f),
        border = BorderStroke(1.dp, tokens.accentLime.copy(alpha = 0.6f)),
        modifier = Modifier
            .heightIn(min = 48.dp)
            .clickable(onClick = onTogglePause)
            .testTag("mushaf_auto_turn_pill")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = if (isPaused) Icons.Outlined.PlayArrow else Icons.Outlined.Pause,
                contentDescription = null,
                tint = tokens.accentLime,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = buildString {
                    if (isRoadMode) {
                        append(stringResource(R.string.quran_mode_road))
                        append(" · ")
                    }
                    append(
                        if (isPaused) stringResource(R.string.quran_auto_turn_paused)
                        else stringResource(R.string.quran_auto_turn_running, speedSeconds)
                    )
                },
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = tokens.textPrimary
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun DailyWirdTargetDialog(
    currentUnit: DailyWirdUnit,
    currentTarget: Int,
    onConfirm: (DailyWirdUnit, Int) -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = SakinahThemeExt.tokens
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = tokens.surfaceVariant,
        title = { Text(stringResource(R.string.quran_wird_target_label)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = stringResource(R.string.quran_wird_unit_pages),
                    style = MaterialTheme.typography.labelLarge,
                    color = tokens.accentGold
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    DailyWirdLogic.PAGE_TARGET_OPTIONS.forEach { count ->
                        val selected = currentUnit == DailyWirdUnit.PAGES && currentTarget == count
                        FilterChip(
                            selected = selected,
                            onClick = {
                                onConfirm(DailyWirdUnit.PAGES, count)
                                onDismiss()
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = tokens.accentGold.copy(alpha = 0.2f),
                                selectedLabelColor = tokens.accentGold
                            ),
                            label = { Text(stringResource(R.string.quran_wird_pages_value, count)) },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("wird_pages_option_$count")
                        )
                    }
                }
                HorizontalDivider(color = tokens.cardBorder)
                Text(
                    text = stringResource(R.string.quran_wird_unit_ayahs),
                    style = MaterialTheme.typography.labelLarge,
                    color = tokens.accentCyan
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    DailyWirdLogic.AYAH_TARGET_OPTIONS.forEach { count ->
                        val selected = currentUnit == DailyWirdUnit.AYAHS && currentTarget == count
                        FilterChip(
                            selected = selected,
                            onClick = {
                                onConfirm(DailyWirdUnit.AYAHS, count)
                                onDismiss()
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = tokens.accentCyan.copy(alpha = 0.2f),
                                selectedLabelColor = tokens.accentCyan
                            ),
                            label = { Text(stringResource(R.string.quran_wird_ayahs_value, count)) },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("wird_ayahs_option_$count")
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text(stringResource(R.string.dialog_close))
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AutoTurnSpeedBottomSheet(
    selectedSeconds: Int,
    onSelect: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = SakinahThemeExt.tokens
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = tokens.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = stringResource(R.string.quran_auto_turn_speed_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = tokens.accentCyan
            )
            AutoPageTurnLogic.SPEED_OPTIONS.forEach { sec ->
                val selected = sec == selectedSeconds
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (selected) tokens.accentCyan.copy(alpha = 0.14f) else tokens.surfaceVariant,
                    border = BorderStroke(
                        1.dp,
                        if (selected) tokens.accentCyan else tokens.cardBorder
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clickable {
                            onSelect(sec)
                            onDismiss()
                        }
                        .testTag("quran_auto_turn_speed_option_$sec")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = stringResource(R.string.quran_auto_turn_seconds_value, sec),
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                            color = tokens.textPrimary
                        )
                        if (selected) {
                            Icon(
                                imageVector = Icons.Outlined.Check,
                                contentDescription = null,
                                tint = tokens.accentCyan
                            )
                        }
                    }
                }
            }
        }
    }
}

