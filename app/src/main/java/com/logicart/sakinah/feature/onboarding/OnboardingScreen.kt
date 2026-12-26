package com.logicart.sakinah.feature.onboarding

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.logicart.sakinah.R
import com.logicart.sakinah.core.design.SakinahThemeExt
import com.logicart.sakinah.core.location.LocationPermissionState
import com.logicart.sakinah.core.ui.CityPickerSheet
import com.logicart.sakinah.core.ui.ManualLocationDialog
import com.logicart.sakinah.core.ui.MethodPickerBottomSheet
import com.logicart.sakinah.core.ui.isArabicLocale
import java.util.Locale

@Composable
fun OnboardingScreen(
    onOnboardingComplete: () -> Unit,
    viewModel: OnboardingViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val colors = SakinahThemeExt.colors
    val context = LocalContext.current

    var showCityPicker by remember { mutableStateOf(false) }
    var showManualDialog by remember { mutableStateOf(false) }
    var customLocationPrefill by remember { mutableStateOf<String?>(null) }
    var showMethodSheet by remember { mutableStateOf(false) }
    val isArabic = isArabicLocale()

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        val granted = result[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            result[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        val activity = context.findActivity()
        val shouldShowRationale = activity != null && (
            ActivityCompat.shouldShowRequestPermissionRationale(
                activity,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) || ActivityCompat.shouldShowRequestPermissionRationale(
                activity,
                Manifest.permission.ACCESS_COARSE_LOCATION
            )
        )
        viewModel.onPermissionResult(granted = granted, shouldShowRationale = shouldShowRationale)
    }

    val hasLocation = state.latitude != null && state.longitude != null

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .safeDrawingPadding()
    ) {
        val availableHeight = maxHeight
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = availableHeight)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp)
                    .heightIn(min = (availableHeight - 48.dp).coerceAtLeast(0.dp)),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Spacer(modifier = Modifier.height(32.dp))

                // Logo / Branding area
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.displayLarge,
                    color = colors.primaryAccent,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.onboarding_welcome),
                    style = MaterialTheme.typography.bodyLarge,
                    color = colors.muted,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(36.dp))

                // Location Card
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("onboarding_location_card"),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = colors.card),
                    border = BorderStroke(1.dp, colors.outline)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.LocationOn,
                                contentDescription = stringResource(R.string.onboarding_location_title),
                                tint = colors.primaryAccent,
                                modifier = Modifier.size(24.dp)
                            )
                            Text(
                                text = stringResource(R.string.onboarding_location_title),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                        }

                        if (state.isFetchingLocation) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    strokeWidth = 2.dp,
                                    color = colors.primaryAccent
                                )
                                Text(
                                    text = stringResource(R.string.onboarding_location_fetching),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.muted
                                )
                            }
                        } else if (hasLocation) {
                            val latStr = String.format(Locale.US, "%.4f", state.latitude)
                            val lngStr = String.format(Locale.US, "%.4f", state.longitude)
                            Text(
                                text = "📍 ${state.locationName}  ($latStr, $lngStr)",
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onBackground,
                                modifier = Modifier.testTag("onboarding_location_value")
                            )
                            if (state.isApproximateOnly) {
                                TextButton(
                                    onClick = {
                                        permissionLauncher.launch(
                                            arrayOf(
                                                Manifest.permission.ACCESS_FINE_LOCATION,
                                                Manifest.permission.ACCESS_COARSE_LOCATION
                                            )
                                        )
                                    },
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("onboarding_precise_hint_button")
                                ) {
                                    Text(
                                        text = stringResource(R.string.location_approximate_hint),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.tertiaryAccent
                                    )
                                }
                            }
                            TextButton(
                                onClick = { showCityPicker = true },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("onboarding_change_location_button")
                            ) {
                                Text(stringResource(R.string.onboarding_change_location))
                            }
                        } else {
                            when (state.permissionState) {
                                LocationPermissionState.NOT_REQUESTED,
                                LocationPermissionState.DENIED_ONCE -> {
                                    Text(
                                        text = stringResource(R.string.onboarding_location_message),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = colors.muted
                                    )
                                    Button(
                                        onClick = {
                                            permissionLauncher.launch(
                                                arrayOf(
                                                    Manifest.permission.ACCESS_FINE_LOCATION,
                                                    Manifest.permission.ACCESS_COARSE_LOCATION
                                                )
                                            )
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                            .testTag("onboarding_allow_location_button"),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = MaterialTheme.colorScheme.primary,
                                            contentColor = MaterialTheme.colorScheme.onPrimary
                                        )
                                    ) {
                                        Text(stringResource(R.string.onboarding_allow_location))
                                    }
                                }
                                LocationPermissionState.GRANTED -> {
                                    Button(
                                        onClick = { viewModel.fetchDeviceLocation() },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                            .testTag("onboarding_retry_location_button"),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = MaterialTheme.colorScheme.primary,
                                            contentColor = MaterialTheme.colorScheme.onPrimary
                                        )
                                    ) {
                                        Text(stringResource(R.string.onboarding_allow_location))
                                    }
                                }
                                LocationPermissionState.DENIED_PERMANENTLY -> {
                                    Text(
                                        text = stringResource(R.string.onboarding_permission_denied_permanent),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.error
                                    )
                                    OutlinedButton(
                                        onClick = { context.openAppSettings() },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                            .testTag("onboarding_open_settings_button"),
                                        border = BorderStroke(1.dp, colors.primaryAccent)
                                    ) {
                                        Text(stringResource(R.string.onboarding_open_settings))
                                    }
                                }
                            }
                        }

                        state.errorMessageRes?.let { msgRes ->
                            Text(
                                text = stringResource(msgRes),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }

                        TextButton(
                            onClick = { showCityPicker = true },
                            modifier = Modifier
                                .align(Alignment.CenterHorizontally)
                                .heightIn(min = 48.dp)
                                .testTag("onboarding_manual_location_button")
                        ) {
                            Text(stringResource(R.string.onboarding_manual_location))
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                // Calculation Method Selector
                Text(
                    text = stringResource(R.string.onboarding_method_label),
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.muted,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp)
                )
                OutlinedCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .clickable { showMethodSheet = true }
                        .testTag("onboarding_method_card"),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, colors.outline),
                    colors = CardDefaults.outlinedCardColors(containerColor = colors.card)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(state.selectedMethod.displayNameRes),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                            contentDescription = null,
                            tint = colors.muted
                        )
                    }
                }

                Spacer(modifier = Modifier.weight(1f, fill = true))
                Spacer(modifier = Modifier.height(24.dp))

                // Start CTA
                Button(
                    onClick = { viewModel.complete(onOnboardingComplete) },
                    enabled = hasLocation,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .testTag("onboarding_start_button"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                ) {
                    Text(
                        text = stringResource(R.string.onboarding_start),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }

    if (showCityPicker) {
        CityPickerSheet(
            onDismiss = { showCityPicker = false },
            onCitySelected = { city ->
                viewModel.setCityLocation(city, isArabic = isArabic)
                showCityPicker = false
            },
            onAdvancedManualEntry = {
                customLocationPrefill = null
                showCityPicker = false
                showManualDialog = true
            },
            onAddCustomLocation = { prefill ->
                customLocationPrefill = prefill.ifBlank { null }
                showCityPicker = false
                showManualDialog = true
            }
        )
    }

    if (showManualDialog) {
        ManualLocationDialog(
            initialName = customLocationPrefill ?: state.locationName.orEmpty(),
            initialLat = state.latitude,
            initialLng = state.longitude,
            onDismiss = {
                showManualDialog = false
                customLocationPrefill = null
            },
            onConfirm = { lat, lng, name ->
                viewModel.setManualLocation(lat, lng, name)
                showManualDialog = false
                customLocationPrefill = null
            }
        )
    }

    if (showMethodSheet) {
        MethodPickerBottomSheet(
            selected = state.selectedMethod,
            onSelect = { viewModel.setMethod(it) },
            onDismiss = { showMethodSheet = false }
        )
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

private fun Context.openAppSettings() {
    val intent = Intent(
        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
        Uri.fromParts("package", packageName, null)
    ).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    startActivity(intent)
}
