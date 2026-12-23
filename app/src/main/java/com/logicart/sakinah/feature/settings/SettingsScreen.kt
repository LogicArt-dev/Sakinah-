package com.logicart.sakinah.feature.settings

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.outlined.AccessTime
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.AlarmOn
import androidx.compose.material.icons.outlined.DoNotDisturbOn
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.PrivacyTip
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Spa
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.logicart.sakinah.R
import com.logicart.sakinah.core.data.prefs.UserLocation
import com.logicart.sakinah.core.design.LogicBlack
import com.logicart.sakinah.core.design.SakinahThemeExt
import com.logicart.sakinah.core.design.ThemeMode
import com.logicart.sakinah.core.notifications.ExactAlarmHelper
import com.logicart.sakinah.core.notifications.FocusModeHelper
import com.logicart.sakinah.core.security.BiometricAuthManager
import com.logicart.sakinah.core.ui.ManualLocationDialog
import com.logicart.sakinah.core.ui.MethodPickerBottomSheet
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
    val method by viewModel.calculationMethod.collectAsStateWithLifecycle()
    val madhab by viewModel.asrMadhab.collectAsStateWithLifecycle()
    val language by viewModel.language.collectAsStateWithLifecycle()
    val userLocation by viewModel.userLocation.collectAsStateWithLifecycle()
    val biometricEnabled by viewModel.biometricEnabled.collectAsStateWithLifecycle()
    val notificationsEnabled by viewModel.notificationsEnabled.collectAsStateWithLifecycle()
    val preAdhanEnabled by viewModel.preAdhanEnabled.collectAsStateWithLifecycle()
    val preAdhanMinutes by viewModel.preAdhanMinutes.collectAsStateWithLifecycle()
    val adhanAudioEnabled by viewModel.adhanAudioEnabled.collectAsStateWithLifecycle()
    val adhanVolume by viewModel.adhanVolume.collectAsStateWithLifecycle()
    val focusModeEnabled by viewModel.focusModeEnabled.collectAsStateWithLifecycle()
    val focusModeDurationMinutes by viewModel.focusModeDurationMinutes.collectAsStateWithLifecycle()
    val dailyDhikrEnabled by viewModel.dailyDhikrEnabled.collectAsStateWithLifecycle()
    val dailyDhikrHour by viewModel.dailyDhikrHour.collectAsStateWithLifecycle()
    val dailyDhikrMinute by viewModel.dailyDhikrMinute.collectAsStateWithLifecycle()

    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val coroutineScope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val shareText = stringResource(R.string.share_app_text)
    val shareSubject = stringResource(R.string.share_app_subject)
    val permissionDeniedMsg = stringResource(R.string.settings_notifications_permission_denied)
    val focusTestSnackbarMsg = stringResource(R.string.settings_focus_mode_test_snackbar)
    val dhikrTestSnackbarMsg = stringResource(R.string.settings_daily_dhikr_test_snackbar)

    var showMethodSheet by remember { mutableStateOf(false) }
    var showMadhabSheet by remember { mutableStateOf(false) }
    var showLocationDialog by remember { mutableStateOf(false) }
    var showLanguageSheet by remember { mutableStateOf(false) }
    var showPreAdhanSheet by remember { mutableStateOf(false) }
    var showVolumeSheet by remember { mutableStateOf(false) }
    var showFocusPermissionDialog by remember { mutableStateOf(false) }
    var showFocusDurationSheet by remember { mutableStateOf(false) }
    var showDhikrTimeDialog by remember { mutableStateOf(false) }
    var showAboutDialog by remember { mutableStateOf(false) }
    var showPrivacyDialog by remember { mutableStateOf(false) }
    var biometricDialogMessageRes by remember { mutableStateOf<Int?>(null) }

    var canScheduleExact by remember {
        mutableStateOf(ExactAlarmHelper.canScheduleExact(context))
    }

    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                canScheduleExact = ExactAlarmHelper.canScheduleExact(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            viewModel.setNotificationsEnabled(true)
            canScheduleExact = ExactAlarmHelper.canScheduleExact(context)
        } else {
            viewModel.setNotificationsEnabled(false)
            coroutineScope.launch {
                snackbarHostState.showSnackbar(permissionDeniedMsg)
            }
        }
    }

    val dailyDhikrPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            viewModel.setDailyDhikrEnabled(true)
        } else {
            viewModel.setDailyDhikrEnabled(false)
            coroutineScope.launch {
                snackbarHostState.showSnackbar(permissionDeniedMsg)
            }
        }
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 640.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 24.dp, bottom = 80.dp)
        ) {
            item {
                Text(
                    text = stringResource(R.string.settings_title),
                    style = MaterialTheme.typography.headlineMedium,
                    color = SakinahThemeExt.colors.primaryAccent,
                    modifier = Modifier.padding(horizontal = 12.dp)
                )
                Spacer(modifier = Modifier.height(16.dp))
            }

            // ═══ SECTION 1: PRAYER ═══
            item { SettingsSectionHeader(stringResource(R.string.settings_section_prayer)) }
            item {
                SettingsItemRow(
                    icon = Icons.Outlined.Schedule,
                    title = stringResource(R.string.settings_method),
                    trailingText = stringResource(method.displayNameRes),
                    showChevron = true,
                    testTag = "settings_method_item",
                    onClick = { showMethodSheet = true }
                )
            }
            item {
                SettingsItemRow(
                    icon = Icons.Outlined.AccessTime,
                    title = stringResource(R.string.settings_madhab),
                    trailingText = stringResource(madhab.displayNameRes),
                    showChevron = true,
                    testTag = "settings_madhab_item",
                    onClick = { showMadhabSheet = true }
                )
            }
            item {
                SettingsItemRow(
                    icon = Icons.Outlined.LocationOn,
                    title = stringResource(R.string.settings_location),
                    trailingText = userLocation?.name
                        ?: stringResource(R.string.settings_location_not_set),
                    showChevron = true,
                    testTag = "settings_location_item",
                    onClick = { showLocationDialog = true }
                )
            }

            // ═══ SECTION 2: APPEARANCE ═══
            item { SettingsSectionHeader(stringResource(R.string.settings_section_appearance)) }
            item {
                ThemeModeRow(
                    selected = themeMode,
                    onSelect = { viewModel.setThemeMode(it) }
                )
            }
            item {
                val langLabel = when (language) {
                    "AR" -> stringResource(R.string.settings_language_arabic)
                    "EN" -> stringResource(R.string.settings_language_english)
                    else -> stringResource(R.string.settings_language_system)
                }
                SettingsItemRow(
                    icon = Icons.Outlined.Language,
                    title = stringResource(R.string.settings_language),
                    trailingText = langLabel,
                    showChevron = true,
                    testTag = "settings_language_item",
                    onClick = { showLanguageSheet = true }
                )
            }

            // ═══ SECTION 3: AUDIO ═══
            item { SettingsSectionHeader(stringResource(R.string.settings_section_audio)) }
            item {
                SettingsSwitchRow(
                    icon = Icons.Outlined.MusicNote,
                    title = stringResource(R.string.settings_adhan_audio_toggle),
                    subtitle = stringResource(R.string.settings_adhan_audio_subtitle),
                    checked = adhanAudioEnabled,
                    enabled = true,
                    showComingSoonBadge = false,
                    testTag = "settings_adhan_sound_item",
                    switchTestTag = "settings_adhan_sound_switch",
                    onCheckedChange = { viewModel.setAdhanAudioEnabled(it) }
                )
            }
            item {
                SettingsItemRow(
                    icon = Icons.Outlined.PlayArrow,
                    title = stringResource(R.string.settings_adhan_test),
                    showChevron = true,
                    enabled = true,
                    testTag = "settings_adhan_test_item",
                    onClick = { viewModel.testAdhanSound(context) }
                )
            }
            item {
                val volumePercent = (adhanVolume * 100f).roundToInt()
                SettingsItemRow(
                    icon = Icons.AutoMirrored.Outlined.VolumeUp,
                    title = stringResource(R.string.settings_volume),
                    trailingText = stringResource(
                        R.string.settings_adhan_volume_value,
                        volumePercent
                    ),
                    showChevron = true,
                    enabled = true,
                    testTag = "settings_volume_item",
                    onClick = { showVolumeSheet = true }
                )
            }

            // ═══ SECTION 4: SECURITY ═══
            item { SettingsSectionHeader(stringResource(R.string.settings_section_security)) }
            item {
                SettingsSwitchRow(
                    icon = Icons.Outlined.Lock,
                    title = stringResource(R.string.settings_app_lock),
                    checked = biometricEnabled,
                    enabled = true,
                    showComingSoonBadge = false,
                    testTag = "settings_app_lock_item",
                    switchTestTag = "settings_app_lock_switch",
                    onCheckedChange = { wantEnabled ->
                        if (!wantEnabled) {
                            viewModel.setBiometricEnabled(false)
                        } else {
                            when (viewModel.checkBiometricAvailability()) {
                                BiometricAuthManager.Availability.AVAILABLE -> {
                                    viewModel.setBiometricEnabled(true)
                                }
                                BiometricAuthManager.Availability.NONE_ENROLLED -> {
                                    biometricDialogMessageRes = R.string.settings_biometric_not_enrolled
                                }
                                BiometricAuthManager.Availability.NO_HARDWARE,
                                BiometricAuthManager.Availability.UNAVAILABLE -> {
                                    biometricDialogMessageRes = R.string.settings_biometric_no_hardware
                                }
                            }
                        }
                    }
                )
            }

            // ═══ SECTION 5: NOTIFICATIONS ═══
            item { SettingsSectionHeader(stringResource(R.string.settings_section_notifications)) }
            item {
                SettingsSwitchRow(
                    icon = Icons.Outlined.Notifications,
                    title = stringResource(R.string.settings_enable_notifications),
                    checked = notificationsEnabled,
                    enabled = true,
                    showComingSoonBadge = false,
                    testTag = "settings_notifications_item",
                    switchTestTag = "settings_notifications_switch",
                    onCheckedChange = { wantEnabled ->
                        if (!wantEnabled) {
                            viewModel.setNotificationsEnabled(false)
                        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            val granted = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.POST_NOTIFICATIONS
                            ) == PackageManager.PERMISSION_GRANTED
                            if (granted) {
                                viewModel.setNotificationsEnabled(true)
                                canScheduleExact = ExactAlarmHelper.canScheduleExact(context)
                            } else {
                                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                        } else {
                            viewModel.setNotificationsEnabled(true)
                            canScheduleExact = ExactAlarmHelper.canScheduleExact(context)
                        }
                    }
                )
            }
            item {
                SettingsSwitchRow(
                    icon = Icons.Outlined.NotificationsActive,
                    title = stringResource(R.string.settings_pre_adhan),
                    checked = preAdhanEnabled,
                    enabled = notificationsEnabled,
                    showComingSoonBadge = false,
                    testTag = "settings_pre_adhan_item",
                    switchTestTag = "settings_pre_adhan_switch",
                    onCheckedChange = { viewModel.setPreAdhanEnabled(it) }
                )
            }
            if (notificationsEnabled && preAdhanEnabled) {
                item {
                    SettingsItemRow(
                        icon = Icons.Outlined.Alarm,
                        title = stringResource(R.string.settings_pre_adhan_minutes),
                        trailingText = stringResource(
                            R.string.settings_pre_adhan_minutes_value,
                            preAdhanMinutes
                        ),
                        showChevron = true,
                        testTag = "settings_pre_adhan_minutes_item",
                        onClick = { showPreAdhanSheet = true }
                    )
                }
            }
            if (notificationsEnabled && !canScheduleExact) {
                item {
                    SettingsItemRow(
                        icon = Icons.Outlined.AlarmOn,
                        title = stringResource(R.string.settings_exact_alarm_title),
                        subtitle = stringResource(R.string.settings_exact_alarm_notice),
                        showChevron = true,
                        testTag = "settings_exact_alarm_item",
                        onClick = { ExactAlarmHelper.openExactAlarmSettings(context) }
                    )
                }
            }

            // Item A: Focus Mode
            item {
                SettingsSwitchRow(
                    icon = Icons.Outlined.DoNotDisturbOn,
                    title = stringResource(R.string.settings_focus_mode),
                    subtitle = stringResource(R.string.settings_focus_mode_subtitle),
                    checked = focusModeEnabled,
                    enabled = true,
                    showComingSoonBadge = false,
                    testTag = "settings_focus_mode_item",
                    switchTestTag = "settings_focus_mode_switch",
                    onCheckedChange = { wantEnabled ->
                        if (!wantEnabled) {
                            viewModel.setFocusModeEnabled(false)
                        } else if (!FocusModeHelper.hasPermission(context)) {
                            showFocusPermissionDialog = true
                        } else {
                            viewModel.setFocusModeEnabled(true)
                        }
                    }
                )
            }
            // Item B: Focus Mode Duration
            if (focusModeEnabled) {
                item {
                    SettingsItemRow(
                        icon = Icons.Outlined.Timer,
                        title = stringResource(R.string.settings_focus_mode_duration),
                        trailingText = stringResource(
                            R.string.settings_focus_mode_duration_value,
                            focusModeDurationMinutes
                        ),
                        showChevron = true,
                        testTag = "settings_focus_mode_duration_item",
                        onClick = { showFocusDurationSheet = true }
                    )
                }
            }
            // Item C: Test Focus Mode
            item {
                SettingsItemRow(
                    icon = Icons.Outlined.PlayArrow,
                    title = stringResource(R.string.settings_focus_mode_test),
                    subtitle = stringResource(R.string.settings_focus_mode_test_subtitle),
                    showChevron = true,
                    testTag = "settings_focus_mode_test_item",
                    onClick = {
                        if (!viewModel.testFocusModeNow()) {
                            showFocusPermissionDialog = true
                        } else {
                            coroutineScope.launch {
                                snackbarHostState.showSnackbar(focusTestSnackbarMsg)
                            }
                        }
                    }
                )
            }

            // Item D: Daily Dhikr
            item {
                SettingsSwitchRow(
                    icon = Icons.Outlined.Spa,
                    title = stringResource(R.string.settings_daily_dhikr),
                    subtitle = stringResource(R.string.settings_daily_dhikr_subtitle),
                    checked = dailyDhikrEnabled,
                    enabled = true,
                    showComingSoonBadge = false,
                    testTag = "settings_daily_dhikr_item",
                    switchTestTag = "settings_daily_dhikr_switch",
                    onCheckedChange = { wantEnabled ->
                        if (!wantEnabled) {
                            viewModel.setDailyDhikrEnabled(false)
                        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            val granted = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.POST_NOTIFICATIONS
                            ) == PackageManager.PERMISSION_GRANTED
                            if (granted) {
                                viewModel.setDailyDhikrEnabled(true)
                            } else {
                                dailyDhikrPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                        } else {
                            viewModel.setDailyDhikrEnabled(true)
                        }
                    }
                )
            }
            // Item E: Daily Dhikr Time
            if (dailyDhikrEnabled) {
                item {
                    val formattedTime = String.format(
                        Locale.US,
                        "%02d:%02d",
                        dailyDhikrHour,
                        dailyDhikrMinute
                    )
                    SettingsItemRow(
                        icon = Icons.Outlined.Schedule,
                        title = stringResource(R.string.settings_daily_dhikr_time),
                        trailingText = formattedTime,
                        showChevron = true,
                        testTag = "settings_daily_dhikr_time_item",
                        onClick = { showDhikrTimeDialog = true }
                    )
                }
                // Item F: Test Daily Dhikr
                item {
                    SettingsItemRow(
                        icon = Icons.Outlined.Notifications,
                        title = stringResource(R.string.settings_daily_dhikr_test),
                        showChevron = true,
                        testTag = "settings_daily_dhikr_test_item",
                        onClick = {
                            viewModel.testDailyDhikrNotification()
                            coroutineScope.launch {
                                snackbarHostState.showSnackbar(dhikrTestSnackbarMsg)
                            }
                        }
                    )
                }
            }

            // ═══ SECTION 6: GENERAL ═══
            item { SettingsSectionHeader(stringResource(R.string.settings_section_general)) }
            item {
                SettingsItemRow(
                    icon = Icons.Outlined.Share,
                    title = stringResource(R.string.settings_share_app),
                    showChevron = true,
                    testTag = "settings_share_item",
                    onClick = {
                        val sendIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_SUBJECT, shareSubject)
                            putExtra(Intent.EXTRA_TEXT, shareText)
                        }
                        context.startActivity(Intent.createChooser(sendIntent, shareSubject))
                    }
                )
            }
            item {
                SettingsItemRow(
                    icon = Icons.Outlined.Info,
                    title = stringResource(R.string.settings_about),
                    showChevron = true,
                    testTag = "settings_about_item",
                    onClick = { showAboutDialog = true }
                )
            }
            item {
                SettingsItemRow(
                    icon = Icons.Outlined.PrivacyTip,
                    title = stringResource(R.string.settings_privacy),
                    showChevron = true,
                    testTag = "settings_privacy_item",
                    onClick = { showPrivacyDialog = true }
                )
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = 16.dp, vertical = 12.dp)
        )
    }

    if (showMethodSheet) {
        MethodPickerBottomSheet(
            selected = method,
            onSelect = { viewModel.setMethod(it) },
            onDismiss = { showMethodSheet = false }
        )
    }

    if (showMadhabSheet) {
        MadhabPickerBottomSheet(
            selected = madhab,
            onSelect = { viewModel.setMadhab(it) },
            onDismiss = { showMadhabSheet = false }
        )
    }

    if (showLocationDialog) {
        ManualLocationDialog(
            initialName = userLocation?.name.orEmpty(),
            initialLat = userLocation?.latitude,
            initialLng = userLocation?.longitude,
            onDismiss = { showLocationDialog = false },
            onConfirm = { lat, lng, name ->
                viewModel.setUserLocation(UserLocation(lat, lng, name))
                showLocationDialog = false
            }
        )
    }

    if (showLanguageSheet) {
        LanguagePickerBottomSheet(
            selectedTag = language,
            onSelect = { viewModel.setLanguage(it) },
            onDismiss = { showLanguageSheet = false }
        )
    }

    if (showPreAdhanSheet) {
        PreAdhanMinutesBottomSheet(
            selectedMinutes = preAdhanMinutes,
            onSelect = { viewModel.setPreAdhanMinutes(it) },
            onDismiss = { showPreAdhanSheet = false }
        )
    }

    if (showVolumeSheet) {
        VolumeSliderBottomSheet(
            currentVolume = adhanVolume,
            onConfirm = { viewModel.setAdhanVolume(it) },
            onDismiss = { showVolumeSheet = false }
        )
    }

    if (showFocusPermissionDialog) {
        FocusModePermissionDialog(
            onOpenSettings = { FocusModeHelper.openPermissionSettings(context) },
            onDismiss = { showFocusPermissionDialog = false }
        )
    }

    if (showFocusDurationSheet) {
        FocusModeDurationBottomSheet(
            selectedMinutes = focusModeDurationMinutes,
            onSelect = { viewModel.setFocusModeDuration(it) },
            onDismiss = { showFocusDurationSheet = false }
        )
    }

    if (showDhikrTimeDialog) {
        DailyDhikrTimePickerDialog(
            initialHour = dailyDhikrHour,
            initialMinute = dailyDhikrMinute,
            onConfirm = { hour, minute -> viewModel.setDailyDhikrTime(hour, minute) },
            onDismiss = { showDhikrTimeDialog = false }
        )
    }

    biometricDialogMessageRes?.let { msgRes ->
        BiometricInfoDialog(
            messageRes = msgRes,
            onDismiss = { biometricDialogMessageRes = null }
        )
    }

    if (showAboutDialog) {
        AboutDialog(onDismiss = { showAboutDialog = false })
    }

    if (showPrivacyDialog) {
        PrivacyDialog(onDismiss = { showPrivacyDialog = false })
    }
}

@Composable
private fun SettingsSectionHeader(title: String) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 16.dp, bottom = 8.dp, start = 12.dp, end = 12.dp)
    ) {
        Text(
            text = title.uppercase(),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = SakinahThemeExt.colors.primaryAccent
        )
        Spacer(modifier = Modifier.height(6.dp))
        HorizontalDivider(color = SakinahThemeExt.colors.outline)
    }
}

@Composable
private fun ThemeModeRow(
    selected: ThemeMode,
    onSelect: (ThemeMode) -> Unit
) {
    val colors = SakinahThemeExt.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Outlined.Palette,
            contentDescription = null,
            tint = colors.primaryAccent,
            modifier = Modifier.size(24.dp)
        )
        Spacer(modifier = Modifier.width(16.dp))
        Text(
            text = stringResource(R.string.settings_theme_mode),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.weight(1f)
        )
        SingleChoiceSegmentedButtonRow(
            modifier = Modifier.width(164.dp)
        ) {
            val modes = listOf(
                ThemeMode.LOGIC to R.string.settings_theme_logic,
                ThemeMode.ART to R.string.settings_theme_art
            )
            modes.forEachIndexed { index, (mode, labelRes) ->
                SegmentedButton(
                    selected = selected == mode,
                    onClick = { onSelect(mode) },
                    shape = SegmentedButtonDefaults.itemShape(index = index, count = modes.size),
                    colors = SegmentedButtonDefaults.colors(
                        activeContainerColor = colors.primaryAccent.copy(alpha = 0.20f),
                        activeContentColor = colors.primaryAccent,
                        inactiveContainerColor = colors.card,
                        inactiveContentColor = colors.muted,
                        activeBorderColor = colors.primaryAccent,
                        inactiveBorderColor = colors.outline
                    ),
                    modifier = Modifier.testTag("theme_segment_${mode.name}")
                ) {
                    Text(
                        text = stringResource(labelRes),
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsItemRow(
    icon: ImageVector,
    title: String,
    subtitle: String? = null,
    trailingText: String? = null,
    showChevron: Boolean = false,
    showComingSoonBadge: Boolean = false,
    enabled: Boolean = true,
    testTag: String,
    onClick: (() -> Unit)? = null
) {
    val colors = SakinahThemeExt.colors
    val rowModifier = Modifier
        .fillMaxWidth()
        .heightIn(min = 56.dp)
        .then(
            if (enabled && onClick != null) {
                Modifier.clickable(onClick = onClick)
            } else {
                Modifier
            }
        )
        .padding(horizontal = 12.dp, vertical = 10.dp)
        .testTag(testTag)

    Row(
        modifier = rowModifier,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (enabled) colors.primaryAccent else colors.muted,
            modifier = Modifier.size(24.dp)
        )
        Spacer(modifier = Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = if (enabled) MaterialTheme.colorScheme.onBackground else colors.muted
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.muted
                )
            }
        }
        Spacer(modifier = Modifier.width(8.dp))
        if (showComingSoonBadge) {
            ComingSoonBadge()
        } else {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (trailingText != null) {
                    Text(
                        text = trailingText,
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.muted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.widthIn(max = 148.dp)
                    )
                }
                if (showChevron) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                        contentDescription = null,
                        tint = colors.muted,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsSwitchRow(
    icon: ImageVector,
    title: String,
    subtitle: String? = null,
    checked: Boolean,
    enabled: Boolean,
    showComingSoonBadge: Boolean,
    testTag: String,
    switchTestTag: String,
    onCheckedChange: ((Boolean) -> Unit)?
) {
    val colors = SakinahThemeExt.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (enabled) colors.primaryAccent else colors.muted,
            modifier = Modifier.size(24.dp)
        )
        Spacer(modifier = Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge,
                    color = if (enabled) MaterialTheme.colorScheme.onBackground else colors.muted
                )
                if (showComingSoonBadge) {
                    ComingSoonBadge()
                }
            }
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.muted
                )
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = if (enabled) onCheckedChange else null,
            enabled = enabled,
            modifier = Modifier.testTag(switchTestTag)
        )
    }
}

@Composable
private fun ComingSoonBadge() {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = SakinahThemeExt.colors.success
    ) {
        Text(
            text = stringResource(R.string.settings_coming_soon),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = LogicBlack,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
        )
    }
}
