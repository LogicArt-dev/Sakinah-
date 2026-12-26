package com.logicart.sakinah.feature.settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.NightsStay
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.VolumeUp
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material.icons.outlined.DoNotDisturbOn
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Radio
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.ui.platform.LocalContext
import com.logicart.sakinah.R
import com.logicart.sakinah.core.data.prefs.EidAdhaTakbeerFrequency
import com.logicart.sakinah.core.data.prefs.SettingsRepository
import com.logicart.sakinah.core.design.SakinahThemeExt
import com.logicart.sakinah.core.notifications.FocusModeHelper
import com.logicart.sakinah.core.ui.SakinahCard
import com.logicart.sakinah.core.ui.SakinahIconBadge
import com.logicart.sakinah.core.ui.isArabicLocale
import com.logicart.sakinah.core.utils.IslamicDateHelper

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun RamadanSettingsScreen(
    onBack: () -> Unit,
    onOpenImsakiyya: () -> Unit,
    viewModel: RamadanSettingsViewModel = hiltViewModel()
) {
    val autoMode by viewModel.ramadanModeAuto.collectAsStateWithLifecycle()
    val manualForce by viewModel.ramadanManualForce.collectAsStateWithLifecycle()
    val iftarNotif by viewModel.ramadanIftarNotifEnabled.collectAsStateWithLifecycle()
    val iftarCannon by viewModel.ramadanIftarCannonEnabled.collectAsStateWithLifecycle()
    val iftarDua by viewModel.ramadanIftarDuaEnabled.collectAsStateWithLifecycle()
    val imsakEnabled by viewModel.ramadanImsakEnabled.collectAsStateWithLifecycle()
    val imsakMinutes by viewModel.ramadanImsakMinutesBefore.collectAsStateWithLifecycle()
    val qiyamEnabled by viewModel.ramadanQiyamEnabled.collectAsStateWithLifecycle()
    val qiyamAfterIsha by viewModel.ramadanQiyamAfterIshaMinutes.collectAsStateWithLifecycle()
    val qiyamDndEnabled by viewModel.ramadanQiyamDndEnabled.collectAsStateWithLifecycle()
    val qiyamDndOffset by viewModel.ramadanQiyamDndOffsetMinutes.collectAsStateWithLifecycle()
    val qiyamDndDuration by viewModel.ramadanQiyamDndDurationMinutes.collectAsStateWithLifecycle()
    val tawashihFajr by viewModel.ramadanTawashihFajrEnabled.collectAsStateWithLifecycle()
    val tawashihMaghrib by viewModel.ramadanTawashihMaghribEnabled.collectAsStateWithLifecycle()
    val tawashihAfterAdhan by viewModel.ramadanTawashihAfterAdhan.collectAsStateWithLifecycle()
    val eidFitrTakbeer by viewModel.eidFitrTakbeerEnabled.collectAsStateWithLifecycle()
    val eidAdhaTakbeer by viewModel.eidAdhaTakbeerEnabled.collectAsStateWithLifecycle()
    val eidAdhaFreq by viewModel.eidAdhaTakbeerFrequency.collectAsStateWithLifecycle()
    val radioSettings by viewModel.radioSettings.collectAsStateWithLifecycle()
    val hijriOffset by viewModel.hijriDayOffset.collectAsStateWithLifecycle()
    val showCalendar by viewModel.showCalendarOnHome.collectAsStateWithLifecycle()
    val isActiveNow by viewModel.isRamadanActiveNow.collectAsStateWithLifecycle()

    val context = LocalContext.current
    val tokens = SakinahThemeExt.tokens
    val isArabic = isArabicLocale()
    val accent = tokens.accentGold

    var showImsakSheet by remember { mutableStateOf(false) }
    var showQiyamSheet by remember { mutableStateOf(false) }
    var showQiyamDndOffsetSheet by remember { mutableStateOf(false) }
    var showQiyamDndDurationSheet by remember { mutableStateOf(false) }
    var showRadioDurationSheet by remember { mutableStateOf(false) }
    var showFocusPermissionDialog by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = tokens.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.ramadan_settings_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = tokens.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("ramadan_settings_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.back),
                            tint = tokens.textPrimary
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = tokens.background
                )
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 36.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // ═══ CARD 1: STATUS & IMSAKIYYA SHORTCUT ═══
                item {
                    SakinahCard(
                        showPattern = true,
                        patternColor = accent,
                        accentBorderColor = accent.copy(alpha = 0.55f),
                        onClick = onOpenImsakiyya,
                        modifier = Modifier.testTag("ramadan_settings_open_imsakiyya")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            SakinahIconBadge(
                                icon = Icons.Outlined.NightsStay,
                                tint = accent,
                                size = 44.dp,
                                iconSize = 22.dp
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.ramadan_imsakiyya_title),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = accent
                                )
                                Text(
                                    text = stringResource(
                                        if (isActiveNow) R.string.ramadan_status_active_now
                                        else R.string.ramadan_status_inactive_now
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = tokens.textSecondary
                                )
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }

                // ═══ CARD 2: ACTIVATION ═══
                item {
                    SakinahCard(accentBorderColor = accent.copy(alpha = 0.35f)) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            RamadanToggleRow(
                                title = stringResource(R.string.ramadan_auto_mode),
                                subtitle = stringResource(R.string.ramadan_auto_mode_subtitle),
                                checked = autoMode,
                                testTag = "ramadan_auto_switch",
                                onCheckedChange = { viewModel.setRamadanModeAuto(it) }
                            )
                            HorizontalDivider(color = tokens.cardBorder)
                            RamadanToggleRow(
                                title = stringResource(R.string.ramadan_manual_mode),
                                subtitle = stringResource(R.string.ramadan_manual_mode_subtitle),
                                checked = manualForce,
                                testTag = "ramadan_manual_switch",
                                onCheckedChange = { viewModel.setRamadanManualForce(it) }
                            )
                        }
                    }
                }

                // ═══ CARD 3: IFTAR & CANNON ═══
                item {
                    SakinahCard(accentBorderColor = tokens.accentMagenta.copy(alpha = 0.38f)) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                SakinahIconBadge(
                                    icon = Icons.Outlined.VolumeUp,
                                    tint = tokens.accentMagenta,
                                    size = 38.dp,
                                    iconSize = 20.dp
                                )
                                Text(
                                    text = stringResource(R.string.ramadan_iftar_section_title),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = tokens.textPrimary
                                )
                            }
                            RamadanToggleRow(
                                title = stringResource(R.string.ramadan_iftar_notif),
                                subtitle = stringResource(R.string.ramadan_iftar_notif_subtitle),
                                checked = iftarNotif,
                                testTag = "ramadan_iftar_notif_switch",
                                onCheckedChange = { viewModel.setRamadanIftarNotifEnabled(it) }
                            )
                            HorizontalDivider(color = tokens.cardBorder)
                            RamadanToggleRow(
                                title = stringResource(R.string.ramadan_iftar_cannon),
                                subtitle = stringResource(R.string.ramadan_iftar_cannon_subtitle),
                                checked = iftarCannon,
                                testTag = "ramadan_iftar_cannon_switch",
                                onCheckedChange = { viewModel.setRamadanIftarCannonEnabled(it) }
                            )
                            HorizontalDivider(color = tokens.cardBorder)
                            RamadanToggleRow(
                                title = stringResource(R.string.ramadan_iftar_dua_title),
                                subtitle = stringResource(R.string.ramadan_iftar_dua_subtitle),
                                checked = iftarDua,
                                testTag = "ramadan_iftar_dua_switch",
                                onCheckedChange = { viewModel.setRamadanIftarDuaEnabled(it) }
                            )
                        }
                    }
                }

                // ═══ CARD 4: IMSAK & SUHOOR ═══
                item {
                    SakinahCard(accentBorderColor = tokens.accentCyan.copy(alpha = 0.38f)) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                SakinahIconBadge(
                                    icon = Icons.Outlined.Schedule,
                                    tint = tokens.accentCyan,
                                    size = 38.dp,
                                    iconSize = 20.dp
                                )
                                Text(
                                    text = stringResource(R.string.ramadan_imsak_label),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = tokens.textPrimary
                                )
                            }
                            RamadanToggleRow(
                                title = stringResource(R.string.ramadan_imsak_toggle),
                                subtitle = stringResource(R.string.ramadan_imsak_toggle_subtitle),
                                checked = imsakEnabled,
                                testTag = "ramadan_imsak_switch",
                                onCheckedChange = { viewModel.setRamadanImsakEnabled(it) }
                            )
                            AnimatedVisibility(visible = imsakEnabled) {
                                Column {
                                    HorizontalDivider(color = tokens.cardBorder)
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 52.dp)
                                            .clickable { showImsakSheet = true }
                                            .padding(vertical = 8.dp)
                                            .testTag("ramadan_imsak_minutes_item"),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = stringResource(R.string.ramadan_imsak_minutes_label),
                                            style = MaterialTheme.typography.bodyLarge,
                                            color = tokens.textPrimary,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Text(
                                            text = stringResource(R.string.settings_pre_adhan_minutes_value, imsakMinutes),
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = tokens.accentCyan
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // ═══ CARD 5: RAMADAN QIYAM ═══
                item {
                    SakinahCard(accentBorderColor = tokens.accentViolet.copy(alpha = 0.38f)) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                SakinahIconBadge(
                                    icon = Icons.Outlined.Notifications,
                                    tint = tokens.accentViolet,
                                    size = 38.dp,
                                    iconSize = 20.dp
                                )
                                Text(
                                    text = stringResource(R.string.ramadan_qiyam_title),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = tokens.textPrimary
                                )
                            }
                            RamadanToggleRow(
                                title = stringResource(R.string.ramadan_qiyam_toggle),
                                subtitle = stringResource(R.string.ramadan_qiyam_toggle_subtitle),
                                checked = qiyamEnabled,
                                testTag = "ramadan_qiyam_switch",
                                onCheckedChange = { viewModel.setRamadanQiyamEnabled(it) }
                            )
                            AnimatedVisibility(visible = qiyamEnabled) {
                                Column {
                                    HorizontalDivider(color = tokens.cardBorder)
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 52.dp)
                                            .clickable { showQiyamSheet = true }
                                            .padding(vertical = 8.dp)
                                            .testTag("ramadan_qiyam_minutes_item"),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = stringResource(R.string.ramadan_qiyam_minutes_label),
                                            style = MaterialTheme.typography.bodyLarge,
                                            color = tokens.textPrimary,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Text(
                                            text = stringResource(R.string.settings_pre_adhan_minutes_value, qiyamAfterIsha),
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = tokens.accentViolet
                                        )
                                    }
                                }
                            }
                            HorizontalDivider(color = tokens.cardBorder)
                            RamadanToggleRow(
                                title = stringResource(R.string.ramadan_qiyam_dnd_title),
                                subtitle = stringResource(R.string.ramadan_qiyam_dnd_subtitle),
                                checked = qiyamDndEnabled,
                                testTag = "ramadan_qiyam_dnd_switch",
                                onCheckedChange = { wantEnabled ->
                                    if (!wantEnabled) {
                                        viewModel.setRamadanQiyamDndEnabled(false)
                                    } else if (!FocusModeHelper.hasPermission(context)) {
                                        showFocusPermissionDialog = true
                                    } else {
                                        viewModel.setRamadanQiyamDndEnabled(true)
                                    }
                                }
                            )
                            AnimatedVisibility(visible = qiyamDndEnabled) {
                                Column {
                                    HorizontalDivider(color = tokens.cardBorder)
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 52.dp)
                                            .clickable { showQiyamDndOffsetSheet = true }
                                            .padding(vertical = 8.dp)
                                            .testTag("ramadan_qiyam_dnd_offset_item"),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = stringResource(R.string.ramadan_qiyam_dnd_offset_label),
                                            style = MaterialTheme.typography.bodyLarge,
                                            color = tokens.textPrimary,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Text(
                                            text = stringResource(R.string.settings_pre_adhan_minutes_value, qiyamDndOffset),
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = tokens.accentViolet
                                        )
                                    }
                                    HorizontalDivider(color = tokens.cardBorder)
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 52.dp)
                                            .clickable { showQiyamDndDurationSheet = true }
                                            .padding(vertical = 8.dp)
                                            .testTag("ramadan_qiyam_dnd_duration_item"),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = stringResource(R.string.ramadan_qiyam_dnd_duration_label),
                                            style = MaterialTheme.typography.bodyLarge,
                                            color = tokens.textPrimary,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Text(
                                            text = stringResource(R.string.settings_pre_adhan_minutes_value, qiyamDndDuration),
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = tokens.accentViolet
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // ═══ CARD 5B: RAMADAN TAWASHIH ═══
                item {
                    SakinahCard(accentBorderColor = accent.copy(alpha = 0.38f)) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                SakinahIconBadge(
                                    icon = Icons.Outlined.GraphicEq,
                                    tint = accent,
                                    size = 38.dp,
                                    iconSize = 20.dp
                                )
                                Text(
                                    text = stringResource(R.string.ramadan_tawashih_title),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = tokens.textPrimary
                                )
                            }
                            RamadanToggleRow(
                                title = stringResource(R.string.ramadan_tawashih_fajr),
                                subtitle = if (viewModel.hasTawashihFajrAsset) {
                                    stringResource(R.string.ramadan_tawashih_fajr_subtitle)
                                } else {
                                    "${stringResource(R.string.ramadan_tawashih_fajr_subtitle)} (${stringResource(R.string.audio_asset_not_available)})"
                                },
                                checked = tawashihFajr,
                                testTag = "ramadan_tawashih_fajr_switch",
                                onCheckedChange = { viewModel.setRamadanTawashihFajrEnabled(it) }
                            )
                            HorizontalDivider(color = tokens.cardBorder)
                            RamadanToggleRow(
                                title = stringResource(R.string.ramadan_tawashih_maghrib),
                                subtitle = if (viewModel.hasTawashihMaghribAsset) {
                                    stringResource(R.string.ramadan_tawashih_maghrib_subtitle)
                                } else {
                                    "${stringResource(R.string.ramadan_tawashih_maghrib_subtitle)} (${stringResource(R.string.audio_asset_not_available)})"
                                },
                                checked = tawashihMaghrib,
                                testTag = "ramadan_tawashih_maghrib_switch",
                                onCheckedChange = { viewModel.setRamadanTawashihMaghribEnabled(it) }
                            )
                            HorizontalDivider(color = tokens.cardBorder)
                            RamadanToggleRow(
                                title = stringResource(R.string.ramadan_tawashih_after_adhan),
                                subtitle = stringResource(R.string.ramadan_tawashih_after_adhan_subtitle),
                                checked = tawashihAfterAdhan,
                                testTag = "ramadan_tawashih_after_adhan_switch",
                                onCheckedChange = { viewModel.setRamadanTawashihAfterAdhan(it) }
                            )
                        }
                    }
                }

                // ═══ CARD 5C: EID TAKBEER ALERTS ═══
                item {
                    SakinahCard(accentBorderColor = tokens.accentSuccess.copy(alpha = 0.38f)) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                SakinahIconBadge(
                                    icon = Icons.Outlined.Notifications,
                                    tint = tokens.accentSuccess,
                                    size = 38.dp,
                                    iconSize = 20.dp
                                )
                                Text(
                                    text = stringResource(R.string.eid_takbeer_section_title),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = tokens.textPrimary
                                )
                            }
                            RamadanToggleRow(
                                title = stringResource(R.string.eid_fitr_takbeer_title),
                                subtitle = stringResource(R.string.eid_fitr_takbeer_subtitle),
                                checked = eidFitrTakbeer,
                                testTag = "eid_fitr_takbeer_switch",
                                onCheckedChange = { viewModel.setEidFitrTakbeerEnabled(it) }
                            )
                            HorizontalDivider(color = tokens.cardBorder)
                            RamadanToggleRow(
                                title = stringResource(R.string.eid_adha_takbeer_title),
                                subtitle = stringResource(R.string.eid_adha_takbeer_setting_subtitle),
                                checked = eidAdhaTakbeer,
                                testTag = "eid_adha_takbeer_switch",
                                onCheckedChange = { viewModel.setEidAdhaTakbeerEnabled(it) }
                            )
                            AnimatedVisibility(visible = eidAdhaTakbeer) {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    HorizontalDivider(color = tokens.cardBorder)
                                    Text(
                                        text = stringResource(R.string.eid_adha_frequency_label),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = tokens.textPrimary
                                    )
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        val freqs = listOf(
                                            EidAdhaTakbeerFrequency.AFTER_EACH_PRAYER to R.string.eid_freq_after_prayer,
                                            EidAdhaTakbeerFrequency.EVERY_2_HOURS to R.string.eid_freq_every_2_hours,
                                            EidAdhaTakbeerFrequency.ONCE_DAILY to R.string.eid_freq_once_daily
                                        )
                                        freqs.forEach { (freq, labelRes) ->
                                            FilterChip(
                                                selected = eidAdhaFreq == freq,
                                                onClick = { viewModel.setEidAdhaTakbeerFrequency(freq) },
                                                label = { Text(stringResource(labelRes)) },
                                                colors = FilterChipDefaults.filterChipColors(
                                                    selectedContainerColor = tokens.accentSuccess.copy(alpha = 0.2f),
                                                    selectedLabelColor = tokens.accentSuccess
                                                ),
                                                modifier = Modifier
                                                    .heightIn(min = 48.dp)
                                                    .testTag("eid_adha_freq_${freq.name}")
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // ═══ CARD 5D: AUTO-PLAY QURAN RADIO IN RAMADAN ═══
                item {
                    SakinahCard(accentBorderColor = tokens.accentCyan.copy(alpha = 0.38f)) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                SakinahIconBadge(
                                    icon = Icons.Outlined.Radio,
                                    tint = tokens.accentCyan,
                                    size = 38.dp,
                                    iconSize = 20.dp
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stringResource(R.string.radio_ramadan_section_title),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = tokens.textPrimary
                                    )
                                    if (!viewModel.hasRadioTracks) {
                                        Text(
                                            text = stringResource(R.string.radio_empty_state),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = tokens.textSecondary
                                        )
                                    }
                                }
                            }
                            RamadanToggleRow(
                                title = stringResource(R.string.radio_ramadan_fajr_title),
                                subtitle = stringResource(R.string.radio_ramadan_fajr_subtitle),
                                checked = radioSettings.ramadanFajrEnabled,
                                testTag = "ramadan_radio_fajr_switch",
                                onCheckedChange = { viewModel.setRadioRamadanFajrEnabled(it) }
                            )
                            HorizontalDivider(color = tokens.cardBorder)
                            RamadanToggleRow(
                                title = stringResource(R.string.radio_ramadan_maghrib_title),
                                subtitle = stringResource(R.string.radio_ramadan_maghrib_subtitle),
                                checked = radioSettings.ramadanMaghribEnabled,
                                testTag = "ramadan_radio_maghrib_switch",
                                onCheckedChange = { viewModel.setRadioRamadanMaghribEnabled(it) }
                            )
                            AnimatedVisibility(visible = radioSettings.ramadanFajrEnabled || radioSettings.ramadanMaghribEnabled) {
                                Column {
                                    HorizontalDivider(color = tokens.cardBorder)
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 52.dp)
                                            .clickable { showRadioDurationSheet = true }
                                            .padding(vertical = 8.dp)
                                            .testTag("ramadan_radio_duration_item"),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = stringResource(R.string.radio_ramadan_duration_label),
                                            style = MaterialTheme.typography.bodyLarge,
                                            color = tokens.textPrimary,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Text(
                                            text = stringResource(
                                                R.string.settings_pre_adhan_minutes_value,
                                                radioSettings.ramadanDurationMinutes
                                            ),
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = tokens.accentCyan
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // ═══ CARD 6: HIJRI CALENDAR & SIGHTING ADJUSTMENT ═══
                item {
                    val previewHijri = IslamicDateHelper.formatHijri(
                        dayOffset = hijriOffset,
                        isArabic = isArabic
                    )
                    SakinahCard(accentBorderColor = accent.copy(alpha = 0.35f)) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                SakinahIconBadge(
                                    icon = Icons.Outlined.CalendarMonth,
                                    tint = accent,
                                    size = 38.dp,
                                    iconSize = 20.dp
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stringResource(R.string.calendar_settings_title),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = tokens.textPrimary
                                    )
                                    Text(
                                        text = previewHijri,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = accent
                                    )
                                }
                            }
                            RamadanToggleRow(
                                title = stringResource(R.string.calendar_show_on_home),
                                subtitle = stringResource(R.string.calendar_show_on_home_subtitle),
                                checked = showCalendar,
                                testTag = "calendar_show_home_switch",
                                onCheckedChange = { viewModel.setShowCalendarOnHome(it) }
                            )
                            HorizontalDivider(color = tokens.cardBorder)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 52.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stringResource(R.string.calendar_hijri_offset),
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = tokens.textPrimary
                                    )
                                    Text(
                                        text = stringResource(R.string.calendar_hijri_offset_subtitle),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = tokens.textSecondary
                                    )
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    IconButton(
                                        onClick = { viewModel.setHijriDayOffset((hijriOffset - 1).coerceAtLeast(-2)) },
                                        enabled = hijriOffset > -2,
                                        modifier = Modifier.testTag("hijri_offset_minus")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Remove,
                                            contentDescription = stringResource(R.string.calendar_hijri_offset_minus),
                                            tint = if (hijriOffset > -2) accent else tokens.textSecondary
                                        )
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = accent.copy(alpha = 0.14f),
                                        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f))
                                    ) {
                                        val offsetText = if (hijriOffset > 0) "+$hijriOffset" else hijriOffset.toString()
                                        Text(
                                            text = offsetText,
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = accent,
                                            modifier = Modifier
                                                .padding(horizontal = 10.dp, vertical = 4.dp)
                                                .testTag("hijri_offset_value")
                                        )
                                    }
                                    IconButton(
                                        onClick = { viewModel.setHijriDayOffset((hijriOffset + 1).coerceAtMost(2)) },
                                        enabled = hijriOffset < 2,
                                        modifier = Modifier.testTag("hijri_offset_plus")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Add,
                                            contentDescription = stringResource(R.string.calendar_hijri_offset_plus),
                                            tint = if (hijriOffset < 2) accent else tokens.textSecondary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showImsakSheet) {
        PrepLeadMinutesBottomSheet(
            title = stringResource(R.string.ramadan_imsak_minutes_label),
            selectedMinutes = imsakMinutes,
            options = SettingsRepository.RAMADAN_IMSAK_OPTIONS,
            testTagPrefix = "ramadan_imsak_option",
            onSelect = { viewModel.setRamadanImsakMinutesBefore(it) },
            onDismiss = { showImsakSheet = false }
        )
    }

    if (showQiyamSheet) {
        PrepLeadMinutesBottomSheet(
            title = stringResource(R.string.ramadan_qiyam_minutes_label),
            selectedMinutes = qiyamAfterIsha,
            options = SettingsRepository.RAMADAN_QIYAM_OPTIONS,
            testTagPrefix = "ramadan_qiyam_option",
            onSelect = { viewModel.setRamadanQiyamAfterIshaMinutes(it) },
            onDismiss = { showQiyamSheet = false }
        )
    }

    if (showQiyamDndOffsetSheet) {
        PrepLeadMinutesBottomSheet(
            title = stringResource(R.string.ramadan_qiyam_dnd_offset_label),
            selectedMinutes = qiyamDndOffset,
            options = SettingsRepository.RAMADAN_QIYAM_OPTIONS,
            testTagPrefix = "ramadan_qiyam_dnd_offset_option",
            onSelect = { viewModel.setRamadanQiyamDndOffsetMinutes(it) },
            onDismiss = { showQiyamDndOffsetSheet = false }
        )
    }

    if (showQiyamDndDurationSheet) {
        PrepLeadMinutesBottomSheet(
            title = stringResource(R.string.ramadan_qiyam_dnd_duration_label),
            selectedMinutes = qiyamDndDuration,
            options = SettingsRepository.RAMADAN_QIYAM_DND_DURATION_OPTIONS,
            testTagPrefix = "ramadan_qiyam_dnd_duration_option",
            onSelect = { viewModel.setRamadanQiyamDndDurationMinutes(it) },
            onDismiss = { showQiyamDndDurationSheet = false }
        )
    }

    if (showRadioDurationSheet) {
        PrepLeadMinutesBottomSheet(
            title = stringResource(R.string.radio_ramadan_duration_label),
            selectedMinutes = radioSettings.ramadanDurationMinutes,
            options = SettingsRepository.RADIO_SLEEP_TIMER_OPTIONS,
            testTagPrefix = "ramadan_radio_duration_option",
            onSelect = { viewModel.setRadioRamadanDurationMinutes(it) },
            onDismiss = { showRadioDurationSheet = false }
        )
    }

    if (showFocusPermissionDialog) {
        FocusModePermissionDialog(
            onOpenSettings = { FocusModeHelper.openPermissionSettings(context) },
            onDismiss = { showFocusPermissionDialog = false }
        )
    }
}

@Composable
private fun RamadanToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    testTag: String,
    onCheckedChange: (Boolean) -> Unit
) {
    val tokens = SakinahThemeExt.tokens
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = tokens.textPrimary
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = tokens.textSecondary
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag)
        )
    }
}
