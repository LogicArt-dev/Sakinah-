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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.outlined.AccessTime
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.AlarmOn
import androidx.compose.material.icons.outlined.BatteryChargingFull
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material.icons.outlined.DoNotDisturbOn
import androidx.compose.material.icons.outlined.FavoriteBorder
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
import androidx.compose.material.icons.outlined.RecordVoiceOver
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
import com.logicart.sakinah.core.data.prefs.SalawatIntensity
import com.logicart.sakinah.core.data.prefs.UserLocation
import com.logicart.sakinah.core.design.ArtColors
import com.logicart.sakinah.core.design.LogicBlack
import com.logicart.sakinah.core.design.LogicColors
import com.logicart.sakinah.core.design.SakinahThemeExt
import com.logicart.sakinah.core.design.ThemeMode
import com.logicart.sakinah.core.notifications.ExactAlarmHelper
import com.logicart.sakinah.core.notifications.FocusModeHelper
import com.logicart.sakinah.core.notifications.PowerReliabilityHelper
import com.logicart.sakinah.core.security.BiometricAuthManager
import com.logicart.sakinah.core.ui.CityPickerSheet
import com.logicart.sakinah.core.ui.ManualLocationDialog
import com.logicart.sakinah.core.ui.MethodPickerBottomSheet
import com.logicart.sakinah.core.ui.SakinahIconBadge
import com.logicart.sakinah.core.ui.SakinahSectionDivider
import com.logicart.sakinah.core.ui.isArabicLocale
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
    val salawatRemindersEnabled by viewModel.salawatRemindersEnabled.collectAsStateWithLifecycle()
    val salawatIntensity by viewModel.salawatIntensity.collectAsStateWithLifecycle()
    val salawatStartHour by viewModel.salawatStartHour.collectAsStateWithLifecycle()
    val salawatEndHour by viewModel.salawatEndHour.collectAsStateWithLifecycle()
    val prepRemindersEnabled by viewModel.prepRemindersEnabled.collectAsStateWithLifecycle()
    val prepFajrEnabled by viewModel.prepFajrEnabled.collectAsStateWithLifecycle()
    val prepDhuhrEnabled by viewModel.prepDhuhrEnabled.collectAsStateWithLifecycle()
    val prepAsrEnabled by viewModel.prepAsrEnabled.collectAsStateWithLifecycle()
    val prepMaghribEnabled by viewModel.prepMaghribEnabled.collectAsStateWithLifecycle()
    val prepIshaEnabled by viewModel.prepIshaEnabled.collectAsStateWithLifecycle()
    val prepQiyamEnabled by viewModel.prepQiyamEnabled.collectAsStateWithLifecycle()
    val prepLeadMinutes by viewModel.prepLeadMinutes.collectAsStateWithLifecycle()
    val prepQiyamLeadMinutes by viewModel.prepQiyamLeadMinutes.collectAsStateWithLifecycle()
    val reminderAudioEnabled by viewModel.reminderAudioEnabled.collectAsStateWithLifecycle()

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
    val adhanTestSnackbarMsg = stringResource(R.string.settings_adhan_test_now_snackbar)
    val reminderTestSnackbarMsg = stringResource(R.string.settings_reminder_test_snackbar)

    var showMethodSheet by remember { mutableStateOf(false) }
    var showMadhabSheet by remember { mutableStateOf(false) }
    var showCityPicker by remember { mutableStateOf(false) }
    var showLocationDialog by remember { mutableStateOf(false) }
    val isArabic = isArabicLocale()
    var showLanguageSheet by remember { mutableStateOf(false) }
    var showPreAdhanSheet by remember { mutableStateOf(false) }
    var showVolumeSheet by remember { mutableStateOf(false) }
    var showFocusPermissionDialog by remember { mutableStateOf(false) }
    var showFocusDurationSheet by remember { mutableStateOf(false) }
    var showDhikrTimeDialog by remember { mutableStateOf(false) }
    var showReliabilityDialog by remember { mutableStateOf(false) }
    var showSalawatIntensitySheet by remember { mutableStateOf(false) }
    var showSalawatHoursSheet by remember { mutableStateOf(false) }
    var showPrepLeadSheet by remember { mutableStateOf(false) }
    var showPrepQiyamLeadSheet by remember { mutableStateOf(false) }
    var showAboutDialog by remember { mutableStateOf(false) }
    var showPrivacyDialog by remember { mutableStateOf(false) }
    var biometricDialogMessageRes by remember { mutableStateOf<Int?>(null) }

    var canScheduleExact by remember {
        mutableStateOf(ExactAlarmHelper.canScheduleExact(context))
    }
    var isBatteryUnrestricted by remember {
        mutableStateOf(PowerReliabilityHelper.isIgnoringBatteryOptimizations(context))
    }

    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                canScheduleExact = ExactAlarmHelper.canScheduleExact(context)
                isBatteryUnrestricted = PowerReliabilityHelper.isIgnoringBatteryOptimizations(context)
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
                    trailingText = userLocation?.name
                        ?: stringResource(R.string.settings_location_not_set),
                    showChevron = true,
                    testTag = "settings_location_item",
                    onClick = { showCityPicker = true }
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

            // ═══ SECTION 3: AUDIO (SakinahOrange) ═══
            item { SettingsSectionHeader(stringResource(R.string.settings_section_audio), tokens.accentWarm) }
            item {
                SettingsSwitchRow(
                    icon = Icons.Outlined.MusicNote,
                    accent = tokens.accentWarm,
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
                    accent = tokens.accentWarm,
                    title = stringResource(R.string.settings_adhan_test),
                    showChevron = true,
                    enabled = true,
                    testTag = "settings_adhan_test_item",
                    onClick = { viewModel.testAdhanSound(context) }
                )
            }
            item {
                SettingsItemRow(
                    icon = Icons.Outlined.Campaign,
                    accent = tokens.accentWarm,
                    title = stringResource(R.string.settings_adhan_test_now),
                    subtitle = stringResource(R.string.settings_adhan_test_now_subtitle),
                    showChevron = true,
                    enabled = true,
                    testTag = "settings_adhan_test_now_item",
                    onClick = {
                        viewModel.testAdhanNow(context)
                        coroutineScope.launch {
                            snackbarHostState.showSnackbar(adhanTestSnackbarMsg)
                        }
                    }
                )
            }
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
                val reliabilityOk = isBatteryUnrestricted && canScheduleExact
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
                    val intensityLabelRes = when (salawatIntensity) {
                        SalawatIntensity.LOW -> R.string.settings_salawat_intensity_low
                        SalawatIntensity.MEDIUM -> R.string.settings_salawat_intensity_medium
                        SalawatIntensity.HIGH -> R.string.settings_salawat_intensity_high
                    }
                    SettingsItemRow(
                        icon = Icons.Outlined.Schedule,
                        accent = tokens.accentGold,
                        title = stringResource(R.string.settings_salawat_intensity),
                        trailingText = stringResource(intensityLabelRes),
                        showChevron = true,
                        testTag = "settings_salawat_intensity_item",
                        onClick = { showSalawatIntensitySheet = true }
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
                item {
                    SettingsItemRow(
                        icon = Icons.Outlined.PlayArrow,
                        accent = tokens.accentGold,
                        title = stringResource(R.string.settings_salawat_test),
                        showChevron = true,
                        testTag = "settings_salawat_test_item",
                        onClick = {
                            viewModel.testSalawatReminder(context)
                            coroutineScope.launch {
                                snackbarHostState.showSnackbar(reminderTestSnackbarMsg)
                            }
                        }
                    )
                }
            }

            item {
                SettingsSwitchRow(
                    icon = Icons.Outlined.NotificationsActive,
                    accent = tokens.accentGold,
                    title = stringResource(R.string.settings_prep_title),
                    subtitle = stringResource(R.string.settings_prep_subtitle),
                    checked = prepRemindersEnabled,
                    enabled = true,
                    showComingSoonBadge = false,
                    testTag = "settings_prep_reminders_item",
                    switchTestTag = "settings_prep_reminders_switch",
                    onCheckedChange = { viewModel.setPrepRemindersEnabled(it) }
                )
            }
            if (prepRemindersEnabled) {
                item {
                    SettingsItemRow(
                        icon = Icons.Outlined.Alarm,
                        accent = tokens.accentGold,
                        title = stringResource(R.string.settings_prep_lead_minutes),
                        trailingText = stringResource(
                            R.string.settings_pre_adhan_minutes_value,
                            prepLeadMinutes
                        ),
                        showChevron = true,
                        testTag = "settings_prep_lead_minutes_item",
                        onClick = { showPrepLeadSheet = true }
                    )
                }
                item {
                    CompactPrayerToggleRow(
                        label = stringResource(R.string.prayer_fajr),
                        checked = prepFajrEnabled,
                        testTag = "settings_prep_fajr_switch",
                        onCheckedChange = { viewModel.setPrepFajrEnabled(it) }
                    )
                }
                item {
                    CompactPrayerToggleRow(
                        label = stringResource(R.string.settings_prep_dhuhr_jumuah),
                        checked = prepDhuhrEnabled,
                        testTag = "settings_prep_dhuhr_switch",
                        onCheckedChange = { viewModel.setPrepDhuhrEnabled(it) }
                    )
                }
                item {
                    CompactPrayerToggleRow(
                        label = stringResource(R.string.prayer_asr),
                        checked = prepAsrEnabled,
                        testTag = "settings_prep_asr_switch",
                        onCheckedChange = { viewModel.setPrepAsrEnabled(it) }
                    )
                }
                item {
                    CompactPrayerToggleRow(
                        label = stringResource(R.string.prayer_maghrib),
                        checked = prepMaghribEnabled,
                        testTag = "settings_prep_maghrib_switch",
                        onCheckedChange = { viewModel.setPrepMaghribEnabled(it) }
                    )
                }
                item {
                    CompactPrayerToggleRow(
                        label = stringResource(R.string.prayer_isha),
                        checked = prepIshaEnabled,
                        testTag = "settings_prep_isha_switch",
                        onCheckedChange = { viewModel.setPrepIshaEnabled(it) }
                    )
                }
                item {
                    CompactPrayerToggleRow(
                        label = stringResource(R.string.settings_prep_qiyam),
                        checked = prepQiyamEnabled,
                        testTag = "settings_prep_qiyam_switch",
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
                    SettingsSwitchRow(
                        icon = Icons.Outlined.RecordVoiceOver,
                        accent = tokens.accentGold,
                        title = stringResource(R.string.settings_reminder_audio_toggle),
                        subtitle = stringResource(R.string.settings_reminder_audio_subtitle),
                        checked = reminderAudioEnabled,
                        enabled = true,
                        showComingSoonBadge = false,
                        testTag = "settings_reminder_audio_item",
                        switchTestTag = "settings_reminder_audio_switch",
                        onCheckedChange = { viewModel.setReminderAudioEnabled(it) }
                    )
                }
                item {
                    SettingsItemRow(
                        icon = Icons.Outlined.PlayArrow,
                        accent = tokens.accentGold,
                        title = stringResource(R.string.settings_prep_test),
                        showChevron = true,
                        testTag = "settings_prep_test_item",
                        onClick = {
                            viewModel.testPrepReminder(context)
                            coroutineScope.launch {
                                snackbarHostState.showSnackbar(reminderTestSnackbarMsg)
                            }
                        }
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
            item {
                SettingsSwitchRow(
                    icon = Icons.Outlined.NotificationsActive,
                    accent = tokens.accentSuccess,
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
                        accent = tokens.accentSuccess,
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
                        accent = tokens.accentSuccess,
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

            // ═══ SECTION 6: GENERAL (SakinahGold) ═══
            item { SettingsSectionHeader(stringResource(R.string.settings_section_general), tokens.accentGold) }
            item {
                SettingsItemRow(
                    icon = Icons.Outlined.Share,
                    accent = tokens.accentGold,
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
                showCityPicker = false
                showLocationDialog = true
            }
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

    if (showReliabilityDialog) {
        BackgroundReliabilityDialog(
            isBatteryUnrestricted = isBatteryUnrestricted,
            isExactAlarmAllowed = canScheduleExact,
            onDismiss = { showReliabilityDialog = false }
        )
    }

    if (showSalawatIntensitySheet) {
        SalawatIntensityBottomSheet(
            selected = salawatIntensity,
            onSelect = { viewModel.setSalawatIntensity(it) },
            onDismiss = { showSalawatIntensitySheet = false }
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

    if (showPrepLeadSheet) {
        PrepLeadMinutesBottomSheet(
            title = stringResource(R.string.settings_prep_lead_minutes),
            selectedMinutes = prepLeadMinutes,
            options = listOf(5, 10, 15, 20, 30, 45),
            testTagPrefix = "prep_lead_option",
            onSelect = { viewModel.setPrepLeadMinutes(it) },
            onDismiss = { showPrepLeadSheet = false }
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

    if (showAboutDialog) {
        AboutDialog(onDismiss = { showAboutDialog = false })
    }

    if (showPrivacyDialog) {
        PrivacyDialog(onDismiss = { showPrivacyDialog = false })
    }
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
