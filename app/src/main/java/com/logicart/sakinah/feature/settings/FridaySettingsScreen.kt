package com.logicart.sakinah.feature.settings

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.DoNotDisturbOn
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.RecordVoiceOver
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.logicart.sakinah.R
import com.logicart.sakinah.core.audio.AdhanPlaybackState
import com.logicart.sakinah.core.audio.MuezzinRegistry
import com.logicart.sakinah.core.data.prefs.SettingsRepository
import com.logicart.sakinah.core.design.SakinahThemeExt
import com.logicart.sakinah.core.notifications.FocusModeHelper
import com.logicart.sakinah.core.packs.PackIds
import com.logicart.sakinah.core.packs.PackState
import com.logicart.sakinah.core.packs.ui.PackDownloadCard
import com.logicart.sakinah.core.ui.SakinahCard
import com.logicart.sakinah.core.ui.SakinahIconBadge
import kotlinx.coroutines.launch
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FridaySettingsScreen(
    onBack: () -> Unit,
    viewModel: FridaySettingsViewModel = hiltViewModel()
) {
    val fridaySettings by viewModel.fridaySettings.collectAsStateWithLifecycle()
    val playbackState by viewModel.playbackState.collectAsStateWithLifecycle()
    val availability by viewModel.muezzinAvailability.collectAsStateWithLifecycle()
    val extraPackState by viewModel.extraAdhanPackState.collectAsStateWithLifecycle()

    val context = LocalContext.current
    val tokens = SakinahThemeExt.tokens
    val accentGold = tokens.accentGold
    val accentCyan = tokens.accentCyan
    val accentSuccess = tokens.accentSuccess
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    val permissionDeniedMsg = stringResource(R.string.settings_notifications_permission_denied)

    var showKahfTimeDialog by remember { mutableStateOf(false) }
    var showFirstMinutesSheet by remember { mutableStateOf(false) }
    var showSecondMinutesSheet by remember { mutableStateOf(false) }
    var expandFirstMuezzins by remember { mutableStateOf(false) }
    var expandSecondMuezzins by remember { mutableStateOf(false) }
    var showKhutbahOffsetSheet by remember { mutableStateOf(false) }
    var showKhutbahDurationSheet by remember { mutableStateOf(false) }
    var showFocusPermissionDialog by remember { mutableStateOf(false) }
    var showAdhanPackDialog by remember { mutableStateOf(false) }
    var pendingFridayMuezzin by remember { mutableStateOf<Pair<Int, String>?>(null) }

    LaunchedEffect(extraPackState, availability) {
        val pending = pendingFridayMuezzin
        if (showAdhanPackDialog && extraPackState is PackState.Installed && pending != null && availability[pending.second] == true) {
            showAdhanPackDialog = false
            pendingFridayMuezzin = null
            if (pending.first == 1) {
                viewModel.selectFirstAdhanMuezzin(pending.second, preview = true)
            } else {
                viewModel.selectSecondAdhanMuezzin(pending.second, preview = true)
            }
        }
    }

    val kahfPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            viewModel.setKahfEnabled(true)
        } else {
            viewModel.setKahfEnabled(false)
            coroutineScope.launch { snackbarHostState.showSnackbar(permissionDeniedMsg) }
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = tokens.background,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.friday_settings_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = tokens.textPrimary
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("friday_settings_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.back),
                            tint = tokens.textPrimary
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = tokens.background)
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
                // ═══ CARD 1: SURAH AL-KAHF REMINDER ═══
                item {
                    SakinahCard(
                        showPattern = true,
                        accentBorderColor = accentGold.copy(alpha = 0.5f),
                        patternColor = accentGold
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
                                    icon = Icons.Outlined.MenuBook,
                                    tint = accentGold,
                                    size = 40.dp,
                                    iconSize = 20.dp
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stringResource(R.string.friday_kahf_title),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = tokens.textPrimary
                                    )
                                    Text(
                                        text = stringResource(R.string.friday_kahf_subtitle),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = tokens.textSecondary
                                    )
                                }
                                Switch(
                                    checked = fridaySettings.kahfEnabled,
                                    onCheckedChange = { wantEnabled ->
                                        if (!wantEnabled) {
                                            viewModel.setKahfEnabled(false)
                                        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                            val granted = ContextCompat.checkSelfPermission(
                                                context,
                                                Manifest.permission.POST_NOTIFICATIONS
                                            ) == PackageManager.PERMISSION_GRANTED
                                            if (granted) {
                                                viewModel.setKahfEnabled(true)
                                            } else {
                                                kahfPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                            }
                                        } else {
                                            viewModel.setKahfEnabled(true)
                                        }
                                    },
                                    modifier = Modifier.testTag("friday_kahf_switch")
                                )
                            }

                            AnimatedVisibility(visible = fridaySettings.kahfEnabled) {
                                Column {
                                    HorizontalDivider(color = tokens.cardBorder)
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 52.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable { showKahfTimeDialog = true }
                                            .padding(horizontal = 4.dp, vertical = 10.dp)
                                            .testTag("friday_kahf_time_item"),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Schedule,
                                            contentDescription = null,
                                            tint = accentGold,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Text(
                                            text = stringResource(R.string.friday_kahf_time_label),
                                            style = MaterialTheme.typography.bodyLarge,
                                            color = tokens.textPrimary,
                                            modifier = Modifier.weight(1f)
                                        )
                                        val timeLabel = String.format(
                                            Locale.US,
                                            "%02d:%02d",
                                            fridaySettings.kahfHour,
                                            fridaySettings.kahfMinute
                                        )
                                        FridayValuePill(text = timeLabel, accent = accentGold)
                                    }
                                }
                            }
                        }
                    }
                }

                // ═══ CARD 2: FIRST FRIDAY ADHAN ═══
                item {
                    FridayAdhanCard(
                        title = stringResource(R.string.friday_first_adhan_title),
                        subtitle = stringResource(R.string.friday_first_adhan_subtitle),
                        enabled = fridaySettings.firstAdhanEnabled,
                        minutesBeforeDhuhr = fridaySettings.firstAdhanMinutesBeforeDhuhr,
                        selectedMuezzinId = fridaySettings.firstAdhanMuezzinId,
                        accent = accentCyan,
                        muezzinsExpanded = expandFirstMuezzins,
                        playbackState = playbackState,
                        availability = availability,
                        switchTestTag = "friday_first_adhan_switch",
                        minutesTestTag = "friday_first_adhan_minutes_item",
                        muezzinToggleTestTag = "friday_first_muezzin_row",
                        muezzinTagPrefix = "friday_first_muezzin",
                        onEnabledChange = { viewModel.setFirstAdhanEnabled(it) },
                        onOpenMinutesPicker = { showFirstMinutesSheet = true },
                        onToggleMuezzins = { expandFirstMuezzins = !expandFirstMuezzins },
                        onSelectMuezzin = { viewModel.selectFirstAdhanMuezzin(it, preview = true) },
                        onRequestPackDownload = { id ->
                            pendingFridayMuezzin = 1 to id
                            showAdhanPackDialog = true
                        },
                        onPlayFullMuezzin = {
                            viewModel.selectFirstAdhanMuezzin(it, preview = false)
                            viewModel.playFullMuezzin(it)
                        },
                        onStopPlayback = { viewModel.stopMuezzinPlayback() }
                    )
                }

                // ═══ CARD 3: SECOND FRIDAY ADHAN ═══
                item {
                    FridayAdhanCard(
                        title = stringResource(R.string.friday_second_adhan_title),
                        subtitle = stringResource(R.string.friday_second_adhan_subtitle),
                        enabled = fridaySettings.secondAdhanEnabled,
                        minutesBeforeDhuhr = fridaySettings.secondAdhanMinutesBeforeDhuhr,
                        selectedMuezzinId = fridaySettings.secondAdhanMuezzinId,
                        accent = accentCyan,
                        muezzinsExpanded = expandSecondMuezzins,
                        playbackState = playbackState,
                        availability = availability,
                        switchTestTag = "friday_second_adhan_switch",
                        minutesTestTag = "friday_second_adhan_minutes_item",
                        muezzinToggleTestTag = "friday_second_muezzin_row",
                        muezzinTagPrefix = "friday_second_muezzin",
                        onEnabledChange = { viewModel.setSecondAdhanEnabled(it) },
                        onOpenMinutesPicker = { showSecondMinutesSheet = true },
                        onToggleMuezzins = { expandSecondMuezzins = !expandSecondMuezzins },
                        onSelectMuezzin = { viewModel.selectSecondAdhanMuezzin(it, preview = true) },
                        onRequestPackDownload = { id ->
                            pendingFridayMuezzin = 2 to id
                            showAdhanPackDialog = true
                        },
                        onPlayFullMuezzin = {
                            viewModel.selectSecondAdhanMuezzin(it, preview = false)
                            viewModel.playFullMuezzin(it)
                        },
                        onStopPlayback = { viewModel.stopMuezzinPlayback() }
                    )
                }

                // ═══ CARD 4: KHUTBAH DND ═══
                item {
                    SakinahCard(
                        showPattern = false,
                        accentBorderColor = accentSuccess.copy(alpha = 0.42f)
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
                                    icon = Icons.Outlined.DoNotDisturbOn,
                                    tint = accentSuccess,
                                    size = 40.dp,
                                    iconSize = 20.dp
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stringResource(R.string.friday_khutbah_dnd_title),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = tokens.textPrimary
                                    )
                                    Text(
                                        text = stringResource(R.string.friday_khutbah_dnd_subtitle),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = tokens.textSecondary
                                    )
                                }
                                Switch(
                                    checked = fridaySettings.khutbahDndEnabled,
                                    onCheckedChange = { wantEnabled ->
                                        if (!wantEnabled) {
                                            viewModel.setKhutbahDndEnabled(false)
                                        } else if (!FocusModeHelper.hasPermission(context)) {
                                            showFocusPermissionDialog = true
                                        } else {
                                            viewModel.setKhutbahDndEnabled(true)
                                        }
                                    },
                                    modifier = Modifier.testTag("friday_khutbah_dnd_switch")
                                )
                            }

                            AnimatedVisibility(visible = fridaySettings.khutbahDndEnabled) {
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    HorizontalDivider(color = tokens.cardBorder)
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 52.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable { showKhutbahOffsetSheet = true }
                                            .padding(horizontal = 4.dp, vertical = 10.dp)
                                            .testTag("friday_khutbah_offset_item"),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Alarm,
                                            contentDescription = null,
                                            tint = accentSuccess,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Text(
                                            text = stringResource(R.string.friday_khutbah_start_offset_label),
                                            style = MaterialTheme.typography.bodyLarge,
                                            color = tokens.textPrimary,
                                            modifier = Modifier.weight(1f)
                                        )
                                        val offsetText = if (fridaySettings.khutbahDndStartOffsetMinutes == 0) {
                                            stringResource(R.string.friday_khutbah_start_at_dhuhr)
                                        } else {
                                            stringResource(
                                                R.string.friday_khutbah_start_after_value,
                                                fridaySettings.khutbahDndStartOffsetMinutes
                                            )
                                        }
                                        FridayValuePill(text = offsetText, accent = accentSuccess)
                                    }

                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 52.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable { showKhutbahDurationSheet = true }
                                            .padding(horizontal = 4.dp, vertical = 10.dp)
                                            .testTag("friday_khutbah_duration_item"),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Timer,
                                            contentDescription = null,
                                            tint = accentSuccess,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Text(
                                            text = stringResource(R.string.friday_khutbah_duration_label),
                                            style = MaterialTheme.typography.bodyLarge,
                                            color = tokens.textPrimary,
                                            modifier = Modifier.weight(1f)
                                        )
                                        FridayValuePill(
                                            text = stringResource(
                                                R.string.settings_focus_mode_duration_value,
                                                fridaySettings.khutbahDndDurationMinutes
                                            ),
                                            accent = accentSuccess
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

    if (showKahfTimeDialog) {
        DailyDhikrTimePickerDialog(
            initialHour = fridaySettings.kahfHour,
            initialMinute = fridaySettings.kahfMinute,
            onConfirm = { h, m -> viewModel.setKahfTime(h, m) },
            onDismiss = { showKahfTimeDialog = false },
            titleRes = R.string.friday_kahf_time_label
        )
    }

    if (showFirstMinutesSheet) {
        PrepLeadMinutesBottomSheet(
            title = stringResource(R.string.friday_minutes_before_dhuhr_label),
            selectedMinutes = fridaySettings.firstAdhanMinutesBeforeDhuhr,
            options = SettingsRepository.FRIDAY_FIRST_ADHAN_OPTIONS,
            testTagPrefix = "friday_first_minutes_option",
            onSelect = { viewModel.setFirstAdhanMinutes(it) },
            onDismiss = { showFirstMinutesSheet = false }
        )
    }

    if (showSecondMinutesSheet) {
        PrepLeadMinutesBottomSheet(
            title = stringResource(R.string.friday_minutes_before_dhuhr_label),
            selectedMinutes = fridaySettings.secondAdhanMinutesBeforeDhuhr,
            options = SettingsRepository.FRIDAY_SECOND_ADHAN_OPTIONS,
            testTagPrefix = "friday_second_minutes_option",
            onSelect = { viewModel.setSecondAdhanMinutes(it) },
            onDismiss = { showSecondMinutesSheet = false }
        )
    }

    if (showKhutbahOffsetSheet) {
        PrepLeadMinutesBottomSheet(
            title = stringResource(R.string.friday_khutbah_start_offset_label),
            selectedMinutes = fridaySettings.khutbahDndStartOffsetMinutes,
            options = SettingsRepository.FRIDAY_KHUTBAH_OFFSET_OPTIONS,
            testTagPrefix = "friday_khutbah_offset_option",
            onSelect = { viewModel.setKhutbahDndStartOffsetMinutes(it) },
            onDismiss = { showKhutbahOffsetSheet = false },
            zeroLabel = stringResource(R.string.friday_khutbah_start_at_dhuhr)
        )
    }

    if (showKhutbahDurationSheet) {
        PrepLeadMinutesBottomSheet(
            title = stringResource(R.string.friday_khutbah_duration_label),
            selectedMinutes = fridaySettings.khutbahDndDurationMinutes,
            options = SettingsRepository.FRIDAY_KHUTBAH_DURATION_OPTIONS,
            testTagPrefix = "friday_khutbah_duration_option",
            onSelect = { viewModel.setKhutbahDndDurationMinutes(it) },
            onDismiss = { showKhutbahDurationSheet = false }
        )
    }

    if (showFocusPermissionDialog) {
        FocusModePermissionDialog(
            onOpenSettings = { FocusModeHelper.openPermissionSettings(context) },
            onDismiss = { showFocusPermissionDialog = false }
        )
    }

    if (showAdhanPackDialog) {
        AlertDialog(
            onDismissRequest = {
                showAdhanPackDialog = false
                pendingFridayMuezzin = null
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showAdhanPackDialog = false
                        pendingFridayMuezzin = null
                    },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text(stringResource(R.string.dialog_close))
                }
            },
            text = {
                PackDownloadCard(
                    packId = PackIds.ADHAN_EXTRA,
                    packState = extraPackState,
                    packMeta = viewModel.extraAdhanPackMeta,
                    bodyOverride = stringResource(R.string.pack_muezzin_missing_body),
                    onDownload = { viewModel.downloadExtraAdhanPack() },
                    onCancel = { viewModel.cancelExtraAdhanDownload() },
                    onRetry = { viewModel.downloadExtraAdhanPack() }
                )
            }
        )
    }
}

@Composable
private fun FridayAdhanCard(
    title: String,
    subtitle: String,
    enabled: Boolean,
    minutesBeforeDhuhr: Int,
    selectedMuezzinId: String,
    accent: Color,
    muezzinsExpanded: Boolean,
    playbackState: AdhanPlaybackState,
    availability: Map<String, Boolean>,
    switchTestTag: String,
    minutesTestTag: String,
    muezzinToggleTestTag: String,
    muezzinTagPrefix: String,
    onEnabledChange: (Boolean) -> Unit,
    onOpenMinutesPicker: () -> Unit,
    onToggleMuezzins: () -> Unit,
    onSelectMuezzin: (String) -> Unit,
    onRequestPackDownload: (String) -> Unit,
    onPlayFullMuezzin: (String) -> Unit,
    onStopPlayback: () -> Unit
) {
    val tokens = SakinahThemeExt.tokens
    val selectedMuezzin = MuezzinRegistry.byId(selectedMuezzinId)

    SakinahCard(
        showPattern = false,
        accentBorderColor = accent.copy(alpha = 0.42f)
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
                    icon = Icons.Outlined.MusicNote,
                    tint = accent,
                    size = 40.dp,
                    iconSize = 20.dp
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = tokens.textPrimary
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.textSecondary
                    )
                }
                Switch(
                    checked = enabled,
                    onCheckedChange = onEnabledChange,
                    modifier = Modifier.testTag(switchTestTag)
                )
            }

            AnimatedVisibility(visible = enabled) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    HorizontalDivider(color = tokens.cardBorder)

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(onClick = onOpenMinutesPicker)
                            .padding(horizontal = 4.dp, vertical = 10.dp)
                            .testTag(minutesTestTag),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Alarm,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = stringResource(R.string.friday_minutes_before_dhuhr_label),
                            style = MaterialTheme.typography.bodyLarge,
                            color = tokens.textPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        FridayValuePill(
                            text = stringResource(R.string.friday_minutes_before_value, minutesBeforeDhuhr),
                            accent = accent
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(onClick = onToggleMuezzins)
                            .padding(horizontal = 4.dp, vertical = 10.dp)
                            .testTag(muezzinToggleTestTag),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.RecordVoiceOver,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.friday_muezzin_label),
                                style = MaterialTheme.typography.bodyLarge,
                                color = tokens.textPrimary
                            )
                            Text(
                                text = stringResource(selectedMuezzin.nameRes),
                                style = MaterialTheme.typography.bodySmall,
                                color = accent
                            )
                        }
                    }

                    AnimatedVisibility(visible = muezzinsExpanded) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            MuezzinRegistry.ALL.forEach { muezzin ->
                                val isAvailable = availability[muezzin.id] ?: false
                                val isSelected = selectedMuezzin.id == muezzin.id
                                val isThisPlaying = playbackState.isPlaying &&
                                    !playbackState.isCustomSource &&
                                    playbackState.muezzinId == muezzin.id

                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (isSelected) {
                                        accent.copy(alpha = 0.08f)
                                    } else {
                                        tokens.surfaceVariant.copy(alpha = 0.45f)
                                    },
                                    border = BorderStroke(
                                        width = if (isSelected) 1.25.dp else 0.75.dp,
                                        color = if (isSelected) accent.copy(alpha = 0.55f) else tokens.cardBorder
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .alpha(if (isAvailable) 1f else 0.78f)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 52.dp)
                                            .clickable {
                                                if (isAvailable) {
                                                    onSelectMuezzin(muezzin.id)
                                                } else {
                                                    onRequestPackDownload(muezzin.id)
                                                }
                                            }
                                            .padding(horizontal = 10.dp, vertical = 6.dp)
                                            .testTag("${muezzinTagPrefix}_${muezzin.id}"),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        RadioButton(
                                            selected = isSelected,
                                            onClick = null,
                                            enabled = isAvailable,
                                            colors = RadioButtonDefaults.colors(
                                                selectedColor = accent,
                                                unselectedColor = tokens.textSecondary
                                            )
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = stringResource(muezzin.nameRes),
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                            color = if (isSelected) accent else tokens.textPrimary,
                                            modifier = Modifier.weight(1f)
                                        )
                                        if (!isAvailable) {
                                            Surface(
                                                shape = RoundedCornerShape(999.dp),
                                                color = tokens.accentWarm.copy(alpha = 0.16f),
                                                border = BorderStroke(1.dp, tokens.accentWarm.copy(alpha = 0.45f))
                                            ) {
                                                Text(
                                                    text = stringResource(R.string.pack_badge_needs_download),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = tokens.accentWarm,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                                )
                                            }
                                        } else if (isAvailable) {
                                            if (isThisPlaying) {
                                                IconButton(
                                                    onClick = onStopPlayback,
                                                    modifier = Modifier.testTag("${muezzinTagPrefix}_stop_${muezzin.id}")
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Outlined.Stop,
                                                        contentDescription = stringResource(R.string.muezzin_stop),
                                                        tint = MaterialTheme.colorScheme.error,
                                                        modifier = Modifier.size(20.dp)
                                                    )
                                                }
                                            } else {
                                                TextButton(
                                                    onClick = { onPlayFullMuezzin(muezzin.id) },
                                                    modifier = Modifier
                                                        .heightIn(min = 48.dp)
                                                        .testTag("${muezzinTagPrefix}_play_${muezzin.id}")
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Outlined.PlayArrow,
                                                        contentDescription = null,
                                                        tint = accent,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                    Spacer(modifier = Modifier.width(2.dp))
                                                    Text(
                                                        text = stringResource(R.string.muezzin_play_full),
                                                        style = MaterialTheme.typography.labelMedium,
                                                        color = accent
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
            }
        }
    }
}

@Composable
private fun FridayValuePill(text: String, accent: Color) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = accent.copy(alpha = 0.16f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f))
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = accent,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
        )
    }
}
