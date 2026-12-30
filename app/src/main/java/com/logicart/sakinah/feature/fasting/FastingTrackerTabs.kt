package com.logicart.sakinah.feature.fasting

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.EventNote
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.logicart.sakinah.R
import com.logicart.sakinah.core.data.db.FastingLogEntity
import com.logicart.sakinah.core.design.SakinahThemeExt
import com.logicart.sakinah.core.ui.SakinahCard
import com.logicart.sakinah.core.ui.SakinahIconBadge
import com.logicart.sakinah.core.ui.isArabicLocale
import com.logicart.sakinah.core.utils.ArabicNumerals
import com.logicart.sakinah.core.utils.IslamicDateHelper
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalDate

@Composable
fun TodayFastingToggleCard(
    todayLogged: Boolean,
    hijriOffset: Int,
    onToggleToday: () -> Unit
) {
    val tokens = SakinahThemeExt.tokens
    val accent = tokens.accentCyan
    val isArabic = isArabicLocale()
    val today = LocalDate.now()
    val hijriLabel = IslamicDateHelper.formatHijri(today, hijriOffset, isArabic)

    SakinahCard(
        showPattern = false,
        accentBorderColor = if (todayLogged) accent.copy(alpha = 0.6f) else tokens.cardBorder
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                SakinahIconBadge(
                    icon = if (todayLogged) Icons.Outlined.CheckCircle else Icons.Outlined.CalendarToday,
                    tint = accent,
                    size = 40.dp,
                    iconSize = 20.dp
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.fasting_today_card_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = tokens.textPrimary
                    )
                    Text(
                        text = hijriLabel,
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.textSecondary
                    )
                }
            }
            if (todayLogged) {
                Button(
                    onClick = onToggleToday,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = accent,
                        contentColor = tokens.background
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("fasting_today_toggle_button")
                ) {
                    Text(
                        text = stringResource(R.string.fasting_today_toggle_on),
                        fontWeight = FontWeight.Bold
                    )
                }
            } else {
                OutlinedButton(
                    onClick = onToggleToday,
                    border = BorderStroke(1.dp, accent),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("fasting_today_toggle_button")
                ) {
                    Text(
                        text = stringResource(R.string.fasting_today_toggle_off),
                        color = accent,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QadaTrackingTab(
    state: VoluntaryFastingUiState,
    snackbarHostState: SnackbarHostState,
    onSelectYear: (Int) -> Unit,
    onAdjustOwed: (Int, Int) -> Unit,
    onToggleTodayQada: (Int) -> Unit,
    onSetReminderEnabled: (Boolean) -> Unit,
    onSetReminderDay: (Int) -> Unit
) {
    val tokens = SakinahThemeExt.tokens
    val accent = tokens.accentGold
    val isArabic = isArabicLocale()
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val permissionDeniedMsg = stringResource(R.string.settings_notifications_permission_denied)

    val years = (state.currentHijriYear downTo (state.currentHijriYear - 4).coerceAtLeast(1440)).toList()
    val selectedYear = state.selectedQadaYear
    val owed = state.qadaOwedByYear[selectedYear] ?: 0
    val completed = state.qadaCompletedByYear[selectedYear] ?: 0
    val remaining = (owed - completed).coerceAtLeast(0)
    val progress = if (owed > 0) (completed.toFloat() / owed.toFloat()).coerceIn(0f, 1f) else 0f

    val notifLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            onSetReminderEnabled(true)
        } else {
            coroutineScope.launch { snackbarHostState.showSnackbar(permissionDeniedMsg) }
        }
    }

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
                accentBorderColor = accent.copy(alpha = 0.45f)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = stringResource(R.string.fasting_qada_year_label),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = accent
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        years.forEach { year ->
                            val selected = year == selectedYear
                            val yearLabel = if (isArabic) {
                                "${ArabicNumerals.toArabicIndic(year)} هـ"
                            } else {
                                "$year AH"
                            }
                            FilterChip(
                                selected = selected,
                                onClick = { onSelectYear(year) },
                                label = { Text(yearLabel) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = accent.copy(alpha = 0.2f),
                                    selectedLabelColor = accent
                                ),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("qada_year_chip_$year")
                            )
                        }
                    }

                    HorizontalDivider(color = tokens.cardBorder)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.fasting_qada_owed_label),
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = tokens.textPrimary
                            )
                            Text(
                                text = stringResource(R.string.fasting_qada_progress_format, completed, owed),
                                style = MaterialTheme.typography.bodySmall,
                                color = tokens.textSecondary
                            )
                            Text(
                                text = stringResource(R.string.fasting_qada_remaining_format, remaining),
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = accent
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            IconButton(
                                onClick = { onAdjustOwed(selectedYear, -1) },
                                modifier = Modifier.testTag("qada_owed_minus")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Remove,
                                    contentDescription = stringResource(R.string.fasting_qada_owed_label),
                                    tint = tokens.textPrimary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = accent.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, accent.copy(alpha = 0.4f))
                            ) {
                                Text(
                                    text = if (isArabic) ArabicNumerals.toArabicIndic(owed) else owed.toString(),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = accent,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                                )
                            }
                            IconButton(
                                onClick = { onAdjustOwed(selectedYear, 1) },
                                modifier = Modifier.testTag("qada_owed_plus")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Add,
                                    contentDescription = stringResource(R.string.fasting_qada_owed_label),
                                    tint = tokens.textPrimary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }

                    if (owed > 0) {
                        LinearProgressIndicator(
                            progress = { progress },
                            color = accent,
                            trackColor = tokens.cardBorder,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(999.dp))
                        )
                    }

                    Button(
                        onClick = { onToggleTodayQada(selectedYear) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (state.todayQadaLogged) tokens.accentCyan else accent,
                            contentColor = tokens.background
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("qada_log_today_button")
                    ) {
                        Text(
                            text = if (state.todayQadaLogged) {
                                stringResource(R.string.fasting_today_toggle_on)
                            } else {
                                stringResource(R.string.fasting_qada_log_today)
                            },
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        item {
            SakinahCard(
                showPattern = false,
                accentBorderColor = if (state.qadaReminderEnabled) accent.copy(alpha = 0.5f) else tokens.cardBorder
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SakinahIconBadge(
                            icon = Icons.Outlined.NotificationsActive,
                            tint = accent,
                            size = 38.dp,
                            iconSize = 20.dp
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.fasting_qada_reminder_title),
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = tokens.textPrimary
                            )
                            Text(
                                text = stringResource(R.string.fasting_qada_reminder_subtitle),
                                style = MaterialTheme.typography.bodySmall,
                                color = tokens.textSecondary
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Switch(
                            checked = state.qadaReminderEnabled,
                            onCheckedChange = { want ->
                                if (!want) {
                                    onSetReminderEnabled(false)
                                } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    val granted = ContextCompat.checkSelfPermission(
                                        context,
                                        Manifest.permission.POST_NOTIFICATIONS
                                    ) == PackageManager.PERMISSION_GRANTED
                                    if (granted) {
                                        onSetReminderEnabled(true)
                                    } else {
                                        notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    }
                                } else {
                                    onSetReminderEnabled(true)
                                }
                            },
                            modifier = Modifier.testTag("qada_reminder_switch")
                        )
                    }

                    if (state.qadaReminderEnabled) {
                        HorizontalDivider(color = tokens.cardBorder)
                        Text(
                            text = stringResource(R.string.fasting_qada_reminder_day),
                            style = MaterialTheme.typography.labelLarge,
                            color = tokens.textSecondary
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            (1..7).forEach { dow ->
                                val selected = state.qadaReminderDayOfWeek == dow
                                FilterChip(
                                    selected = selected,
                                    onClick = { onSetReminderDay(dow) },
                                    label = {
                                        Text(IslamicDateHelper.weekdayLabel(DayOfWeek.of(dow), isArabic))
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = accent.copy(alpha = 0.2f),
                                        selectedLabelColor = accent
                                    ),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("qada_reminder_day_$dow")
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun FastingLogTab(
    state: VoluntaryFastingUiState,
    onDeleteLog: (FastingLogEntity) -> Unit
) {
    val tokens = SakinahThemeExt.tokens
    val isArabic = isArabicLocale()
    val grouped = state.allLogs.groupBy { it.hijriYear to it.hijriMonth }

    LazyColumn(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 640.dp),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 36.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LogSummaryPill(
                    text = stringResource(R.string.fasting_log_summary_total, state.allLogs.size),
                    tint = tokens.accentCyan,
                    modifier = Modifier.weight(1f)
                )
                LogSummaryPill(
                    text = stringResource(R.string.fasting_log_summary_voluntary, state.voluntaryCount),
                    tint = tokens.accentGold,
                    modifier = Modifier.weight(1f)
                )
                LogSummaryPill(
                    text = stringResource(R.string.fasting_log_summary_qada, state.qadaCount),
                    tint = tokens.accentSuccess,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        if (state.allLogs.isEmpty()) {
            item {
                SakinahCard(showPattern = false) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SakinahIconBadge(
                            icon = Icons.Outlined.EventNote,
                            tint = tokens.accentGold,
                            size = 44.dp,
                            iconSize = 22.dp
                        )
                        Text(
                            text = stringResource(R.string.fasting_log_empty),
                            style = MaterialTheme.typography.bodyMedium,
                            color = tokens.textSecondary
                        )
                    }
                }
            }
        } else {
            grouped.forEach { (yearMonth, entries) ->
                val (hYear, hMonth) = yearMonth
                val monthName = if (isArabic) {
                    IslamicDateHelper.arabicMonths.getOrElse(hMonth - 1) { "" }
                } else {
                    IslamicDateHelper.englishMonths.getOrElse(hMonth - 1) { "" }
                }
                val headerLabel = if (isArabic) {
                    "$monthName ${ArabicNumerals.toArabicIndic(hYear)} هـ"
                } else {
                    "$monthName $hYear AH"
                }
                item(key = "hdr_${hYear}_$hMonth") {
                    Text(
                        text = headerLabel,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = tokens.accentGold,
                        modifier = Modifier.padding(top = 4.dp, start = 4.dp)
                    )
                }
                items(
                    items = entries,
                    key = { "${it.date}_${it.type}" }
                ) { entry ->
                    val isQada = entry.type == FastingLogEntity.TYPE_QADA
                    val chipColor = if (isQada) tokens.accentGold else tokens.accentCyan
                    SakinahCard(showPattern = false) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = entry.hijriDate.ifBlank { entry.date },
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = tokens.textPrimary
                                )
                                Text(
                                    text = entry.date,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = tokens.textSecondary
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = chipColor.copy(alpha = 0.16f),
                                border = BorderStroke(1.dp, chipColor.copy(alpha = 0.4f))
                            ) {
                                Text(
                                    text = if (isQada) {
                                        stringResource(R.string.fasting_type_qada)
                                    } else {
                                        stringResource(R.string.fasting_type_voluntary)
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = chipColor,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(4.dp))
                            IconButton(
                                onClick = { onDeleteLog(entry) },
                                modifier = Modifier.testTag("fasting_log_delete_${entry.date}_${entry.type}")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.DeleteOutline,
                                    contentDescription = stringResource(R.string.fasting_log_delete_cd),
                                    tint = tokens.textSecondary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LogSummaryPill(
    text: String,
    tint: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = tint.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, tint.copy(alpha = 0.4f))
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = tint,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp)
        )
    }
}
