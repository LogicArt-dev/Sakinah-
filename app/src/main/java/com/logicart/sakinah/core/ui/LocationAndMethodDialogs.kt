package com.logicart.sakinah.core.ui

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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.logicart.sakinah.R
import com.logicart.sakinah.core.design.SakinahThemeExt
import com.logicart.sakinah.core.prayer.PrayerMethod
import java.util.Locale

@Composable
fun ManualLocationDialog(
    initialName: String,
    initialLat: Double?,
    initialLng: Double?,
    onDismiss: () -> Unit,
    onConfirm: (lat: Double, lng: Double, name: String) -> Unit
) {
    var name by remember(initialName) { mutableStateOf(initialName) }
    var latText by remember(initialLat) {
        mutableStateOf(initialLat?.let { String.format(Locale.US, "%.4f", it) }.orEmpty())
    }
    var lngText by remember(initialLng) {
        mutableStateOf(initialLng?.let { String.format(Locale.US, "%.4f", it) }.orEmpty())
    }

    val parsedLat = latText.trim().replace(',', '.').toDoubleOrNull()
    val parsedLng = lngText.trim().replace(',', '.').toDoubleOrNull()
    val isValidLat = parsedLat != null && parsedLat in -90.0..90.0
    val isValidLng = parsedLng != null && parsedLng in -180.0..180.0
    val canConfirm = isValidLat && isValidLng

    val defaultCustomName = stringResource(R.string.location_custom_default)
    val colors = SakinahThemeExt.colors

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surface,
        titleContentColor = MaterialTheme.colorScheme.onSurface,
        title = {
            Text(
                text = stringResource(R.string.dialog_manual_location_title),
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(stringResource(R.string.dialog_location_name)) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("manual_location_name_input")
                )
                OutlinedTextField(
                    value = latText,
                    onValueChange = { latText = it },
                    label = { Text(stringResource(R.string.dialog_latitude)) },
                    isError = latText.isNotBlank() && !isValidLat,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("manual_location_lat_input")
                )
                OutlinedTextField(
                    value = lngText,
                    onValueChange = { lngText = it },
                    label = { Text(stringResource(R.string.dialog_longitude)) },
                    isError = lngText.isNotBlank() && !isValidLng,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("manual_location_lng_input")
                )
                if ((latText.isNotBlank() && !isValidLat) || (lngText.isNotBlank() && !isValidLng)) {
                    Text(
                        text = stringResource(R.string.dialog_coordinates_invalid),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val lat = parsedLat ?: return@TextButton
                    val lng = parsedLng ?: return@TextButton
                    val finalName = name.trim().ifEmpty { defaultCustomName }
                    onConfirm(lat, lng, finalName)
                },
                enabled = canConfirm,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("manual_location_ok_button")
            ) {
                Text(stringResource(R.string.dialog_ok))
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("manual_location_cancel_button")
            ) {
                Text(stringResource(R.string.dialog_cancel))
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MethodPickerBottomSheet(
    selected: PrayerMethod,
    onSelect: (PrayerMethod) -> Unit,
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
                text = stringResource(R.string.settings_method),
                style = MaterialTheme.typography.titleLarge,
                color = colors.primaryAccent,
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp)
            )
            Spacer(modifier = Modifier.height(8.dp))
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("method_picker_list")
            ) {
                items(PrayerMethod.entries) { method ->
                    val isSelected = method == selected
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .clickable {
                                onSelect(method)
                                onDismiss()
                            }
                            .padding(horizontal = 20.dp, vertical = 8.dp)
                            .testTag("method_option_${method.name}"),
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
                            text = stringResource(method.displayNameRes),
                            style = MaterialTheme.typography.bodyLarge,
                            color = if (isSelected) {
                                colors.primaryAccent
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            }
                        )
                    }
                }
            }
        }
    }
}
