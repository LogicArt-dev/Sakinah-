package com.logicart.sakinah.feature.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AlarmOn
import androidx.compose.material.icons.outlined.BatteryChargingFull
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Fullscreen
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.logicart.sakinah.BuildConfig
import com.logicart.sakinah.R
import com.logicart.sakinah.core.data.prefs.SettingsRepository
import com.logicart.sakinah.core.design.SakinahThemeExt
import com.logicart.sakinah.core.notifications.FullScreenIntentHelper
import com.logicart.sakinah.core.notifications.PowerReliabilityHelper
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun BackgroundReliabilityDialog(
    isBatteryUnrestricted: Boolean,
    isExactAlarmAllowed: Boolean,
    isNotificationPermissionGranted: Boolean = true,
    isFullScreenIntentAllowed: Boolean = true,
    isOverlayAllowed: Boolean = true,
    lastPrepTriggerMs: Long = 0L,
    lastPrepPrayer: String = "",
    lastSalawatTriggerMs: Long = 0L,
    lastAlarmError: String = "",
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val colors = SakinahThemeExt.colors

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surface,
        titleContentColor = MaterialTheme.colorScheme.onSurface,
        title = {
            Text(
                text = stringResource(R.string.settings_background_reliability_title),
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = stringResource(R.string.settings_background_reliability_body),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.muted
                )

                ReliabilityStatusRow(
                    icon = Icons.Outlined.Notifications,
                    title = stringResource(R.string.settings_reliability_notif_title),
                    granted = isNotificationPermissionGranted,
                    grantedLabel = stringResource(R.string.settings_reliability_status_ok),
                    actionNeededLabel = stringResource(R.string.settings_reliability_status_needed)
                )
                if (!isNotificationPermissionGranted) {
                    Button(
                        onClick = { PowerReliabilityHelper.openNotificationSettings(context) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("reliability_notif_button")
                    ) {
                        Text(text = stringResource(R.string.settings_reliability_open_notif))
                    }
                }

                ReliabilityStatusRow(
                    icon = Icons.Outlined.BatteryChargingFull,
                    title = stringResource(R.string.settings_reliability_battery_title),
                    granted = isBatteryUnrestricted,
                    grantedLabel = stringResource(R.string.settings_reliability_status_ok),
                    actionNeededLabel = stringResource(R.string.settings_reliability_status_needed)
                )
                if (!isBatteryUnrestricted) {
                    Button(
                        onClick = { PowerReliabilityHelper.openBatteryOptimizationSettings(context) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("reliability_battery_button")
                    ) {
                        Text(text = stringResource(R.string.settings_reliability_open_battery))
                    }
                }

                ReliabilityStatusRow(
                    icon = Icons.Outlined.AlarmOn,
                    title = stringResource(R.string.settings_reliability_exact_title),
                    granted = isExactAlarmAllowed,
                    grantedLabel = stringResource(R.string.settings_reliability_status_ok),
                    actionNeededLabel = stringResource(R.string.settings_reliability_status_needed)
                )
                if (!isExactAlarmAllowed) {
                    Button(
                        onClick = { PowerReliabilityHelper.openExactAlarmSettings(context) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("reliability_exact_alarm_button")
                    ) {
                        Text(text = stringResource(R.string.settings_reliability_open_exact))
                    }
                }

                ReliabilityStatusRow(
                    icon = Icons.Outlined.Fullscreen,
                    title = stringResource(R.string.settings_reliability_auto_show_reminder_title),
                    subtitle = stringResource(R.string.settings_reliability_auto_show_reminder_subtitle),
                    granted = isFullScreenIntentAllowed,
                    grantedLabel = stringResource(R.string.settings_reliability_status_ok),
                    actionNeededLabel = stringResource(R.string.settings_reliability_status_needed)
                )
                if (!isFullScreenIntentAllowed) {
                    Button(
                        onClick = { FullScreenIntentHelper.openFullScreenIntentSettings(context) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("reliability_fullscreen_button")
                    ) {
                        Text(text = stringResource(R.string.settings_reliability_open_fullscreen))
                    }
                }

                ReliabilityStatusRow(
                    icon = Icons.Outlined.Layers,
                    title = stringResource(R.string.settings_reliability_overlay_title),
                    granted = isOverlayAllowed,
                    grantedLabel = stringResource(R.string.settings_reliability_status_ok),
                    actionNeededLabel = stringResource(R.string.settings_reliability_status_needed)
                )
                if (!isOverlayAllowed) {
                    Button(
                        onClick = { FullScreenIntentHelper.openOverlaySettings(context) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("reliability_overlay_button")
                    ) {
                        Text(text = stringResource(R.string.settings_reliability_open_overlay))
                    }
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = colors.card,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.settings_reliability_oem_title),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = stringResource(R.string.settings_reliability_lockscreen_guidance),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = stringResource(R.string.settings_reliability_oem_body),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.muted
                        )
                    }
                }

                OutlinedButton(
                    onClick = { PowerReliabilityHelper.openAppDetailsSettings(context) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("reliability_app_info_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Settings,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(text = stringResource(R.string.settings_reliability_open_app_info))
                }

                Text(
                    text = stringResource(R.string.settings_reliability_doze_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.muted
                )

                if (BuildConfig.DEBUG) {
                    val timeFormatter = remember { SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US) }
                    val neverLabel = stringResource(R.string.settings_reliability_never)
                    val prepValue = if (lastPrepTriggerMs > 0L) {
                        "${lastPrepPrayer.ifBlank { "?" }} @ ${timeFormatter.format(Date(lastPrepTriggerMs))}"
                    } else {
                        neverLabel
                    }
                    val salawatValue = if (lastSalawatTriggerMs > 0L) {
                        timeFormatter.format(Date(lastSalawatTriggerMs))
                    } else {
                        neverLabel
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = colors.card,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("reliability_diagnostics_card")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.settings_reliability_diagnostics_title),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.primaryAccent
                            )
                            Text(
                                text = stringResource(R.string.settings_reliability_last_prep, prepValue),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = stringResource(R.string.settings_reliability_last_salawat, salawatValue),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            if (lastAlarmError.isNotBlank()) {
                                Text(
                                    text = stringResource(R.string.settings_reliability_last_error, lastAlarmError),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("reliability_dialog_close_button")
            ) {
                Text(stringResource(R.string.dialog_close))
            }
        }
    )
}

@Composable
private fun ReliabilityStatusRow(
    icon: ImageVector,
    title: String,
    granted: Boolean,
    grantedLabel: String,
    actionNeededLabel: String,
    subtitle: String? = null
) {
    val colors = SakinahThemeExt.colors
    val statusColor = if (granted) colors.success else MaterialTheme.colorScheme.error
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = colors.card,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = statusColor,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.muted
                    )
                }
                Text(
                    text = if (granted) grantedLabel else actionNeededLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = statusColor
                )
            }
            Icon(
                imageVector = if (granted) Icons.Outlined.CheckCircle else Icons.Outlined.WarningAmber,
                contentDescription = null,
                tint = statusColor,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SalawatIntervalBottomSheet(
    selectedMinutes: Int,
    onSelect: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val colors = SakinahThemeExt.colors

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.surface,
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        Column(modifier = Modifier.padding(bottom = 24.dp)) {
            Text(
                text = stringResource(R.string.settings_salawat_interval),
                style = MaterialTheme.typography.titleLarge,
                color = colors.primaryAccent,
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp)
            )
            Spacer(modifier = Modifier.height(8.dp))
            LazyColumn(modifier = Modifier.fillMaxWidth()) {
                items(SettingsRepository.SALAWAT_INTERVAL_OPTIONS) { minutes ->
                    val isSelected = minutes == selectedMinutes
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .clickable {
                                onSelect(minutes)
                                onDismiss()
                            }
                            .padding(horizontal = 20.dp, vertical = 8.dp)
                            .testTag("salawat_interval_$minutes"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = isSelected,
                            onClick = null,
                            colors = RadioButtonDefaults.colors(
                                selectedColor = colors.primaryAccent,
                                unselectedColor = colors.muted
                            )
                        )
                        Spacer(modifier = Modifier.width(16.dp))
                        Text(
                            text = stringResource(R.string.settings_salawat_interval_value, minutes),
                            style = MaterialTheme.typography.bodyLarge,
                            color = if (isSelected) colors.primaryAccent else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SalawatHoursBottomSheet(
    startMode: String,
    startHour: Int,
    endHour: Int,
    onSelect: (mode: String, startHour: Int, endHour: Int) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val colors = SakinahThemeExt.colors
    var draftMode by remember(startMode) { mutableStateOf(startMode) }
    var draftStart by remember(startHour) { mutableIntStateOf(startHour.coerceIn(0, 22)) }
    var draftEnd by remember(endHour) { mutableIntStateOf(endHour.coerceIn(draftStart + 1, 23)) }
    var showCustom by remember(startMode, startHour, endHour) {
        mutableStateOf(
            startMode == SettingsRepository.SALAWAT_MODE_FIXED &&
                (startHour to endHour) !in listOf(6 to 22, 8 to 22, 9 to 23)
        )
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.surface,
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 8.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = stringResource(R.string.settings_salawat_hours),
                style = MaterialTheme.typography.titleLarge,
                color = colors.primaryAccent
            )

            // Preset 1: Default dynamic Fajr - 30 min -> 10:00 PM
            val isFajrPresetSelected = draftMode == SettingsRepository.SALAWAT_MODE_BEFORE_FAJR_30 && !showCustom
            SalawatPresetRow(
                label = stringResource(R.string.settings_salawat_hours_before_fajr_preset),
                selected = isFajrPresetSelected,
                testTag = "salawat_hours_before_fajr_30",
                onClick = {
                    draftMode = SettingsRepository.SALAWAT_MODE_BEFORE_FAJR_30
                    draftEnd = SettingsRepository.DEFAULT_SALAWAT_END_HOUR
                    showCustom = false
                }
            )

            // Presets 2-4: Fixed windows
            val fixedPresets = listOf(
                Triple(6, 22, R.string.settings_salawat_hours_6_22),
                Triple(8, 22, R.string.settings_salawat_hours_8_22),
                Triple(9, 23, R.string.settings_salawat_hours_9_23)
            )
            fixedPresets.forEach { (s, e, labelRes) ->
                val isSelected = draftMode == SettingsRepository.SALAWAT_MODE_FIXED &&
                    !showCustom && draftStart == s && draftEnd == e
                SalawatPresetRow(
                    label = stringResource(labelRes),
                    selected = isSelected,
                    testTag = "salawat_hours_${s}_${e}",
                    onClick = {
                        draftMode = SettingsRepository.SALAWAT_MODE_FIXED
                        draftStart = s
                        draftEnd = e
                        showCustom = false
                    }
                )
            }

            // Preset 5: Custom fixed range
            SalawatPresetRow(
                label = stringResource(R.string.settings_salawat_hours_custom),
                selected = showCustom,
                testTag = "salawat_hours_custom",
                onClick = {
                    draftMode = SettingsRepository.SALAWAT_MODE_FIXED
                    showCustom = true
                }
            )

            if (showCustom) {
                HorizontalDivider(color = colors.card)
                HourStepperRow(
                    label = stringResource(R.string.settings_salawat_start_hour),
                    hour = draftStart,
                    canDecrease = draftStart > 0,
                    canIncrease = draftStart < 22 && draftStart + 1 < draftEnd,
                    onDecrease = { draftStart = (draftStart - 1).coerceAtLeast(0) },
                    onIncrease = { draftStart = (draftStart + 1).coerceAtMost(draftEnd - 1) },
                    testTagPrefix = "salawat_start_hour"
                )
                HorizontalDivider(color = colors.card)
                HourStepperRow(
                    label = stringResource(R.string.settings_salawat_end_hour),
                    hour = draftEnd,
                    canDecrease = draftEnd > draftStart + 1,
                    canIncrease = draftEnd < 23,
                    onDecrease = { draftEnd = (draftEnd - 1).coerceAtLeast(draftStart + 1) },
                    onIncrease = { draftEnd = (draftEnd + 1).coerceAtMost(23) },
                    testTagPrefix = "salawat_end_hour"
                )
            }

            Button(
                onClick = {
                    onSelect(draftMode, draftStart, draftEnd)
                    onDismiss()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("salawat_hours_save")
            ) {
                Text(stringResource(R.string.mushaf_jump_go))
            }
        }
    }
}

@Composable
private fun SalawatPresetRow(
    label: String,
    selected: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    val colors = SakinahThemeExt.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) colors.primaryAccent.copy(alpha = 0.14f) else colors.card.copy(alpha = 0.5f))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RadioButton(
            selected = selected,
            onClick = null,
            colors = RadioButtonDefaults.colors(
                selectedColor = colors.primaryAccent,
                unselectedColor = colors.muted
            )
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = if (selected) colors.primaryAccent else MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun HourStepperRow(
    label: String,
    hour: Int,
    canDecrease: Boolean,
    canIncrease: Boolean,
    onDecrease: () -> Unit,
    onIncrease: () -> Unit,
    testTagPrefix: String
) {
    val colors = SakinahThemeExt.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
        IconButton(
            onClick = onDecrease,
            enabled = canDecrease,
            modifier = Modifier.testTag("${testTagPrefix}_minus")
        ) {
            Icon(
                imageVector = Icons.Outlined.Remove,
                contentDescription = stringResource(R.string.calendar_hijri_offset_minus),
                tint = if (canDecrease) colors.primaryAccent else colors.muted
            )
        }
        Text(
            text = formatSingleHour(hour),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = colors.primaryAccent
        )
        IconButton(
            onClick = onIncrease,
            enabled = canIncrease,
            modifier = Modifier.testTag("${testTagPrefix}_plus")
        ) {
            Icon(
                imageVector = Icons.Outlined.Add,
                contentDescription = stringResource(R.string.calendar_hijri_offset_plus),
                tint = if (canIncrease) colors.primaryAccent else colors.muted
            )
        }
    }
}

private fun formatSingleHour(hour: Int): String {
    val h12 = when {
        hour == 0 -> 12
        hour > 12 -> hour - 12
        else -> hour
    }
    val suffix = if (hour < 12) "AM" else "PM"
    return "$h12:00 $suffix"
}

fun formatHourRange(startHour: Int, endHour: Int): String =
    "${formatSingleHour(startHour)} - ${formatSingleHour(endHour)}"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrepLeadMinutesBottomSheet(
    title: String,
    selectedMinutes: Int,
    options: List<Int>,
    testTagPrefix: String,
    onSelect: (Int) -> Unit,
    onDismiss: () -> Unit,
    zeroLabel: String? = null
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val colors = SakinahThemeExt.colors

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.surface,
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        Column(modifier = Modifier.padding(bottom = 24.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = colors.primaryAccent,
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp)
            )
            Spacer(modifier = Modifier.height(8.dp))
            LazyColumn(modifier = Modifier.fillMaxWidth()) {
                items(options) { minutes ->
                    val isSelected = selectedMinutes == minutes
                    val labelText = if (minutes == 0 && zeroLabel != null) {
                        zeroLabel
                    } else {
                        stringResource(R.string.settings_pre_adhan_minutes_value, minutes)
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .clickable {
                                onSelect(minutes)
                                onDismiss()
                            }
                            .padding(horizontal = 20.dp, vertical = 8.dp)
                            .testTag("${testTagPrefix}_$minutes"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = isSelected,
                            onClick = null,
                            colors = RadioButtonDefaults.colors(
                                selectedColor = colors.primaryAccent,
                                unselectedColor = colors.muted
                            )
                        )
                        Spacer(modifier = Modifier.width(16.dp))
                        Text(
                            text = labelText,
                            style = MaterialTheme.typography.bodyLarge,
                            color = if (isSelected) colors.primaryAccent else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun CompactPrayerToggleRow(
    label: String,
    checked: Boolean,
    testTag: String,
    onCheckedChange: (Boolean) -> Unit
) {
    val tokens = SakinahThemeExt.tokens
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .padding(start = 64.dp, end = 12.dp, top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = tokens.textPrimary,
            modifier = Modifier.weight(1f)
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag)
        )
    }
}
