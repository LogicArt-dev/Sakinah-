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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Text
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.logicart.sakinah.R
import com.logicart.sakinah.core.athkar.AthkarLoader
import com.logicart.sakinah.core.data.prefs.PeriodicDhikrStyle
import com.logicart.sakinah.core.data.prefs.SettingsRepository
import com.logicart.sakinah.core.design.SakinahThemeExt
import com.logicart.sakinah.core.ui.isArabicLocale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PeriodicDhikrIntervalBottomSheet(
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
                text = stringResource(R.string.settings_periodic_dhikr_interval),
                style = MaterialTheme.typography.titleLarge,
                color = colors.primaryAccent,
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp)
            )
            Spacer(modifier = Modifier.height(8.dp))
            LazyColumn(modifier = Modifier.fillMaxWidth()) {
                items(SettingsRepository.PERIODIC_DHIKR_INTERVAL_OPTIONS) { minutes ->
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
                            .testTag("periodic_dhikr_interval_$minutes"),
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
                            text = stringResource(R.string.settings_periodic_dhikr_interval_value, minutes),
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
fun PeriodicDhikrCategoriesBottomSheet(
    selectedCategories: Set<String>,
    onConfirm: (Set<String>) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val isArabic = isArabicLocale()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val colors = SakinahThemeExt.colors
    val categoryMap = remember(context) {
        runCatching { AthkarLoader.loadCategories(context) }
            .getOrDefault(emptyList())
            .associateBy { it.id }
    }
    var draft by remember(selectedCategories) { mutableStateOf(selectedCategories) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.surface,
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 24.dp)
        ) {
            Text(
                text = stringResource(R.string.settings_periodic_dhikr_categories),
                style = MaterialTheme.typography.titleLarge,
                color = colors.primaryAccent,
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp)
            )
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
            ) {
                items(SettingsRepository.ALL_PERIODIC_DHIKR_CATEGORIES) { catId ->
                    val label = when (catId) {
                        "salawat" -> stringResource(R.string.periodic_dhikr_cat_salawat)
                        "custom" -> stringResource(R.string.periodic_dhikr_cat_custom)
                        else -> categoryMap[catId]?.let { if (isArabic) it.title_ar else it.title_en } ?: catId
                    }
                    val checked = catId in draft
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .clickable {
                                draft = if (checked && draft.size > 1) {
                                    draft - catId
                                } else {
                                    draft + catId
                                }
                            }
                            .padding(horizontal = 20.dp, vertical = 6.dp)
                            .testTag("periodic_dhikr_category_$catId"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = checked,
                            onCheckedChange = null,
                            colors = CheckboxDefaults.colors(
                                checkedColor = colors.primaryAccent,
                                uncheckedColor = colors.muted
                            )
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = label,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            Button(
                onClick = {
                    onConfirm(draft)
                    onDismiss()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .heightIn(min = 48.dp)
                    .testTag("periodic_dhikr_categories_save")
            ) {
                Text(stringResource(R.string.custom_athkar_save))
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PeriodicDhikrHoursBottomSheet(
    startHour: Int,
    endHour: Int,
    onSelect: (Int, Int) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val colors = SakinahThemeExt.colors
    var draftStart by remember(startHour) { mutableIntStateOf(startHour.coerceIn(0, 22)) }
    var draftEnd by remember(endHour) { mutableIntStateOf(endHour.coerceIn(draftStart + 1, 23)) }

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
                text = stringResource(R.string.settings_periodic_dhikr_hours),
                style = MaterialTheme.typography.titleLarge,
                color = colors.primaryAccent
            )
            HorizontalDivider(color = colors.card)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.settings_salawat_start_hour),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = { draftStart = (draftStart - 1).coerceAtLeast(0) },
                    enabled = draftStart > 0,
                    modifier = Modifier.testTag("periodic_dhikr_start_minus")
                ) {
                    Icon(Icons.Outlined.Remove, contentDescription = stringResource(R.string.calendar_hijri_offset_minus))
                }
                Text(
                    text = formatHourSimple(draftStart),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = colors.primaryAccent
                )
                IconButton(
                    onClick = { draftStart = (draftStart + 1).coerceAtMost(draftEnd - 1) },
                    enabled = draftStart + 1 < draftEnd,
                    modifier = Modifier.testTag("periodic_dhikr_start_plus")
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = stringResource(R.string.calendar_hijri_offset_plus))
                }
            }
            HorizontalDivider(color = colors.card)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.settings_salawat_end_hour),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = { draftEnd = (draftEnd - 1).coerceAtLeast(draftStart + 1) },
                    enabled = draftEnd > draftStart + 1,
                    modifier = Modifier.testTag("periodic_dhikr_end_minus")
                ) {
                    Icon(Icons.Outlined.Remove, contentDescription = stringResource(R.string.calendar_hijri_offset_minus))
                }
                Text(
                    text = formatHourSimple(draftEnd),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = colors.primaryAccent
                )
                IconButton(
                    onClick = { draftEnd = (draftEnd + 1).coerceAtMost(23) },
                    enabled = draftEnd < 23,
                    modifier = Modifier.testTag("periodic_dhikr_end_plus")
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = stringResource(R.string.calendar_hijri_offset_plus))
                }
            }
            Button(
                onClick = {
                    onSelect(draftStart, draftEnd)
                    onDismiss()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("periodic_dhikr_hours_save")
            ) {
                Text(stringResource(R.string.custom_athkar_save))
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PeriodicDhikrStyleBottomSheet(
    selectedStyle: PeriodicDhikrStyle,
    onSelect: (PeriodicDhikrStyle) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val colors = SakinahThemeExt.colors
    val options = listOf(
        PeriodicDhikrStyle.CARD to R.string.settings_periodic_dhikr_style_card,
        PeriodicDhikrStyle.TEXT_ONLY to R.string.settings_periodic_dhikr_style_text,
        PeriodicDhikrStyle.FULL_NOTIF to R.string.settings_periodic_dhikr_style_full
    )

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
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = stringResource(R.string.settings_periodic_dhikr_style),
                style = MaterialTheme.typography.titleLarge,
                color = colors.primaryAccent
            )
            options.forEach { (style, labelRes) ->
                val isSelected = style == selectedStyle
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            if (isSelected) colors.primaryAccent.copy(alpha = 0.14f)
                            else colors.card.copy(alpha = 0.45f)
                        )
                        .clickable {
                            onSelect(style)
                            onDismiss()
                        }
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                        .testTag("periodic_dhikr_style_${style.name.lowercase()}"),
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
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = stringResource(labelRes),
                        style = MaterialTheme.typography.bodyLarge,
                        color = if (isSelected) colors.primaryAccent else MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

private fun formatHourSimple(hour: Int): String {
    val h12 = when {
        hour == 0 -> 12
        hour > 12 -> hour - 12
        else -> hour
    }
    val suffix = if (hour < 12) "AM" else "PM"
    return "$h12:00 $suffix"
}
