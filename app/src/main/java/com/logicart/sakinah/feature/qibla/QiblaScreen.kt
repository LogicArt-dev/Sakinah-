package com.logicart.sakinah.feature.qibla

import android.hardware.SensorManager
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.CompassCalibration
import androidx.compose.material.icons.outlined.EditLocationAlt
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.ScreenRotation
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.logicart.sakinah.R
import com.logicart.sakinah.core.design.SakinahGold
import com.logicart.sakinah.core.design.SakinahThemeExt
import com.logicart.sakinah.core.qibla.DevicePosture
import com.logicart.sakinah.core.qibla.QiblaCalculator
import com.logicart.sakinah.core.ui.isArabicLocale
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

private enum class QiblaDisplayMode { COMPASS, BEARING }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QiblaScreen(
    onBack: () -> Unit,
    onOpenSettings: () -> Unit,
    viewModel: QiblaViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val colors = SakinahThemeExt.colors

    var displayMode by remember { mutableStateOf(QiblaDisplayMode.COMPASS) }
    var showManualDialog by remember { mutableStateOf(false) }
    var showCalibrationDialog by remember { mutableStateOf(false) }

    val isArabic = isArabicLocale()
    val needsCalibration = state.calibrationNeeded

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = colors.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.qibla_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("qibla_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = stringResource(R.string.back),
                            tint = MaterialTheme.colorScheme.onBackground
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = { showManualDialog = true },
                        modifier = Modifier.testTag("qibla_manual_icon_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.EditLocationAlt,
                            contentDescription = stringResource(R.string.qibla_manual_mode),
                            tint = MaterialTheme.colorScheme.onBackground
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = colors.background,
                    titleContentColor = MaterialTheme.colorScheme.onBackground
                )
            )
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Compass vs Offline Bearing View toggle
                SingleChoiceSegmentedButtonRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("qibla_mode_segmented")
                ) {
                    SegmentedButton(
                        selected = displayMode == QiblaDisplayMode.COMPASS,
                        onClick = { displayMode = QiblaDisplayMode.COMPASS },
                        shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                        modifier = Modifier.testTag("qibla_mode_compass")
                    ) {
                        Text(
                            text = stringResource(R.string.qibla_view_compass),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    SegmentedButton(
                        selected = displayMode == QiblaDisplayMode.BEARING,
                        onClick = { displayMode = QiblaDisplayMode.BEARING },
                        shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                        modifier = Modifier.testTag("qibla_mode_bearing")
                    ) {
                        Text(
                            text = stringResource(R.string.qibla_view_bearing),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // No compass sensor banner
                if (!state.hasCompass) {
                    NoCompassCard(onOpenManual = { showManualDialog = true })
                    Spacer(modifier = Modifier.height(16.dp))
                } else if (needsCalibration) {
                    CalibrationBannerCard(
                        onRecalibrate = {
                            viewModel.resetCompassFilter()
                            showCalibrationDialog = true
                        }
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                }

                // Location missing prompt
                if (state.userLat == null || state.userLng == null) {
                    LocationNotSetCard(
                        onOpenSettings = onOpenSettings,
                        onOpenManual = { showManualDialog = true }
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                }

                // Hero compass / bearing canvas
                val compassCd = state.qiblaBearing?.let { bearing ->
                    stringResource(
                        R.string.qibla_bearing_label,
                        String.format(Locale.US, "%.1f", bearing)
                    )
                } ?: stringResource(R.string.qibla_title)

                if (displayMode == QiblaDisplayMode.COMPASS) {
                    QiblaCompassCanvas(
                        qiblaBearing = state.qiblaBearing,
                        deviceAzimuth = state.trueAzimuth,
                        accuracy = state.accuracy,
                        contentDescriptionText = compassCd,
                        modifier = Modifier.testTag("qibla_compass_canvas")
                    )
                } else {
                    QiblaBearingMapCanvas(
                        qiblaBearing = state.qiblaBearing,
                        contentDescriptionText = compassCd,
                        modifier = Modifier.testTag("qibla_bearing_canvas")
                    )
                }

                // Heading degrees display (True North + Cardinal)
                val normalizedTrue = ((state.trueAzimuth.roundToInt() % 360) + 360) % 360
                val headingText = String.format(Locale.US, "%03d", normalizedTrue)
                val cardinal = QiblaCalculator.bearingToCardinal(state.trueAzimuth, isArabic = isArabic)
                Text(
                    text = "${stringResource(R.string.qibla_degrees_format, headingText)} · $cardinal",
                    fontSize = 24.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Medium,
                    color = colors.muted,
                    modifier = Modifier.testTag("qibla_heading_degrees")
                )

                Spacer(modifier = Modifier.height(12.dp))

                // Direction status + rotation guidance
                if (state.qiblaBearing != null) {
                    DirectionStatusSection(angularDiff = state.angularDiff)
                    Spacer(modifier = Modifier.height(20.dp))
                }

                // Location, True North Declination, Posture & Bearing info card
                QiblaInfoCard(
                    state = state,
                    onResetToSaved = { viewModel.setManualMode(false) },
                    onChangeLocation = onOpenSettings
                )

                Spacer(modifier = Modifier.height(24.dp))

                // Action buttons row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = { showManualDialog = true },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("qibla_manual_mode_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.EditLocationAlt,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(text = stringResource(R.string.qibla_manual_mode))
                    }

                    TextButton(
                        onClick = {
                            viewModel.resetCompassFilter()
                            showCalibrationDialog = true
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("qibla_recalibrate_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CompassCalibration,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(text = stringResource(R.string.qibla_recalibrate))
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    if (showManualDialog) {
        ManualLocationDialog(
            initialLat = state.userLat,
            initialLng = state.userLng,
            onDismiss = { showManualDialog = false },
            onConfirm = { lat, lng ->
                viewModel.setManualCoordinates(lat, lng)
                showManualDialog = false
            }
        )
    }

    if (showCalibrationDialog) {
        CalibrationHintDialog(onDismiss = { showCalibrationDialog = false })
    }
}

@Composable
private fun DirectionStatusSection(angularDiff: Double) {
    val colors = SakinahThemeExt.colors
    val absDiff = abs(angularDiff)
    val (statusText, statusColor) = when {
        absDiff <= 5.0 -> stringResource(R.string.qibla_facing) to colors.success
        absDiff < 20.0 -> stringResource(R.string.qibla_almost) to MaterialTheme.colorScheme.primary
        angularDiff > 0.0 -> stringResource(R.string.qibla_turn_right, absDiff.roundToInt()) to colors.muted
        else -> stringResource(R.string.qibla_turn_left, absDiff.roundToInt()) to colors.muted
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.testTag("qibla_direction_status")
    ) {
        Text(
            text = statusText,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold,
            color = statusColor,
            textAlign = TextAlign.Center
        )
        if (absDiff > 5.0) {
            Spacer(modifier = Modifier.height(4.dp))
            val arrow = if (angularDiff > 0) "↻" else "↺"
            Text(
                text = "$arrow ${absDiff.roundToInt()}°",
                style = MaterialTheme.typography.bodyLarge,
                fontFamily = FontFamily.Monospace,
                color = statusColor
            )
        }
    }
}

@Composable
private fun QiblaInfoCard(
    state: QiblaViewModel.UiState,
    onResetToSaved: () -> Unit,
    onChangeLocation: () -> Unit
) {
    val colors = SakinahThemeExt.colors
    val locationDisplay = when {
        state.manualMode -> stringResource(R.string.qibla_manual_mode)
        state.locationName.isNotBlank() -> state.locationName
        else -> stringResource(R.string.settings_location_not_set)
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("qibla_info_card"),
        colors = CardDefaults.cardColors(containerColor = colors.surfaceVariant),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Outlined.LocationOn,
                    contentDescription = stringResource(R.string.qibla_location_label),
                    tint = colors.muted,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = locationDisplay,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.muted,
                    modifier = Modifier.weight(1f)
                )
                if (state.manualMode && state.hasSavedLocation) {
                    TextButton(
                        onClick = onResetToSaved,
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text(text = stringResource(R.string.qibla_use_saved_location))
                    }
                } else {
                    TextButton(
                        onClick = onChangeLocation,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("qibla_change_location_button")
                    ) {
                        Text(text = stringResource(R.string.onboarding_change_location))
                    }
                }
            }

            if (state.userLat != null && state.userLng != null) {
                val latStr = String.format(Locale.US, "%.4f", state.userLat)
                val lngStr = String.format(Locale.US, "%.4f", state.userLng)
                Text(
                    text = stringResource(R.string.qibla_coordinates, latStr, lngStr),
                    style = MaterialTheme.typography.bodySmall,
                    fontFamily = FontFamily.Monospace,
                    color = colors.muted
                )
            }

            if (state.qiblaBearing != null) {
                val bearingStr = String.format(Locale.US, "%.1f", state.qiblaBearing)
                val margin = accuracyMarginDegrees(state.accuracy).toInt()
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Outlined.Explore,
                            contentDescription = null,
                            tint = SakinahGold,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.qibla_bearing_label, bearingStr),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Text(
                        text = "±$margin°",
                        style = MaterialTheme.typography.labelMedium,
                        fontFamily = FontFamily.Monospace,
                        color = colors.muted
                    )
                }

                val declSign = if (state.declination >= 0) "+" else ""
                val declText = "$declSign${String.format(Locale.US, "%.1f", state.declination)}°"
                val postureText = stringResource(
                    if (state.posture == DevicePosture.UPRIGHT) R.string.qibla_posture_upright
                    else R.string.qibla_posture_flat
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.qibla_declination_format, declText),
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = FontFamily.Monospace,
                        color = colors.muted
                    )
                    Text(
                        text = postureText,
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.muted
                    )
                }
            }
        }
    }
}

@Composable
private fun CalibrationBannerCard(onRecalibrate: () -> Unit) {
    val colors = SakinahThemeExt.colors
    val infiniteTransition = rememberInfiniteTransition(label = "calibration_rotate")
    val angle by infiniteTransition.animateFloat(
        initialValue = -18f,
        targetValue = 18f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "calibration_icon_angle"
    )

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("qibla_calibration_prompt"),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
        ),
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Outlined.ScreenRotation,
                contentDescription = stringResource(R.string.qibla_calibration_title),
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .size(28.dp)
                    .rotate(angle)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.qibla_calibration_title),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = stringResource(R.string.qibla_calibration_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.muted
                )
            }
            TextButton(
                onClick = onRecalibrate,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text(text = stringResource(R.string.qibla_recalibrate))
            }
        }
    }
}

@Composable
private fun NoCompassCard(onOpenManual: () -> Unit) {
    val colors = SakinahThemeExt.colors
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("qibla_no_compass_card"),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.error.copy(alpha = 0.12f)
        ),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Outlined.WarningAmber,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.qibla_no_compass),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = stringResource(R.string.qibla_no_compass_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.muted
                    )
                }
            }
            TextButton(
                onClick = onOpenManual,
                modifier = Modifier
                    .align(Alignment.End)
                    .heightIn(min = 48.dp)
            ) {
                Text(text = stringResource(R.string.qibla_manual_mode))
            }
        }
    }
}

@Composable
private fun LocationNotSetCard(
    onOpenSettings: () -> Unit,
    onOpenManual: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("qibla_location_missing_card"),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = stringResource(R.string.settings_location_not_set),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Button(
                    onClick = onOpenSettings,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("qibla_open_settings_button")
                ) {
                    Text(text = stringResource(R.string.onboarding_open_settings))
                }
                OutlinedButton(
                    onClick = onOpenManual,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text(text = stringResource(R.string.qibla_manual_mode))
                }
            }
        }
    }
}

@Composable
private fun ManualLocationDialog(
    initialLat: Double?,
    initialLng: Double?,
    onDismiss: () -> Unit,
    onConfirm: (Double, Double) -> Unit
) {
    var latInput by remember {
        mutableStateOf(initialLat?.let { String.format(Locale.US, "%.4f", it) }.orEmpty())
    }
    var lngInput by remember {
        mutableStateOf(initialLng?.let { String.format(Locale.US, "%.4f", it) }.orEmpty())
    }
    var isError by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = stringResource(R.string.qibla_manual_dialog_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = latInput,
                    onValueChange = {
                        latInput = it
                        isError = false
                    },
                    label = { Text(text = stringResource(R.string.qibla_manual_lat)) },
                    singleLine = true,
                    isError = isError,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("qibla_manual_lat_input")
                )
                OutlinedTextField(
                    value = lngInput,
                    onValueChange = {
                        lngInput = it
                        isError = false
                    },
                    label = { Text(text = stringResource(R.string.qibla_manual_lng)) },
                    singleLine = true,
                    isError = isError,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    supportingText = if (isError) {
                        { Text(text = stringResource(R.string.qibla_manual_invalid)) }
                    } else {
                        null
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("qibla_manual_lng_input")
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val lat = latInput.trim().replace(',', '.').toDoubleOrNull()
                    val lng = lngInput.trim().replace(',', '.').toDoubleOrNull()
                    if (lat != null && lng != null && lat in -90.0..90.0 && lng in -180.0..180.0) {
                        onConfirm(lat, lng)
                    } else {
                        isError = true
                    }
                },
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("qibla_manual_confirm_button")
            ) {
                Text(text = stringResource(R.string.dialog_ok))
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text(text = stringResource(R.string.dialog_cancel))
            }
        }
    )
}

@Composable
private fun CalibrationHintDialog(onDismiss: () -> Unit) {
    val infiniteTransition = rememberInfiniteTransition(label = "calibration_dialog_anim")
    val angle by infiniteTransition.animateFloat(
        initialValue = -25f,
        targetValue = 25f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 800, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "calibration_dialog_icon_angle"
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Outlined.ScreenRotation,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .size(40.dp)
                    .rotate(angle)
            )
        },
        title = { Text(text = stringResource(R.string.qibla_calibration_title)) },
        text = {
            Text(
                text = stringResource(R.string.qibla_calibration_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text(text = stringResource(R.string.dialog_ok))
            }
        }
    )
}
