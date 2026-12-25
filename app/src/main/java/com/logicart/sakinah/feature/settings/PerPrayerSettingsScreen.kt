package com.logicart.sakinah.feature.settings

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.RecordVoiceOver
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.logicart.sakinah.R
import com.logicart.sakinah.core.audio.MuezzinRegistry
import com.logicart.sakinah.core.data.prefs.PerPrayerSettings
import com.logicart.sakinah.core.design.SakinahThemeExt
import com.logicart.sakinah.core.notifications.PrayerColors
import com.logicart.sakinah.core.prayer.PrayerName
import com.logicart.sakinah.core.ui.SakinahCard
import com.logicart.sakinah.core.ui.SakinahIconBadge
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PerPrayerSettingsScreen(
    onBack: () -> Unit,
    viewModel: PerPrayerSettingsViewModel = hiltViewModel()
) {
    val prayer = viewModel.prayer
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val globalNotificationsEnabled by viewModel.globalNotificationsEnabled.collectAsStateWithLifecycle()
    val adhanVolume by viewModel.adhanVolume.collectAsStateWithLifecycle()
    val availability = viewModel.muezzinAvailability

    val tokens = SakinahThemeExt.tokens
    val prayerColor = PrayerColors.colorFor(prayer)
    val prayerLabel = stringResource(prayer.localizedLabelRes())
    var showPreMinutesSheet by remember { mutableStateOf(false) }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = tokens.background,
        topBar = {
            TopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(12.dp)
                                .clip(CircleShape)
                                .background(prayerColor)
                        )
                        Text(
                            text = stringResource(R.string.per_prayer_settings_title, prayerLabel),
                            style = MaterialTheme.typography.titleLarge,
                            color = tokens.textPrimary
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("per_prayer_back_button")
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
                // ═══ CARD 1: ADHAN & MUEZZIN ═══
                item {
                    SakinahCard(
                        showPattern = true,
                        accentBorderColor = prayerColor.copy(alpha = 0.48f),
                        patternColor = prayerColor
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 52.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                SakinahIconBadge(
                                    icon = Icons.Outlined.MusicNote,
                                    tint = prayerColor,
                                    size = 40.dp,
                                    iconSize = 20.dp
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stringResource(R.string.per_prayer_adhan_card_title),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = tokens.textPrimary
                                    )
                                    Text(
                                        text = stringResource(R.string.per_prayer_adhan_toggle, prayerLabel),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = tokens.textSecondary
                                    )
                                }
                                Switch(
                                    checked = settings.adhanEnabled,
                                    onCheckedChange = { viewModel.setAdhanEnabled(it) },
                                    modifier = Modifier.testTag("per_prayer_adhan_switch")
                                )
                            }

                            AnimatedVisibility(visible = settings.adhanEnabled) {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    HorizontalDivider(color = tokens.cardBorder)
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.RecordVoiceOver,
                                            contentDescription = null,
                                            tint = prayerColor,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = stringResource(R.string.per_prayer_muezzin_label),
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.SemiBold,
                                            color = prayerColor
                                        )
                                    }

                                    MuezzinRegistry.ALL.forEach { muezzin ->
                                        val isAvailable = availability[muezzin.id] ?: false
                                        val isSelected = settings.muezzinId == muezzin.id
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 52.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .then(
                                                    if (isAvailable) {
                                                        Modifier.clickable { viewModel.selectMuezzin(muezzin.id) }
                                                    } else {
                                                        Modifier.alpha(0.5f)
                                                    }
                                                )
                                                .padding(horizontal = 8.dp, vertical = 6.dp)
                                                .testTag("muezzin_option_${muezzin.id}"),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            RadioButton(
                                                selected = isSelected,
                                                onClick = null,
                                                enabled = isAvailable,
                                                colors = RadioButtonDefaults.colors(
                                                    selectedColor = prayerColor,
                                                    unselectedColor = tokens.textSecondary
                                                )
                                            )
                                            Spacer(modifier = Modifier.width(10.dp))
                                            Text(
                                                text = stringResource(muezzin.nameRes),
                                                style = MaterialTheme.typography.bodyLarge,
                                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                                color = if (isSelected) prayerColor else tokens.textPrimary,
                                                modifier = Modifier.weight(1f)
                                            )
                                            if (!isAvailable) {
                                                Surface(
                                                    shape = RoundedCornerShape(999.dp),
                                                    color = tokens.surfaceVariant,
                                                    border = BorderStroke(1.dp, tokens.cardBorder),
                                                    modifier = Modifier.testTag("muezzin_unavailable_${muezzin.id}")
                                                ) {
                                                    Text(
                                                        text = stringResource(R.string.muezzin_not_available),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = tokens.textSecondary,
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    val volumePercent = (adhanVolume * 100f).roundToInt()
                                    Text(
                                        text = stringResource(R.string.per_prayer_volume_note, volumePercent),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = tokens.textSecondary,
                                        modifier = Modifier.padding(top = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // ═══ CARD 2: PRE-PRAYER REMINDER ═══
                item {
                    SakinahCard(
                        showPattern = false,
                        accentBorderColor = prayerColor.copy(alpha = 0.36f)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 52.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                SakinahIconBadge(
                                    icon = Icons.Outlined.NotificationsActive,
                                    tint = prayerColor,
                                    size = 40.dp,
                                    iconSize = 20.dp
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stringResource(R.string.per_prayer_pre_card_title),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = tokens.textPrimary
                                    )
                                    Text(
                                        text = stringResource(R.string.per_prayer_pre_subtitle),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = tokens.textSecondary
                                    )
                                }
                                Switch(
                                    checked = settings.preReminderEnabled,
                                    onCheckedChange = { viewModel.setPreReminderEnabled(it) },
                                    modifier = Modifier.testTag("per_prayer_pre_reminder_switch")
                                )
                            }

                            AnimatedVisibility(visible = settings.preReminderEnabled) {
                                Column {
                                    HorizontalDivider(color = tokens.cardBorder)
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 52.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable { showPreMinutesSheet = true }
                                            .padding(horizontal = 4.dp, vertical = 10.dp)
                                            .testTag("per_prayer_pre_minutes_item"),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Alarm,
                                            contentDescription = null,
                                            tint = prayerColor,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Text(
                                            text = stringResource(R.string.per_prayer_pre_minutes_label),
                                            style = MaterialTheme.typography.bodyLarge,
                                            color = tokens.textPrimary,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Surface(
                                            shape = RoundedCornerShape(999.dp),
                                            color = prayerColor.copy(alpha = 0.16f),
                                            border = BorderStroke(1.dp, prayerColor.copy(alpha = 0.45f))
                                        ) {
                                            Text(
                                                text = stringResource(
                                                    R.string.settings_pre_adhan_minutes_value,
                                                    settings.preReminderMinutes
                                                ),
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.SemiBold,
                                                color = prayerColor,
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // ═══ CARD 3: PRAYER NOTIFICATION ═══
                item {
                    SakinahCard(
                        showPattern = false,
                        accentBorderColor = prayerColor.copy(alpha = 0.36f)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 52.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                SakinahIconBadge(
                                    icon = Icons.Outlined.Notifications,
                                    tint = prayerColor,
                                    size = 40.dp,
                                    iconSize = 20.dp
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stringResource(R.string.per_prayer_notif_card_title),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = tokens.textPrimary
                                    )
                                    Text(
                                        text = stringResource(R.string.per_prayer_notif_toggle, prayerLabel),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = tokens.textSecondary
                                    )
                                }
                                Switch(
                                    checked = settings.notificationEnabled,
                                    onCheckedChange = { viewModel.setNotificationEnabled(it) },
                                    modifier = Modifier.testTag("per_prayer_notification_switch")
                                )
                            }

                            if (!globalNotificationsEnabled) {
                                Text(
                                    text = stringResource(R.string.per_prayer_global_notifications_off_note),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error,
                                    modifier = Modifier
                                        .padding(top = 2.dp)
                                        .testTag("per_prayer_global_notif_warning")
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showPreMinutesSheet) {
        PrepLeadMinutesBottomSheet(
            title = stringResource(R.string.per_prayer_pre_minutes_label),
            selectedMinutes = settings.preReminderMinutes,
            options = PerPrayerSettings.PRE_REMINDER_MINUTE_OPTIONS,
            testTagPrefix = "per_prayer_pre_option",
            onSelect = { viewModel.setPreReminderMinutes(it) },
            onDismiss = { showPreMinutesSheet = false }
        )
    }
}

private fun PrayerName.localizedLabelRes(): Int = when (this) {
    PrayerName.FAJR -> R.string.prayer_fajr
    PrayerName.SUNRISE -> R.string.prayer_sunrise
    PrayerName.DHUHR -> R.string.prayer_dhuhr
    PrayerName.ASR -> R.string.prayer_asr
    PrayerName.MAGHRIB -> R.string.prayer_maghrib
    PrayerName.ISHA -> R.string.prayer_isha
}
