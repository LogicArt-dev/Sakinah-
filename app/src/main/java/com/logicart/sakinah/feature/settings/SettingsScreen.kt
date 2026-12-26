package com.logicart.sakinah.feature.settings

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.outlined.AccessTime
import androidx.compose.material.icons.outlined.AlarmOn
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.BatteryChargingFull
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.DoNotDisturbOn
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.NightsStay
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.PrivacyTip
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Spa
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.Radio
import androidx.compose.material.icons.outlined.ScreenRotation
import androidx.compose.material.icons.outlined.SwapVert
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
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
import com.logicart.sakinah.core.audio.MuezzinRegistry
import com.logicart.sakinah.core.data.prefs.PerPrayerSettings
import com.logicart.sakinah.core.data.prefs.SettingsRepository
import com.logicart.sakinah.core.data.prefs.UserLocation
import com.logicart.sakinah.core.design.ArtColors
import com.logicart.sakinah.core.design.LogicBlack
import com.logicart.sakinah.core.design.LogicColors
import com.logicart.sakinah.core.design.SakinahThemeExt
import com.logicart.sakinah.core.design.ThemeMode
import com.logicart.sakinah.core.location.CitiesLoader
import com.logicart.sakinah.core.notifications.ExactAlarmHelper
import com.logicart.sakinah.core.notifications.FocusModeHelper
import com.logicart.sakinah.core.notifications.PowerReliabilityHelper
import com.logicart.sakinah.core.notifications.PrayerColors
import com.logicart.sakinah.core.prayer.PrayerName
import com.logicart.sakinah.core.quran.AutoPageTurnLogic
import com.logicart.sakinah.core.quran.DailyWirdUnit
import com.logicart.sakinah.core.quran.PageTurnDirection
import com.logicart.sakinah.core.security.BiometricAuthManager
import com.logicart.sakinah.core.ui.CityPickerSheet
import com.logicart.sakinah.core.ui.ManualLocationDialog
import com.logicart.sakinah.core.ui.MethodPickerBottomSheet
import com.logicart.sakinah.core.ui.SakinahCard
import com.logicart.sakinah.core.ui.SakinahIconBadge
import com.logicart.sakinah.core.ui.SakinahSectionDivider
import com.logicart.sakinah.core.ui.isArabicLocale
import com.logicart.sakinah.feature.quran.AutoTurnSpeedBottomSheet
import com.logicart.sakinah.feature.quran.DailyWirdTargetDialog
import com.logicart.sakinah.feature.quran.ReadingModeBottomSheet
import com.logicart.sakinah.feature.quran.readingModeLabelRes
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
    onOpenPrayerSettings: (PrayerName) -> Unit = {},
    onOpenRamadanSettings: () -> Unit = {},
    onOpenImsakiyya: () -> Unit = {},
    onOpenFridaySettings: () -> Unit = {},
    onOpenVoluntaryFasting: () -> Unit = {},
    onOpenRadio: () -> Unit = {},
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
    val method by viewModel.calculationMethod.collectAsStateWithLifecycle()
    val madhab by viewModel.asrMadhab.collectAsStateWithLifecycle()
    val language by viewModel.language.collectAsStateWithLifecycle()
    val userLocation by viewModel.userLocation.collectAsStateWithLifecycle()
    val isDetectingLocation by viewModel.isDetectingLocation.collectAsStateWithLifecycle()
    val locationErrorRes by viewModel.locationErrorRes.collectAsStateWithLifecycle()
    val isApproximateLocation by viewModel.isApproximateLocation.collectAsStateWithLifecycle()
    val lastPrepTriggerMs by viewModel.lastPrepTriggerMs.collectAsStateWithLifecycle()
    val lastPrepPrayer by viewModel.lastPrepPrayer.collectAsStateWithLifecycle()
    val lastSalawatTriggerMs by viewModel.lastSalawatTriggerMs.collectAsStateWithLifecycle()
    val lastAlarmError by viewModel.lastAlarmError.collectAsStateWithLifecycle()
    val biometricEnabled by viewModel.biometricEnabled.collectAsStateWithLifecycle()
    val notificationsEnabled by viewModel.notificationsEnabled.collectAsStateWithLifecycle()
    val adhanVolume by viewModel.adhanVolume.collectAsStateWithLifecycle()
    val allPerPrayerSettings by viewModel.allPerPrayerSettings.collectAsStateWithLifecycle()
    val focusModeEnabled by viewModel.focusModeEnabled.collectAsStateWithLifecycle()
    val focusModeDurationMinutes by viewModel.focusModeDurationMinutes.collectAsStateWithLifecycle()
    val dailyDhikrEnabled by viewModel.dailyDhikrEnabled.collectAsStateWithLifecycle()
    val dailyDhikrHour by viewModel.dailyDhikrHour.collectAsStateWithLifecycle()
    val dailyDhikrMinute by viewModel.dailyDhikrMinute.collectAsStateWithLifecycle()
    val salawatRemindersEnabled by viewModel.salawatRemindersEnabled.collectAsStateWithLifecycle()
    val salawatIntervalMinutes by viewModel.salawatIntervalMinutes.collectAsStateWithLifecycle()
    val salawatStartHour by viewModel.salawatStartHour.collectAsStateWithLifecycle()
    val salawatEndHour by viewModel.salawatEndHour.collectAsStateWithLifecycle()
    val prepQiyamEnabled by viewModel.prepQiyamEnabled.collectAsStateWithLifecycle()
    val prepQiyamLeadMinutes by viewModel.prepQiyamLeadMinutes.collectAsStateWithLifecycle()
    val duhaReminderEnabled by viewModel.duhaReminderEnabled.collectAsStateWithLifecycle()
    val ongoingPrayersEnabled by viewModel.ongoingPrayersEnabled.collectAsStateWithLifecycle()
    val quranRandomSettings by viewModel.quranRandomSettings.collectAsStateWithLifecycle()
    val isRamadanActiveNow by viewModel.isRamadanActiveNow.collectAsStateWithLifecycle()
    val occasionPrefs by viewModel.occasionPrefs.collectAsStateWithLifecycle()
    val quranReadingPrefs by viewModel.quranReadingPrefs.collectAsStateWithLifecycle()

    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val coroutineScope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val tokens = SakinahThemeExt.tokens

    val shareText = stringResource(R.string.share_app_text)
    val shareSubject = stringResource(R.string.share_app_subject)
    val permissionDeniedMsg = stringResource(R.string.settings_notifications_permission_denied)
    val focusTestSnackbarMsg = stringResource(R.string.settings_focus_mode_test_snackbar)
    val dhikrTestSnackbarMsg = stringResource(R.string.settings_daily_dhikr_test_snackbar)

    var showMethodSheet by remember { mutableStateOf(false) }
    var showMadhabSheet by remember { mutableStateOf(false) }
    var showCityPicker by remember { mutableStateOf(false) }
    var showLocationDialog by remember { mutableStateOf(false) }
    var customLocationPrefill by remember { mutableStateOf<String?>(null) }
    val isArabic = isArabicLocale()
    var showLanguageSheet by remember { mutableStateOf(false) }
    var showVolumeSheet by remember { mutableStateOf(false) }
    var showFocusPermissionDialog by remember { mutableStateOf(false) }
    var showFocusDurationSheet by remember { mutableStateOf(false) }
    var showDhikrTimeDialog by remember { mutableStateOf(false) }
    var showReliabilityDialog by remember { mutableStateOf(false) }
    var showSalawatIntervalSheet by remember { mutableStateOf(false) }
    var showSalawatHoursSheet by remember { mutableStateOf(false) }
    var showPrepQiyamLeadSheet by remember { mutableStateOf(false) }
    var showQuranRandomIntervalSheet by remember { mutableStateOf(false) }
    var showQuranRandomHoursSheet by remember { mutableStateOf(false) }
    var showQuranReadingModeSheet by remember { mutableStateOf(false) }
    var showDailyWirdTargetDialog by remember { mutableStateOf(false) }
    var showAutoTurnSpeedSheet by remember { mutableStateOf(false) }
    var showAboutDialog by remember { mutableStateOf(false) }
    var showPrivacyDialog by remember { mutableStateOf(false) }
    var biometricDialogMessageRes by remember { mutableStateOf<Int?>(null) }

    val locationSuccessMsg = stringResource(R.string.settings_detect_location_success)
    val locationFailedMsg = stringResource(R.string.settings_detect_location_failed)

    var isNotifPermissionGranted by remember {
        mutableStateOf(PowerReliabilityHelper.hasNotificationPermission(context))
    }
    var canScheduleExact by remember {
        mutableStateOf(ExactAlarmHelper.canScheduleExact(context))
    }
    var isBatteryUnrestricted by remember {
        mutableStateOf(PowerReliabilityHelper.isIgnoringBatteryOptimizations(context))
    }
    var canUseFullScreenIntent by remember {
        mutableStateOf(PowerReliabilityHelper.canUseFullScreenIntent(context))
    }
    var canDrawOverlays by remember {
        mutableStateOf(PowerReliabilityHelper.canDrawOverlays(context))
    }

    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                isNotifPermissionGranted = PowerReliabilityHelper.hasNotificationPermission(context)
                canScheduleExact = ExactAlarmHelper.canScheduleExact(context)
                isBatteryUnrestricted = PowerReliabilityHelper.isIgnoringBatteryOptimizations(context)
                canUseFullScreenIntent = PowerReliabilityHelper.canUseFullScreenIntent(context)
                canDrawOverlays = PowerReliabilityHelper.canDrawOverlays(context)
                viewModel.refreshLocationPrecisionState()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        val granted = result[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            result[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        viewModel.refreshLocationPrecisionState()
        if (granted) {
            viewModel.detectCurrentLocation(isArabic = isArabic) { ok ->
                coroutineScope.launch {
                    snackbarHostState.showSnackbar(if (ok) locationSuccessMsg else locationFailedMsg)
                }
            }
        } else {
            coroutineScope.launch {
                snackbarHostState.showSnackbar(locationFailedMsg)
            }
        }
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

    val duhaPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            viewModel.setDuhaReminderEnabled(true)
        } else {
            viewModel.setDuhaReminderEnabled(false)
            coroutineScope.launch {
                snackbarHostState.showSnackbar(permissionDeniedMsg)
            }
        }
    }

    val ongoingPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            viewModel.setOngoingPrayersEnabled(true)
        } else {
            viewModel.setOngoingPrayersEnabled(false)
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

            // ═══ SECTION 1: PRAYER (LogicCyan) ═══
            item { SettingsSectionHeader(stringResource(R.string.settings_section_prayer), tokens.accentCyan) }
            item {
                SettingsItemRow(
                    icon = Icons.Outlined.Schedule,
                    accent = tokens.accentCyan,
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
                    accent = tokens.accentCyan,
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
                    accent = tokens.accentCyan,
                    title = stringResource(R.string.settings_location),
                    trailingText = userLocation?.let {
                        CitiesLoader.formatDisplayLocation(context, it, isArabic)
                    } ?: stringResource(R.string.settings_location_not_set),
                    showChevron = true,
                    testTag = "settings_location_item",
                    onClick = { showCityPicker = true }
                )
            }
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Button(
                        onClick = {
                            val fineGranted = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.ACCESS_FINE_LOCATION
                            ) == PackageManager.PERMISSION_GRANTED
                            val coarseGranted = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.ACCESS_COARSE_LOCATION
                            ) == PackageManager.PERMISSION_GRANTED
                            if (fineGranted || coarseGranted) {
                                viewModel.detectCurrentLocation(isArabic = isArabic) { ok ->
                                    coroutineScope.launch {
                                        snackbarHostState.showSnackbar(
                                            if (ok) locationSuccessMsg else locationFailedMsg
                                        )
                                    }
                                }
                            } else {
                                locationPermissionLauncher.launch(
                                    arrayOf(
                                        Manifest.permission.ACCESS_FINE_LOCATION,
                                        Manifest.permission.ACCESS_COARSE_LOCATION
                                    )
                                )
                            }
                        },
                        enabled = !isDetectingLocation,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = tokens.accentCyan.copy(alpha = 0.16f),
                            contentColor = tokens.accentCyan
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("settings_detect_location_button")
                    ) {
                        if (isDetectingLocation) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = tokens.accentCyan
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(stringResource(R.string.settings_detect_location_loading))
                        } else {
                            Icon(
                                imageVector = Icons.Outlined.MyLocation,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(stringResource(R.string.settings_detect_location))
                        }
                    }
                    locationErrorRes?.let { errRes ->
                        Text(
                            text = stringResource(errRes),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        )
                    }
                    if (isApproximateLocation) {
                        TextButton(
                            onClick = { PowerReliabilityHelper.openAppDetailsSettings(context) },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("settings_location_approximate_hint")
                        ) {
                            Text(
                                text = stringResource(R.string.location_approximate_hint),
                                style = MaterialTheme.typography.bodySmall,
                                color = tokens.accentWarm
                            )
                        }
                    }
                }
            }
            item {
                SettingsItemRow(
                    icon = Icons.Outlined.CalendarMonth,
                    accent = tokens.accentCyan,
                    title = stringResource(R.string.settings_friday_row_title),
                    subtitle = stringResource(R.string.settings_friday_row_subtitle),
                    showChevron = true,
                    testTag = "settings_friday_item",
                    onClick = onOpenFridaySettings
                )
            }

            // ═══ SECTION 2: APPEARANCE (ArtMagenta) ═══
            item { SettingsSectionHeader(stringResource(R.string.settings_section_appearance), tokens.accentMagenta) }
            item {
                ThemeModeRow(
                    selected = themeMode,
                    accent = tokens.accentMagenta,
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
                    accent = tokens.accentMagenta,
                    title = stringResource(R.string.settings_language),
                    trailingText = langLabel,
                    showChevron = true,
                    testTag = "settings_language_item",
                    onClick = { showLanguageSheet = true }
                )
            }

            // ═══ SECTION 2B: QURAN READING (LogicCyan) ═══
            item { SettingsSectionHeader(stringResource(R.string.settings_section_quran_reading), tokens.accentCyan) }
            item {
                SettingsItemRow(
                    icon = Icons.AutoMirrored.Outlined.MenuBook,
                    accent = tokens.accentCyan,
                    title = stringResource(R.string.quran_reading_mode_title),
                    trailingText = stringResource(readingModeLabelRes(quranReadingPrefs.readingMode)),
                    showChevron = true,
                    testTag = "settings_quran_reading_mode_item",
                    onClick = { showQuranReadingModeSheet = true }
                )
            }
            item {
                val nextDirection = if (quranReadingPrefs.pageTurnDirection == PageTurnDirection.HORIZONTAL) {
                    PageTurnDirection.VERTICAL
                } else {
                    PageTurnDirection.HORIZONTAL
                }
                val directionLabel = stringResource(
                    if (quranReadingPrefs.pageTurnDirection == PageTurnDirection.HORIZONTAL) {
                        R.string.quran_direction_horizontal
                    } else {
                        R.string.quran_direction_vertical
                    }
                )
                SettingsItemRow(
                    icon = Icons.Outlined.SwapVert,
                    accent = tokens.accentCyan,
                    title = stringResource(R.string.quran_page_turn_direction_title),
                    trailingText = directionLabel,
                    showChevron = true,
                    testTag = "settings_quran_direction_item",
                    onClick = { viewModel.setQuranPageTurnDirection(nextDirection) }
                )
            }
            item {
                SettingsSwitchRow(
                    icon = Icons.Outlined.ScreenRotation,
                    accent = tokens.accentCyan,
                    title = stringResource(R.string.quran_allow_rotation_title),
                    subtitle = stringResource(R.string.quran_allow_rotation_subtitle),
                    checked = quranReadingPrefs.allowRotation,
                    enabled = true,
                    showComingSoonBadge = false,
                    testTag = "settings_quran_rotation_item",
                    switchTestTag = "settings_quran_rotation_switch",
                    onCheckedChange = { viewModel.setQuranAllowRotation(it) }
                )
            }
            item {
                SettingsSwitchRow(
                    icon = Icons.Outlined.PlayArrow,
                    accent = tokens.accentCyan,
                    title = stringResource(R.string.quran_auto_turn_title),
                    subtitle = stringResource(R.string.quran_auto_turn_subtitle),
                    checked = quranReadingPrefs.autoPageTurnEnabled,
                    enabled = true,
                    showComingSoonBadge = false,
                    testTag = "settings_quran_auto_turn_item",
                    switchTestTag = "settings_quran_auto_turn_switch",
                    onCheckedChange = { viewModel.setQuranAutoPageTurnEnabled(it) }
                )
            }
            if (quranReadingPrefs.autoPageTurnEnabled) {
                item {
                    SettingsItemRow(
                        icon = Icons.Outlined.Timer,
                        accent = tokens.accentCyan,
                        title = stringResource(R.string.quran_auto_turn_speed_title),
                        trailingText = stringResource(
                            R.string.quran_auto_turn_seconds_value,
                            quranReadingPrefs.autoPageTurnSeconds
                        ),
                        showChevron = true,
                        testTag = "settings_quran_auto_turn_speed_item",
                        onClick = { showAutoTurnSpeedSheet = true }
                    )
                }
            }
            item {
                SettingsSwitchRow(
                    icon = Icons.Outlined.WbSunny,
                    accent = tokens.accentCyan,
                    title = stringResource(R.string.quran_keep_screen_on_title),
                    subtitle = stringResource(R.string.quran_keep_screen_on_subtitle),
                    checked = quranReadingPrefs.keepScreenOn,
                    enabled = true,
                    showComingSoonBadge = false,
                    testTag = "settings_quran_keep_screen_on_item",
                    switchTestTag = "settings_quran_keep_screen_on_switch",
                    onCheckedChange = { viewModel.setQuranKeepScreenOn(it) }
                )
            }
            item {
                SettingsSwitchRow(
                    icon = Icons.Outlined.NightsStay,
                    accent = tokens.accentCyan,
                    title = stringResource(R.string.quran_night_auto_title),
                    subtitle = stringResource(R.string.quran_night_auto_subtitle),
                    checked = quranReadingPrefs.nightAutoAtNight,
                    enabled = true,
                    showComingSoonBadge = false,
                    testTag = "settings_quran_night_auto_item",
                    switchTestTag = "settings_quran_night_auto_switch",
                    onCheckedChange = { viewModel.setQuranNightAutoAtNight(it) }
                )
            }
            item {
                val wirdLabel = if (quranReadingPrefs.wirdUnit == DailyWirdUnit.PAGES) {
                    stringResource(R.string.quran_wird_pages_value, quranReadingPrefs.wirdTarget)
                } else {
                    stringResource(R.string.quran_wird_ayahs_value, quranReadingPrefs.wirdTarget)
                }
                SettingsItemRow(
                    icon = Icons.Outlined.AutoStories,
                    accent = tokens.accentCyan,
                    title = stringResource(R.string.quran_wird_target_label),
                    trailingText = wirdLabel,
                    showChevron = true,
                    testTag = "settings_quran_wird_target_item",
                    onClick = { showDailyWirdTargetDialog = true }
                )
            }

            // ═══ SECTION 3: AUDIO (SakinahOrange) ═══
            item { SettingsSectionHeader(stringResource(R.string.settings_section_audio), tokens.accentWarm) }
            item {
                val volumePercent = (adhanVolume * 100f).roundToInt()
                SettingsItemRow(
                    icon = Icons.AutoMirrored.Outlined.VolumeUp,
                    accent = tokens.accentWarm,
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
            item {
                val reliabilityOk = isNotifPermissionGranted &&
                    isBatteryUnrestricted &&
                    canScheduleExact &&
                    canUseFullScreenIntent
                SettingsItemRow(
                    icon = Icons.Outlined.BatteryChargingFull,
                    accent = tokens.accentWarm,
                    title = stringResource(R.string.settings_background_reliability),
                    subtitle = stringResource(R.string.settings_background_reliability_subtitle),
                    trailingText = stringResource(
                        if (reliabilityOk) R.string.settings_reliability_status_ok
                        else R.string.settings_reliability_status_needed
                    ),
                    showChevron = true,
                    enabled = true,
                    testTag = "settings_background_reliability_item",
                    onClick = { showReliabilityDialog = true }
                )
            }
            item {
                Text(
                    text = stringResource(R.string.settings_per_prayer_section),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = tokens.accentWarm,
                    modifier = Modifier.padding(start = 12.dp, end = 12.dp, top = 12.dp, bottom = 4.dp)
                )
            }
            items(
                items = PerPrayerSettings.CONFIGURABLE_PRAYERS,
                key = { it.name }
            ) { prayer ->
                val prayerSettings = allPerPrayerSettings[prayer] ?: PerPrayerSettings()
                val prayerColor = PrayerColors.colorFor(prayer)
                val muezzinName = stringResource(MuezzinRegistry.byId(prayerSettings.muezzinId).nameRes)
                val adhanSourceLabel = if (
                    prayerSettings.source == PerPrayerSettings.SOURCE_CUSTOM &&
                    !prayerSettings.customDisplayName.isNullOrBlank()
                ) {
                    prayerSettings.customDisplayName
                } else {
                    muezzinName
                }
                val subtitleText = buildString {
                    append(
                        if (prayerSettings.adhanEnabled) adhanSourceLabel
                        else stringResource(R.string.settings_per_prayer_adhan_off)
                    )
                    if (prayerSettings.preReminderEnabled) {
                        append(" · ")
                        append(
                            stringResource(
                                R.string.settings_pre_adhan_minutes_value,
                                prayerSettings.preReminderMinutes
                            )
                        )
                    }
                    if (prayerSettings.iqamahEnabled) {
                        append(" · ")
                        append(
                            stringResource(
                                R.string.settings_pre_adhan_minutes_value,
                                prayerSettings.iqamahMinutes
                            )
                        )
                    }
                }
                val badgeText = stringResource(
                    if (prayerSettings.adhanEnabled) R.string.settings_per_prayer_badge_on
                    else R.string.settings_per_prayer_badge_off
                )
                SettingsItemRow(
                    icon = Icons.Outlined.MusicNote,
                    accent = prayerColor,
                    title = stringResource(prayer.settingsLabelRes()),
                    subtitle = subtitleText,
                    trailingText = badgeText,
                    showChevron = true,
                    testTag = "settings_prayer_${prayer.name.lowercase(Locale.ROOT)}_item",
                    onClick = { onOpenPrayerSettings(prayer) }
                )
            }
            item {
                SettingsItemRow(
                    icon = Icons.Outlined.Radio,
                    accent = tokens.accentCyan,
                    title = stringResource(R.string.radio_title),
                    subtitle = stringResource(R.string.radio_row_subtitle),
                    showChevron = true,
                    testTag = "settings_radio_item",
                    onClick = onOpenRadio
                )
            }

            // ═══ SECTION 3B: AUDIO REMINDERS (SakinahOrange / Gold) ═══
            item { SettingsSectionHeader(stringResource(R.string.settings_section_audio_reminders), tokens.accentGold) }
            item {
                SettingsSwitchRow(
                    icon = Icons.Outlined.FavoriteBorder,
                    accent = tokens.accentGold,
                    title = stringResource(R.string.settings_salawat_title),
                    subtitle = stringResource(R.string.settings_salawat_subtitle),
                    checked = salawatRemindersEnabled,
                    enabled = true,
                    showComingSoonBadge = false,
                    testTag = "settings_salawat_item",
                    switchTestTag = "settings_salawat_switch",
                    onCheckedChange = { viewModel.setSalawatRemindersEnabled(it) }
                )
            }
            if (salawatRemindersEnabled) {
                item {
                    SettingsItemRow(
                        icon = Icons.Outlined.Schedule,
                        accent = tokens.accentGold,
                        title = stringResource(R.string.settings_salawat_interval),
                        trailingText = stringResource(
                            R.string.settings_salawat_interval_value,
                            salawatIntervalMinutes
                        ),
                        showChevron = true,
                        testTag = "settings_salawat_interval_item",
                        onClick = { showSalawatIntervalSheet = true }
                    )
                }
                item {
                    SettingsItemRow(
                        icon = Icons.Outlined.AccessTime,
                        accent = tokens.accentGold,
                        title = stringResource(R.string.settings_salawat_hours),
                        trailingText = formatHourRange(salawatStartHour, salawatEndHour),
                        showChevron = true,
                        testTag = "settings_salawat_hours_item",
                        onClick = { showSalawatHoursSheet = true }
                    )
                }
            }

            item {
                SettingsSwitchRow(
                    icon = Icons.Outlined.NightsStay,
                    accent = tokens.accentGold,
                    title = stringResource(R.string.settings_prep_qiyam),
                    subtitle = stringResource(R.string.settings_prep_qiyam_subtitle),
                    checked = prepQiyamEnabled,
                    enabled = true,
                    showComingSoonBadge = false,
                    testTag = "settings_prep_qiyam_item",
                    switchTestTag = "settings_prep_qiyam_switch",
                    onCheckedChange = { viewModel.setPrepQiyamEnabled(it) }
                )
            }
            if (prepQiyamEnabled) {
                item {
                    SettingsItemRow(
                        icon = Icons.Outlined.Timer,
                        accent = tokens.accentGold,
                        title = stringResource(R.string.settings_prep_qiyam_lead),
                        trailingText = stringResource(
                            R.string.settings_pre_adhan_minutes_value,
                            prepQiyamLeadMinutes
                        ),
                        showChevron = true,
                        testTag = "settings_prep_qiyam_lead_item",
                        onClick = { showPrepQiyamLeadSheet = true }
                    )
                }
            }
            item {
                val hasClips = viewModel.quranRandomClips.isNotEmpty()
                val subtitleText = if (hasClips) {
                    stringResource(R.string.quran_random_subtitle)
                } else {
                    "${stringResource(R.string.quran_random_subtitle)} — ${stringResource(R.string.quran_random_empty_note)}"
                }
                SettingsSwitchRow(
                    icon = Icons.Outlined.AutoStories,
                    accent = tokens.accentGold,
                    title = stringResource(R.string.quran_random_title),
                    subtitle = subtitleText,
                    checked = quranRandomSettings.enabled && hasClips,
                    enabled = hasClips,
                    showComingSoonBadge = false,
                    testTag = "settings_quran_random_item",
                    switchTestTag = "settings_quran_random_switch",
                    onCheckedChange = { viewModel.setQuranRandomEnabled(it) }
                )
            }
            if (quranRandomSettings.enabled && viewModel.quranRandomClips.isNotEmpty()) {
                item {
                    SettingsItemRow(
                        icon = Icons.Outlined.Schedule,
                        accent = tokens.accentGold,
                        title = stringResource(R.string.quran_random_interval_label),
                        trailingText = stringResource(
                            R.string.settings_salawat_interval_value,
                            quranRandomSettings.intervalMinutes
                        ),
                        showChevron = true,
                        testTag = "settings_quran_random_interval_item",
                        onClick = { showQuranRandomIntervalSheet = true }
                    )
                }
                item {
                    SettingsItemRow(
                        icon = Icons.Outlined.AccessTime,
                        accent = tokens.accentGold,
                        title = stringResource(R.string.quran_random_hours_label),
                        trailingText = formatHourRange(
                            quranRandomSettings.startHour,
                            quranRandomSettings.endHour
                        ),
                        showChevron = true,
                        testTag = "settings_quran_random_hours_item",
                        onClick = { showQuranRandomHoursSheet = true }
                    )
                }
                if (viewModel.quranRandomFilterTags.isNotEmpty()) {
                    item {
                        @OptIn(ExperimentalLayoutApi::class)
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 64.dp, end = 12.dp, top = 4.dp, bottom = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.quran_random_filters_label),
                                style = MaterialTheme.typography.labelMedium,
                                color = tokens.textSecondary
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                viewModel.quranRandomFilterTags.forEach { tag ->
                                    val selected = tag in quranRandomSettings.selectedFilters
                                    FilterChip(
                                        selected = selected,
                                        onClick = { viewModel.toggleQuranRandomFilter(tag) },
                                        label = { Text(tag) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = tokens.accentGold.copy(alpha = 0.2f),
                                            selectedLabelColor = tokens.accentGold
                                        ),
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("quran_random_filter_$tag")
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // ═══ SECTION 3C: RAMADAN & HIJRI CALENDAR (SakinahGold) ═══
            item { SettingsSectionHeader(stringResource(R.string.settings_section_ramadan_calendar), tokens.accentGold) }
            item {
                SettingsItemRow(
                    icon = Icons.Outlined.NightsStay,
                    accent = tokens.accentGold,
                    title = stringResource(R.string.ramadan_settings_title),
                    subtitle = stringResource(R.string.ramadan_settings_row_subtitle),
                    trailingText = stringResource(
                        if (isRamadanActiveNow) R.string.settings_per_prayer_badge_on
                        else R.string.settings_ramadan_auto_badge
                    ),
                    showChevron = true,
                    testTag = "settings_ramadan_item",
                    onClick = onOpenRamadanSettings
                )
            }
            item {
                SettingsItemRow(
                    icon = Icons.Outlined.CalendarMonth,
                    accent = tokens.accentGold,
                    title = stringResource(R.string.ramadan_imsakiyya_title),
                    subtitle = stringResource(R.string.ramadan_imsakiyya_row_subtitle),
                    showChevron = true,
                    testTag = "settings_imsakiyya_item",
                    onClick = onOpenImsakiyya
                )
            }
            item {
                SettingsItemRow(
                    icon = Icons.Outlined.Spa,
                    accent = tokens.accentGold,
                    title = stringResource(R.string.voluntary_fasting_title),
                    subtitle = stringResource(R.string.voluntary_fasting_row_subtitle),
                    showChevron = true,
                    testTag = "settings_voluntary_fasting_item",
                    onClick = onOpenVoluntaryFasting
                )
            }

            // ═══ SECTION 3D: SEASONAL ATMOSPHERE (ArtMagenta / SakinahGold) ═══
            item { SettingsSectionHeader(stringResource(R.string.settings_section_seasonal), tokens.accentGold) }
            item {
                SettingsSwitchRow(
                    icon = Icons.Outlined.AutoAwesome,
                    accent = tokens.accentGold,
                    title = stringResource(R.string.seasonal_master_title),
                    subtitle = stringResource(R.string.seasonal_master_subtitle),
                    checked = occasionPrefs.masterEnabled,
                    enabled = true,
                    showComingSoonBadge = false,
                    testTag = "settings_seasonal_master_item",
                    switchTestTag = "settings_seasonal_master_switch",
                    onCheckedChange = { viewModel.setSeasonalAtmosphereEnabled(it) }
                )
            }
            if (occasionPrefs.masterEnabled) {
                item {
                    SettingsSwitchRow(
                        icon = Icons.Outlined.PlayArrow,
                        accent = tokens.accentGold,
                        title = stringResource(R.string.seasonal_animations_title),
                        subtitle = stringResource(R.string.seasonal_animations_subtitle),
                        checked = occasionPrefs.animationsEnabled,
                        enabled = true,
                        showComingSoonBadge = false,
                        testTag = "settings_seasonal_animations_item",
                        switchTestTag = "settings_seasonal_animations_switch",
                        onCheckedChange = { viewModel.setSeasonalAnimationsEnabled(it) }
                    )
                }
                item {
                    CompactPrayerToggleRow(
                        label = stringResource(R.string.seasonal_occasion_ramadan),
                        checked = occasionPrefs.ramadanEnabled,
                        testTag = "settings_seasonal_ramadan_switch",
                        onCheckedChange = { viewModel.setSeasonalRamadanEnabled(it) }
                    )
                }
                item {
                    CompactPrayerToggleRow(
                        label = stringResource(R.string.seasonal_occasion_eid_fitr),
                        checked = occasionPrefs.eidFitrEnabled,
                        testTag = "settings_seasonal_eid_fitr_switch",
                        onCheckedChange = { viewModel.setSeasonalEidFitrEnabled(it) }
                    )
                }
                item {
                    CompactPrayerToggleRow(
                        label = stringResource(R.string.seasonal_occasion_eid_adha),
                        checked = occasionPrefs.eidAdhaEnabled,
                        testTag = "settings_seasonal_eid_adha_switch",
                        onCheckedChange = { viewModel.setSeasonalEidAdhaEnabled(it) }
                    )
                }
                item {
                    CompactPrayerToggleRow(
                        label = stringResource(R.string.seasonal_occasion_other),
                        checked = occasionPrefs.otherEnabled,
                        testTag = "settings_seasonal_other_switch",
                        onCheckedChange = { viewModel.setSeasonalOtherEnabled(it) }
                    )
                }
            }

            // ═══ SECTION 4: SECURITY (CreativeViolet) ═══
            item { SettingsSectionHeader(stringResource(R.string.settings_section_security), tokens.accentViolet) }
            item {
                SettingsSwitchRow(
                    icon = Icons.Outlined.Lock,
                    accent = tokens.accentViolet,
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

            // ═══ SECTION 5: NOTIFICATIONS (SignalLime) ═══
            item { SettingsSectionHeader(stringResource(R.string.settings_section_notifications), tokens.accentSuccess) }
            item {
                SettingsSwitchRow(
                    icon = Icons.Outlined.Notifications,
                    accent = tokens.accentSuccess,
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
            if (notificationsEnabled && !canScheduleExact) {
                item {
                    SettingsItemRow(
                        icon = Icons.Outlined.AlarmOn,
                        accent = tokens.accentSuccess,
                        title = stringResource(R.string.settings_exact_alarm_title),
                        subtitle = stringResource(R.string.settings_exact_alarm_notice),
                        showChevron = true,
                        testTag = "settings_exact_alarm_item",
                        onClick = { ExactAlarmHelper.openExactAlarmSettings(context) }
                    )
                }
            }

            // Item 0: Permanent Prayer Times Notification
            item {
                SettingsSwitchRow(
                    icon = Icons.Outlined.NotificationsActive,
                    accent = tokens.accentSuccess,
                    title = stringResource(R.string.settings_ongoing_prayers_title),
                    subtitle = stringResource(R.string.settings_ongoing_prayers_subtitle),
                    checked = ongoingPrayersEnabled,
                    enabled = true,
                    showComingSoonBadge = false,
                    testTag = "settings_ongoing_prayers_item",
                    switchTestTag = "settings_ongoing_prayers_switch",
                    onCheckedChange = { wantEnabled ->
                        if (!wantEnabled) {
                            viewModel.setOngoingPrayersEnabled(false)
                        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            val granted = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.POST_NOTIFICATIONS
                            ) == PackageManager.PERMISSION_GRANTED
                            if (granted) {
                                viewModel.setOngoingPrayersEnabled(true)
                            } else {
                                ongoingPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                        } else {
                            viewModel.setOngoingPrayersEnabled(true)
                        }
                    }
                )
            }

            // Item A: Focus Mode
            item {
                SettingsSwitchRow(
                    icon = Icons.Outlined.DoNotDisturbOn,
                    accent = tokens.accentSuccess,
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
                        accent = tokens.accentSuccess,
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
                    accent = tokens.accentSuccess,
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
                    accent = tokens.accentSuccess,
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
                        accent = tokens.accentSuccess,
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
                        accent = tokens.accentSuccess,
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

            // Item G: Duha Prayer Reminder
            item {
                SettingsSwitchRow(
                    icon = Icons.Outlined.WbSunny,
                    accent = tokens.accentSuccess,
                    title = stringResource(R.string.settings_duha_reminder),
                    subtitle = stringResource(R.string.settings_duha_reminder_subtitle),
                    checked = duhaReminderEnabled,
                    enabled = true,
                    showComingSoonBadge = false,
                    testTag = "settings_duha_reminder_item",
                    switchTestTag = "settings_duha_reminder_switch",
                    onCheckedChange = { wantEnabled ->
                        if (!wantEnabled) {
                            viewModel.setDuhaReminderEnabled(false)
                        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            val granted = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.POST_NOTIFICATIONS
                            ) == PackageManager.PERMISSION_GRANTED
                            if (granted) {
                                viewModel.setDuhaReminderEnabled(true)
                            } else {
                                duhaPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                        } else {
                            viewModel.setDuhaReminderEnabled(true)
                        }
                    }
                )
            }

            // ═══ SECTION 6: GENERAL (SakinahGold) ═══
            item { SettingsSectionHeader(stringResource(R.string.settings_section_general), tokens.accentGold) }
            item {
                val launchShare: () -> Unit = {
                    val sendIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_SUBJECT, shareSubject)
                        putExtra(Intent.EXTRA_TEXT, shareText)
                    }
                    context.startActivity(Intent.createChooser(sendIntent, shareSubject))
                }
                SakinahCard(
                    showPattern = true,
                    patternColor = tokens.accentGold,
                    patternAlpha = if (tokens.isArtMode) 0.08f else 0.04f,
                    accentBorderColor = tokens.accentGold.copy(alpha = 0.6f),
                    onClick = launchShare,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 6.dp)
                        .testTag("settings_share_item")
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
                                icon = Icons.Outlined.Share,
                                tint = tokens.accentGold,
                                size = 42.dp,
                                iconSize = 22.dp
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.share_card_title),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = tokens.accentGold
                                )
                                Text(
                                    text = stringResource(R.string.share_card_body),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = tokens.textSecondary
                                )
                            }
                        }
                        Button(
                            onClick = launchShare,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = tokens.accentGold,
                                contentColor = LogicBlack
                            ),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("settings_share_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Share,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.settings_share_app),
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
            item {
                SettingsItemRow(
                    icon = Icons.Outlined.Info,
                    accent = tokens.accentGold,
                    title = stringResource(R.string.settings_about),
                    showChevron = true,
                    testTag = "settings_about_item",
                    onClick = { showAboutDialog = true }
                )
            }
            item {
                SettingsItemRow(
                    icon = Icons.Outlined.PrivacyTip,
                    accent = tokens.accentGold,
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
                showLocationDialog = true
            },
            onAddCustomLocation = { prefill ->
                customLocationPrefill = prefill.ifBlank { null }
                showCityPicker = false
                showLocationDialog = true
            }
        )
    }

    if (showLocationDialog) {
        ManualLocationDialog(
            initialName = customLocationPrefill ?: userLocation?.name.orEmpty(),
            initialLat = userLocation?.latitude,
            initialLng = userLocation?.longitude,
            onDismiss = {
                showLocationDialog = false
                customLocationPrefill = null
            },
            onConfirm = { lat, lng, name ->
                viewModel.setUserLocation(UserLocation(lat, lng, name))
                showLocationDialog = false
                customLocationPrefill = null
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

    if (showReliabilityDialog) {
        BackgroundReliabilityDialog(
            isBatteryUnrestricted = isBatteryUnrestricted,
            isExactAlarmAllowed = canScheduleExact,
            isNotificationPermissionGranted = isNotifPermissionGranted,
            isFullScreenIntentAllowed = canUseFullScreenIntent,
            isOverlayAllowed = canDrawOverlays,
            lastPrepTriggerMs = lastPrepTriggerMs,
            lastPrepPrayer = lastPrepPrayer,
            lastSalawatTriggerMs = lastSalawatTriggerMs,
            lastAlarmError = lastAlarmError,
            onDismiss = { showReliabilityDialog = false }
        )
    }

    if (showSalawatIntervalSheet) {
        SalawatIntervalBottomSheet(
            selectedMinutes = salawatIntervalMinutes,
            onSelect = { viewModel.setSalawatIntervalMinutes(it) },
            onDismiss = { showSalawatIntervalSheet = false }
        )
    }

    if (showSalawatHoursSheet) {
        SalawatHoursBottomSheet(
            startHour = salawatStartHour,
            endHour = salawatEndHour,
            onSelect = { s, e -> viewModel.setSalawatHours(s, e) },
            onDismiss = { showSalawatHoursSheet = false }
        )
    }

    if (showPrepQiyamLeadSheet) {
        PrepLeadMinutesBottomSheet(
            title = stringResource(R.string.settings_prep_qiyam_lead),
            selectedMinutes = prepQiyamLeadMinutes,
            options = listOf(15, 20, 30, 45, 60),
            testTagPrefix = "prep_qiyam_lead_option",
            onSelect = { viewModel.setPrepQiyamLeadMinutes(it) },
            onDismiss = { showPrepQiyamLeadSheet = false }
        )
    }

    if (showQuranRandomIntervalSheet) {
        PrepLeadMinutesBottomSheet(
            title = stringResource(R.string.quran_random_interval_label),
            selectedMinutes = quranRandomSettings.intervalMinutes,
            options = SettingsRepository.SALAWAT_INTERVAL_OPTIONS,
            testTagPrefix = "quran_random_interval_option",
            onSelect = { viewModel.setQuranRandomIntervalMinutes(it) },
            onDismiss = { showQuranRandomIntervalSheet = false }
        )
    }

    if (showQuranRandomHoursSheet) {
        SalawatHoursBottomSheet(
            startHour = quranRandomSettings.startHour,
            endHour = quranRandomSettings.endHour,
            onSelect = { s, e -> viewModel.setQuranRandomHours(s, e) },
            onDismiss = { showQuranRandomHoursSheet = false }
        )
    }

    if (showQuranReadingModeSheet) {
        ReadingModeBottomSheet(
            prefs = quranReadingPrefs,
            showPageReaderControls = true,
            onSelectMode = { viewModel.setQuranReadingMode(it) },
            onSelectDirection = { viewModel.setQuranPageTurnDirection(it) },
            onToggleAllowRotation = { viewModel.setQuranAllowRotation(it) },
            onToggleAutoTurn = { viewModel.setQuranAutoPageTurnEnabled(it) },
            onSelectAutoTurnSpeed = { viewModel.setQuranAutoPageTurnSeconds(it) },
            onToggleKeepScreenOn = { viewModel.setQuranKeepScreenOn(it) },
            onToggleNightAuto = { viewModel.setQuranNightAutoAtNight(it) },
            onOpenWirdTargetDialog = { showDailyWirdTargetDialog = true },
            onDismiss = { showQuranReadingModeSheet = false }
        )
    }

    if (showDailyWirdTargetDialog) {
        DailyWirdTargetDialog(
            currentUnit = quranReadingPrefs.wirdUnit,
            currentTarget = quranReadingPrefs.wirdTarget,
            onConfirm = { unit, target -> viewModel.setDailyWirdTarget(unit, target) },
            onDismiss = { showDailyWirdTargetDialog = false }
        )
    }

    if (showAutoTurnSpeedSheet) {
        AutoTurnSpeedBottomSheet(
            selectedSeconds = quranReadingPrefs.autoPageTurnSeconds,
            onSelect = { viewModel.setQuranAutoPageTurnSeconds(it) },
            onDismiss = { showAutoTurnSpeedSheet = false }
        )
    }

    if (showAboutDialog) {
        AboutDialog(onDismiss = { showAboutDialog = false })
    }

    if (showPrivacyDialog) {
        PrivacyDialog(onDismiss = { showPrivacyDialog = false })
    }
}

private fun PrayerName.settingsLabelRes(): Int = when (this) {
    PrayerName.FAJR -> R.string.prayer_fajr
    PrayerName.SUNRISE -> R.string.prayer_sunrise
    PrayerName.DHUHR -> R.string.prayer_dhuhr
    PrayerName.ASR -> R.string.prayer_asr
    PrayerName.MAGHRIB -> R.string.prayer_maghrib
    PrayerName.ISHA -> R.string.prayer_isha
}

@Composable
private fun SettingsSectionHeader(
    title: String,
    accent: Color
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 18.dp, bottom = 8.dp, start = 12.dp, end = 12.dp)
    ) {
        Text(
            text = title.uppercase(),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = accent
        )
        Spacer(modifier = Modifier.height(6.dp))
        SakinahSectionDivider(
            color = accent,
            height = 10.dp,
            alpha = 0.55f
        )
    }
}

@Composable
private fun ThemeModeRow(
    selected: ThemeMode,
    accent: Color,
    onSelect: (ThemeMode) -> Unit
) {
    val tokens = SakinahThemeExt.tokens
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically
        ) {
            SakinahIconBadge(
                icon = Icons.Outlined.Palette,
                tint = accent,
                size = 38.dp,
                iconSize = 20.dp
            )
            Spacer(modifier = Modifier.width(14.dp))
            Text(
                text = stringResource(R.string.settings_theme_mode),
                style = MaterialTheme.typography.bodyLarge,
                color = tokens.textPrimary,
                modifier = Modifier.weight(1f)
            )
        }
        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ThemeSwatchOption(
                label = stringResource(R.string.settings_theme_logic),
                swatches = listOf(LogicColors.background, LogicColors.accentCyan, LogicColors.accentLime),
                selected = selected == ThemeMode.LOGIC,
                activeBrush = LogicColors.accentGradient,
                onClick = { onSelect(ThemeMode.LOGIC) },
                testTag = "theme_segment_${ThemeMode.LOGIC.name}",
                modifier = Modifier.weight(1f)
            )
            ThemeSwatchOption(
                label = stringResource(R.string.settings_theme_art),
                swatches = listOf(ArtColors.background, ArtColors.accentMagenta, ArtColors.accentGold),
                selected = selected == ThemeMode.ART,
                activeBrush = ArtColors.accentGradient,
                onClick = { onSelect(ThemeMode.ART) },
                testTag = "theme_segment_${ThemeMode.ART.name}",
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun ThemeSwatchOption(
    label: String,
    swatches: List<Color>,
    selected: Boolean,
    activeBrush: Brush,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    val tokens = SakinahThemeExt.tokens
    val shape = RoundedCornerShape(tokens.cardCornerRadius)
    Surface(
        modifier = modifier
            .heightIn(min = 52.dp)
            .clip(shape)
            .clickable(onClick = onClick)
            .testTag(testTag),
        shape = shape,
        color = Color.Transparent,
        border = if (selected) {
            BorderStroke(1.5.dp, activeBrush)
        } else {
            BorderStroke(1.dp, tokens.cardBorder)
        }
    ) {
        val bgModifier = if (selected) {
            Modifier.background(
                Brush.linearGradient(
                    colors = listOf(
                        swatches.getOrElse(1) { tokens.accentPrimary }.copy(alpha = 0.22f),
                        swatches.getOrElse(2) { tokens.accentSecondary }.copy(alpha = 0.16f)
                    )
                )
            )
        } else {
            Modifier.background(tokens.surfaceVariant.copy(alpha = 0.6f))
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .then(bgModifier)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                swatches.forEach { swatch ->
                    Surface(
                        modifier = Modifier.size(12.dp),
                        shape = CircleShape,
                        color = swatch,
                        border = BorderStroke(0.75.dp, tokens.textSecondary.copy(alpha = 0.45f))
                    ) {}
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) tokens.textPrimary else tokens.textSecondary,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun SettingsItemRow(
    icon: ImageVector,
    accent: Color,
    title: String,
    subtitle: String? = null,
    trailingText: String? = null,
    showChevron: Boolean = false,
    showComingSoonBadge: Boolean = false,
    enabled: Boolean = true,
    testTag: String,
    onClick: (() -> Unit)? = null
) {
    val tokens = SakinahThemeExt.tokens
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
        SakinahIconBadge(
            icon = icon,
            tint = if (enabled) accent else tokens.textSecondary,
            size = 38.dp,
            iconSize = 20.dp
        )
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = if (enabled) tokens.textPrimary else tokens.textSecondary
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.textSecondary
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
                        color = tokens.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.widthIn(max = 148.dp)
                    )
                }
                if (showChevron) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                        contentDescription = null,
                        tint = accent.copy(alpha = 0.7f),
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
    accent: Color,
    title: String,
    subtitle: String? = null,
    checked: Boolean,
    enabled: Boolean,
    showComingSoonBadge: Boolean,
    testTag: String,
    switchTestTag: String,
    onCheckedChange: ((Boolean) -> Unit)?
) {
    val tokens = SakinahThemeExt.tokens
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        SakinahIconBadge(
            icon = icon,
            tint = if (enabled) accent else tokens.textSecondary,
            size = 38.dp,
            iconSize = 20.dp
        )
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge,
                    color = if (enabled) tokens.textPrimary else tokens.textSecondary
                )
                if (showComingSoonBadge) {
                    ComingSoonBadge()
                }
            }
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.textSecondary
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
