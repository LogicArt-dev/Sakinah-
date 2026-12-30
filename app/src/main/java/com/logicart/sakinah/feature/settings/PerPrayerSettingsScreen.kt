package com.logicart.sakinah.feature.settings

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.outlined.AudioFile
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.DoNotDisturbOn
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.RecordVoiceOver
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.logicart.sakinah.R
import com.logicart.sakinah.core.audio.AdhanAudioPolicy
import com.logicart.sakinah.core.audio.MuezzinRegistry
import com.logicart.sakinah.core.data.prefs.PerPrayerSettings
import com.logicart.sakinah.core.design.SakinahThemeExt
import com.logicart.sakinah.core.notifications.FocusModeHelper
import com.logicart.sakinah.core.notifications.PrayerColors
import com.logicart.sakinah.core.packs.PackIds
import com.logicart.sakinah.core.packs.PackState
import com.logicart.sakinah.core.packs.ui.PackDownloadCard
import com.logicart.sakinah.core.prayer.PrayerName
import com.logicart.sakinah.core.ui.SakinahCard
import com.logicart.sakinah.core.ui.SakinahIconBadge

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PerPrayerSettingsScreen(
    onBack: () -> Unit,
    viewModel: PerPrayerSettingsViewModel = hiltViewModel()
) {
    val prayer = viewModel.prayer
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val globalNotificationsEnabled by viewModel.globalNotificationsEnabled.collectAsStateWithLifecycle()
    val playbackState by viewModel.playbackState.collectAsStateWithLifecycle()
    val availability by viewModel.muezzinAvailability.collectAsStateWithLifecycle()
    val extraPackState by viewModel.extraAdhanPackState.collectAsStateWithLifecycle()
    val isDuaAudioAvailable = viewModel.isDuaAudioAvailable
    val isDuaAfterAdhanAudioAvailable = viewModel.isDuaAfterAdhanAudioAvailable

    val tokens = SakinahThemeExt.tokens
    val prayerColor = PrayerColors.colorFor(prayer, isArtMode = tokens.isArtMode)
    val prayerLabel = stringResource(prayer.localizedLabelRes())
    val snackbarHostState = remember { SnackbarHostState() }
    val importErrorText = stringResource(R.string.per_prayer_custom_import_error)

    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var hasDndPermission by remember { mutableStateOf(FocusModeHelper.hasPermission(context)) }
    var showPreMinutesSheet by remember { mutableStateOf(false) }
    var showDuaDelaySheet by remember { mutableStateOf(false) }
    var showIqamahMinutesSheet by remember { mutableStateOf(false) }
    var showFocusPermissionDialog by remember { mutableStateOf(false) }
    var showFocusDurationSheet by remember { mutableStateOf(false) }
    var showAdhanPackDialog by remember { mutableStateOf(false) }
    var pendingMuezzinId by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(extraPackState, availability) {
        val pending = pendingMuezzinId
        if (showAdhanPackDialog && extraPackState is PackState.Installed && pending != null && availability[pending] == true) {
            showAdhanPackDialog = false
            pendingMuezzinId = null
            viewModel.selectMuezzin(pending)
        }
    }

    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasDndPermission = FocusModeHelper.hasPermission(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val customAudioLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.importCustomAdhanFile(uri)
        }
    }

    LaunchedEffect(Unit) {
        viewModel.customImportFailed.collect {
            snackbarHostState.showSnackbar(importErrorText)
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = tokens.background,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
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
                // ═══ CARD 1: ADHAN & MUEZZIN / CUSTOM FILE ═══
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
                                val isCustomSource = settings.source == PerPrayerSettings.SOURCE_CUSTOM
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    HorizontalDivider(color = tokens.cardBorder)

                                    // Source Segmented Selector (Built-in Muezzins vs Custom File)
                                    Text(
                                        text = stringResource(R.string.per_prayer_adhan_source_label),
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        color = prayerColor
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        AdhanSourceChip(
                                            label = stringResource(R.string.per_prayer_adhan_source_bundled),
                                            selected = !isCustomSource,
                                            accent = prayerColor,
                                            testTag = "per_prayer_source_bundled",
                                            onClick = { viewModel.selectAdhanSource(PerPrayerSettings.SOURCE_BUNDLED) },
                                            modifier = Modifier.weight(1f)
                                        )
                                        AdhanSourceChip(
                                            label = stringResource(R.string.per_prayer_adhan_source_custom),
                                            selected = isCustomSource,
                                            accent = prayerColor,
                                            testTag = "per_prayer_source_custom",
                                            onClick = { viewModel.selectAdhanSource(PerPrayerSettings.SOURCE_CUSTOM) },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }

                                    if (isCustomSource) {
                                        val customFileValid = AdhanAudioPolicy.isUsableCustomFile(settings.customFilePath)
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = tokens.surfaceVariant.copy(alpha = 0.55f),
                                            border = BorderStroke(1.dp, prayerColor.copy(alpha = 0.35f)),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(12.dp),
                                                verticalArrangement = Arrangement.spacedBy(10.dp)
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Outlined.AudioFile,
                                                        contentDescription = null,
                                                        tint = prayerColor,
                                                        modifier = Modifier.size(20.dp)
                                                    )
                                                    Text(
                                                        text = if (!settings.customDisplayName.isNullOrBlank()) {
                                                            stringResource(
                                                                R.string.per_prayer_custom_selected_format,
                                                                settings.customDisplayName.orEmpty()
                                                            )
                                                        } else {
                                                            stringResource(R.string.per_prayer_custom_no_file)
                                                        },
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        fontWeight = FontWeight.Medium,
                                                        color = tokens.textPrimary,
                                                        maxLines = 2,
                                                        overflow = TextOverflow.Ellipsis,
                                                        modifier = Modifier.weight(1f)
                                                    )
                                                }

                                                if (!settings.customFilePath.isNullOrBlank() && !customFileValid) {
                                                    Text(
                                                        text = stringResource(R.string.per_prayer_custom_file_missing),
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.error,
                                                        modifier = Modifier.testTag("per_prayer_custom_missing_warning")
                                                    )
                                                }

                                                Button(
                                                    onClick = { customAudioLauncher.launch(arrayOf("audio/*")) },
                                                    colors = ButtonDefaults.buttonColors(containerColor = prayerColor),
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .heightIn(min = 48.dp)
                                                        .testTag("per_prayer_choose_custom_file_button")
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Outlined.AudioFile,
                                                        contentDescription = null,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                    Spacer(modifier = Modifier.width(8.dp))
                                                    Text(text = stringResource(R.string.per_prayer_custom_choose_file))
                                                }

                                                if (!settings.customFilePath.isNullOrBlank()) {
                                                    val isCustomPlaying = playbackState.isPlaying && playbackState.isCustomSource
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                    ) {
                                                        if (customFileValid) {
                                                            if (isCustomPlaying) {
                                                                OutlinedButton(
                                                                    onClick = { viewModel.stopMuezzinPlayback() },
                                                                    modifier = Modifier
                                                                        .weight(1f)
                                                                        .heightIn(min = 48.dp)
                                                                        .testTag("per_prayer_custom_stop_button")
                                                                ) {
                                                                    Icon(
                                                                        imageVector = Icons.Outlined.Stop,
                                                                        contentDescription = null,
                                                                        tint = MaterialTheme.colorScheme.error,
                                                                        modifier = Modifier.size(18.dp)
                                                                    )
                                                                    Spacer(modifier = Modifier.width(6.dp))
                                                                    Text(stringResource(R.string.muezzin_stop))
                                                                }
                                                            } else {
                                                                OutlinedButton(
                                                                    onClick = { viewModel.playCustomAdhan(previewMode = false) },
                                                                    modifier = Modifier
                                                                        .weight(1f)
                                                                        .heightIn(min = 48.dp)
                                                                        .testTag("per_prayer_custom_play_button")
                                                                ) {
                                                                    Icon(
                                                                        imageVector = Icons.Outlined.PlayArrow,
                                                                        contentDescription = null,
                                                                        tint = prayerColor,
                                                                        modifier = Modifier.size(18.dp)
                                                                    )
                                                                    Spacer(modifier = Modifier.width(6.dp))
                                                                    Text(stringResource(R.string.per_prayer_custom_play))
                                                                }
                                                            }
                                                        }
                                                        OutlinedButton(
                                                            onClick = { viewModel.clearCustomAdhanFile() },
                                                            modifier = Modifier
                                                                .weight(1f)
                                                                .heightIn(min = 48.dp)
                                                                .testTag("per_prayer_custom_clear_button")
                                                        ) {
                                                            Icon(
                                                                imageVector = Icons.Outlined.DeleteOutline,
                                                                contentDescription = null,
                                                                tint = MaterialTheme.colorScheme.error,
                                                                modifier = Modifier.size(18.dp)
                                                            )
                                                            Spacer(modifier = Modifier.width(6.dp))
                                                            Text(stringResource(R.string.per_prayer_custom_clear_file))
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    } else {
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
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = stringResource(R.string.per_prayer_muezzin_label),
                                                    style = MaterialTheme.typography.labelLarge,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = prayerColor
                                                )
                                                Text(
                                                    text = stringResource(R.string.muezzin_tap_preview_hint),
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = tokens.textSecondary
                                                )
                                            }
                                        }

                                        MuezzinRegistry.ALL.forEach { muezzin ->
                                            val isAvailable = availability[muezzin.id] ?: false
                                            val isSelected = settings.muezzinId == muezzin.id
                                            val isThisPlaying = playbackState.isPlaying &&
                                                !playbackState.isCustomSource &&
                                                playbackState.muezzinId == muezzin.id

                                            Surface(
                                                shape = RoundedCornerShape(12.dp),
                                                color = if (isSelected) {
                                                    prayerColor.copy(alpha = 0.08f)
                                                } else {
                                                    tokens.surfaceVariant.copy(alpha = 0.45f)
                                                },
                                                border = BorderStroke(
                                                    width = if (isSelected) 1.25.dp else 0.75.dp,
                                                    color = if (isSelected) prayerColor.copy(alpha = 0.55f) else tokens.cardBorder
                                                ),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .alpha(if (isAvailable) 1f else 0.78f)
                                            ) {
                                                Column(modifier = Modifier.fillMaxWidth()) {
                                                    Row(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .heightIn(min = 52.dp)
                                                            .clickable {
                                                                if (isAvailable) {
                                                                    viewModel.selectMuezzin(muezzin.id)
                                                                } else {
                                                                    pendingMuezzinId = muezzin.id
                                                                    showAdhanPackDialog = true
                                                                }
                                                            }
                                                            .padding(horizontal = 10.dp, vertical = 6.dp)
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
                                                        Spacer(modifier = Modifier.width(8.dp))
                                                        Column(modifier = Modifier.weight(1f)) {
                                                            Text(
                                                                text = stringResource(muezzin.nameRes),
                                                                style = MaterialTheme.typography.bodyLarge,
                                                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                                                color = if (isSelected) prayerColor else tokens.textPrimary
                                                            )
                                                            if (isThisPlaying) {
                                                                Text(
                                                                    text = stringResource(
                                                                        if (playbackState.isPreview) R.string.muezzin_preview_playing
                                                                        else R.string.muezzin_full_playing
                                                                    ),
                                                                    style = MaterialTheme.typography.labelSmall,
                                                                    fontWeight = FontWeight.Medium,
                                                                    color = prayerColor,
                                                                    modifier = Modifier.testTag("muezzin_playing_indicator_${muezzin.id}")
                                                                )
                                                            }
                                                        }

                                                        if (!isAvailable) {
                                                            Surface(
                                                                shape = RoundedCornerShape(999.dp),
                                                                color = tokens.accentWarm.copy(alpha = 0.16f),
                                                                border = BorderStroke(1.dp, tokens.accentWarm.copy(alpha = 0.45f)),
                                                                modifier = Modifier.testTag("muezzin_unavailable_${muezzin.id}")
                                                            ) {
                                                                Text(
                                                                    text = stringResource(R.string.pack_badge_needs_download),
                                                                    style = MaterialTheme.typography.labelSmall,
                                                                    color = tokens.accentWarm,
                                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                                                )
                                                            }
                                                        } else if (isThisPlaying) {
                                                            IconButton(
                                                                onClick = { viewModel.stopMuezzinPlayback() },
                                                                modifier = Modifier.testTag("muezzin_stop_button_${muezzin.id}")
                                                            ) {
                                                                Icon(
                                                                    imageVector = Icons.Outlined.Stop,
                                                                    contentDescription = stringResource(R.string.muezzin_stop),
                                                                    tint = MaterialTheme.colorScheme.error,
                                                                    modifier = Modifier.size(22.dp)
                                                                )
                                                            }
                                                        } else {
                                                            TextButton(
                                                                onClick = { viewModel.playFullMuezzin(muezzin.id) },
                                                                modifier = Modifier
                                                                    .heightIn(min = 48.dp)
                                                                    .testTag("muezzin_play_full_${muezzin.id}")
                                                            ) {
                                                                Icon(
                                                                    imageVector = Icons.Outlined.PlayArrow,
                                                                    contentDescription = null,
                                                                    tint = prayerColor,
                                                                    modifier = Modifier.size(18.dp)
                                                                )
                                                                Spacer(modifier = Modifier.width(4.dp))
                                                                Text(
                                                                    text = stringResource(R.string.muezzin_play_full),
                                                                    style = MaterialTheme.typography.labelMedium,
                                                                    color = prayerColor
                                                                )
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = prayerColor.copy(alpha = 0.08f),
                                        border = BorderStroke(0.75.dp, prayerColor.copy(alpha = 0.28f)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.Info,
                                                contentDescription = null,
                                                tint = prayerColor,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Text(
                                                text = stringResource(R.string.adhan_calls_exception_note),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = tokens.textPrimary
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // ═══ CARD 1B: DUA AFTER ADHAN (AUDIO) ═══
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
                                    icon = Icons.Outlined.RecordVoiceOver,
                                    tint = prayerColor,
                                    size = 40.dp,
                                    iconSize = 20.dp
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stringResource(R.string.per_prayer_dua_after_adhan_card_title),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = tokens.textPrimary
                                    )
                                    Text(
                                        text = stringResource(R.string.per_prayer_dua_after_adhan_subtitle),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = tokens.textSecondary
                                    )
                                }
                                Switch(
                                    checked = settings.duaAfterAdhanEnabled,
                                    onCheckedChange = { viewModel.setDuaAfterAdhanEnabled(it) },
                                    modifier = Modifier.testTag("per_prayer_dua_after_adhan_switch")
                                )
                            }

                            if (!isDuaAfterAdhanAudioAvailable) {
                                Text(
                                    text = stringResource(R.string.per_prayer_dua_after_adhan_unavailable),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.testTag("per_prayer_dua_after_adhan_unavailable")
                                )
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

                // ═══ CARD 3: IQAMAH REMINDER ═══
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
                                    icon = Icons.Outlined.Timer,
                                    tint = prayerColor,
                                    size = 40.dp,
                                    iconSize = 20.dp
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stringResource(R.string.per_prayer_iqamah_card_title),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = tokens.textPrimary
                                    )
                                    Text(
                                        text = stringResource(R.string.per_prayer_iqamah_subtitle, prayerLabel),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = tokens.textSecondary
                                    )
                                }
                                Switch(
                                    checked = settings.iqamahEnabled,
                                    onCheckedChange = { viewModel.setIqamahEnabled(it) },
                                    modifier = Modifier.testTag("per_prayer_iqamah_switch")
                                )
                            }

                            AnimatedVisibility(visible = settings.iqamahEnabled) {
                                Column {
                                    HorizontalDivider(color = tokens.cardBorder)
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 52.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable { showIqamahMinutesSheet = true }
                                            .padding(horizontal = 4.dp, vertical = 10.dp)
                                            .testTag("per_prayer_iqamah_minutes_item"),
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
                                            text = stringResource(R.string.per_prayer_iqamah_delay_label),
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
                                                    settings.iqamahMinutes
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

                // ═══ CARD 4: PRAYER NOTIFICATION ═══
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

                // ═══ CARD 5: POST-PRAYER DUA ═══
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
                                    icon = Icons.Outlined.FavoriteBorder,
                                    tint = prayerColor,
                                    size = 40.dp,
                                    iconSize = 20.dp
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stringResource(R.string.post_prayer_dua_card_title),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = tokens.textPrimary
                                    )
                                    Text(
                                        text = stringResource(R.string.post_prayer_dua_card_subtitle, prayerLabel),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = tokens.textSecondary
                                    )
                                }
                                Switch(
                                    checked = settings.duaAfterEnabled,
                                    onCheckedChange = { viewModel.setDuaAfterEnabled(it) },
                                    modifier = Modifier.testTag("per_prayer_dua_after_switch")
                                )
                            }

                            AnimatedVisibility(visible = settings.duaAfterEnabled) {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    HorizontalDivider(color = tokens.cardBorder)
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 52.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable { showDuaDelaySheet = true }
                                            .padding(horizontal = 4.dp, vertical = 10.dp)
                                            .testTag("per_prayer_dua_delay_item"),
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
                                            text = stringResource(R.string.post_prayer_dua_delay_label),
                                            style = MaterialTheme.typography.bodyLarge,
                                            color = tokens.textPrimary,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Surface(
                                            shape = RoundedCornerShape(999.dp),
                                            color = prayerColor.copy(alpha = 0.16f),
                                            border = BorderStroke(1.dp, prayerColor.copy(alpha = 0.45f))
                                        ) {
                                            val delayLabel = if (settings.duaAfterDelayMinutes == 0) {
                                                stringResource(R.string.post_prayer_dua_delay_immediate)
                                            } else {
                                                stringResource(
                                                    R.string.settings_pre_adhan_minutes_value,
                                                    settings.duaAfterDelayMinutes
                                                )
                                            }
                                            Text(
                                                text = delayLabel,
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.SemiBold,
                                                color = prayerColor,
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                                            )
                                        }
                                    }

                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = tokens.surfaceVariant.copy(alpha = 0.55f),
                                        border = BorderStroke(0.75.dp, tokens.cardBorder),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(12.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Text(
                                                text = stringResource(R.string.post_prayer_dua_body),
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.Medium,
                                                color = prayerColor
                                            )
                                            Text(
                                                text = stringResource(R.string.post_prayer_dua_reference),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = tokens.textSecondary
                                            )
                                            Text(
                                                text = stringResource(
                                                    if (isDuaAudioAvailable) R.string.post_prayer_dua_audio_available
                                                    else R.string.post_prayer_dua_audio_missing
                                                ),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = tokens.textSecondary,
                                                modifier = Modifier.padding(top = 4.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // ═══ CARD 6: FOCUS MODE (DO NOT DISTURB) ═══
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
                                    icon = Icons.Outlined.DoNotDisturbOn,
                                    tint = prayerColor,
                                    size = 40.dp,
                                    iconSize = 20.dp
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stringResource(R.string.per_prayer_focus_mode_title),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = tokens.textPrimary
                                    )
                                    Text(
                                        text = stringResource(R.string.per_prayer_focus_mode_subtitle, prayerLabel),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = tokens.textSecondary
                                    )
                                }
                                Switch(
                                    checked = settings.focusModeEnabled && hasDndPermission,
                                    onCheckedChange = { wantEnabled ->
                                        if (!wantEnabled) {
                                            viewModel.setFocusModeEnabled(false)
                                        } else if (!FocusModeHelper.hasPermission(context)) {
                                            hasDndPermission = false
                                            viewModel.setFocusModeEnabled(false)
                                            showFocusPermissionDialog = true
                                        } else {
                                            hasDndPermission = true
                                            viewModel.setFocusModeEnabled(true)
                                        }
                                    },
                                    modifier = Modifier.testTag("per_prayer_focus_mode_switch")
                                )
                            }

                            AnimatedVisibility(visible = settings.focusModeEnabled) {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    HorizontalDivider(color = tokens.cardBorder)
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable { showFocusDurationSheet = true }
                                            .padding(horizontal = 4.dp, vertical = 6.dp)
                                            .testTag("per_prayer_focus_duration_item"),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Timer,
                                            contentDescription = null,
                                            tint = prayerColor,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Text(
                                            text = stringResource(R.string.settings_focus_mode_duration),
                                            style = MaterialTheme.typography.bodyLarge,
                                            color = tokens.textPrimary,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Surface(
                                            shape = RoundedCornerShape(999.dp),
                                            color = prayerColor.copy(alpha = 0.14f),
                                            border = BorderStroke(1.dp, prayerColor.copy(alpha = 0.4f))
                                        ) {
                                            Text(
                                                text = stringResource(
                                                    R.string.settings_focus_mode_duration_value,
                                                    settings.focusModeDurationMinutes
                                                ),
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.SemiBold,
                                                color = prayerColor,
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                                            )
                                        }
                                    }

                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (hasDndPermission) {
                                            prayerColor.copy(alpha = 0.08f)
                                        } else {
                                            MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f)
                                        },
                                        border = BorderStroke(
                                            0.75.dp,
                                            if (hasDndPermission) prayerColor.copy(alpha = 0.28f)
                                            else MaterialTheme.colorScheme.error.copy(alpha = 0.4f)
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .then(
                                                if (!hasDndPermission) {
                                                    Modifier.clickable { showFocusPermissionDialog = true }
                                                } else {
                                                    Modifier
                                                }
                                            )
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.Info,
                                                contentDescription = null,
                                                tint = if (hasDndPermission) prayerColor else MaterialTheme.colorScheme.error,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Text(
                                                text = stringResource(
                                                    if (hasDndPermission) R.string.per_prayer_focus_mode_note
                                                    else R.string.per_prayer_focus_mode_permission_missing
                                                ),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = tokens.textPrimary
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

    if (showIqamahMinutesSheet) {
        PrepLeadMinutesBottomSheet(
            title = stringResource(R.string.per_prayer_iqamah_delay_label),
            selectedMinutes = settings.iqamahMinutes,
            options = PerPrayerSettings.IQAMAH_MINUTE_OPTIONS,
            testTagPrefix = "per_prayer_iqamah_option",
            onSelect = { viewModel.setIqamahMinutes(it) },
            onDismiss = { showIqamahMinutesSheet = false }
        )
    }

    if (showDuaDelaySheet) {
        PrepLeadMinutesBottomSheet(
            title = stringResource(R.string.post_prayer_dua_delay_label),
            selectedMinutes = settings.duaAfterDelayMinutes,
            options = PerPrayerSettings.DUA_AFTER_DELAY_OPTIONS,
            testTagPrefix = "per_prayer_dua_delay_option",
            onSelect = { viewModel.setDuaAfterDelayMinutes(it) },
            onDismiss = { showDuaDelaySheet = false },
            zeroLabel = stringResource(R.string.post_prayer_dua_delay_immediate)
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
            selectedMinutes = settings.focusModeDurationMinutes,
            onSelect = { viewModel.setFocusModeDurationMinutes(it) },
            onDismiss = { showFocusDurationSheet = false }
        )
    }

    if (showAdhanPackDialog) {
        AlertDialog(
            onDismissRequest = {
                showAdhanPackDialog = false
                pendingMuezzinId = null
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showAdhanPackDialog = false
                        pendingMuezzinId = null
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
private fun AdhanSourceChip(
    label: String,
    selected: Boolean,
    accent: Color,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = SakinahThemeExt.tokens
    val shape = RoundedCornerShape(10.dp)
    Surface(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(shape)
            .clickable(onClick = onClick)
            .testTag(testTag),
        shape = shape,
        color = if (selected) accent.copy(alpha = 0.16f) else tokens.surfaceVariant.copy(alpha = 0.5f),
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) accent else tokens.cardBorder
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) accent else tokens.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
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
