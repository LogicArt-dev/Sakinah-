package com.logicart.sakinah.feature.fasting

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.NightsStay
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.logicart.sakinah.R
import com.logicart.sakinah.core.data.prefs.VoluntaryFastType
import com.logicart.sakinah.core.design.SakinahThemeExt
import com.logicart.sakinah.core.ui.SakinahCard
import com.logicart.sakinah.core.ui.SakinahIconBadge
import com.logicart.sakinah.core.ui.isArabicLocale
import com.logicart.sakinah.core.utils.IslamicDateHelper
import com.logicart.sakinah.feature.settings.DailyDhikrTimePickerDialog
import kotlinx.coroutines.launch
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VoluntaryFastingScreen(
    onBack: () -> Unit,
    viewModel: VoluntaryFastingViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val tokens = SakinahThemeExt.tokens
    val accent = tokens.accentGold
    val context = LocalContext.current
    val isArabic = isArabicLocale()
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    val permissionDeniedMsg = stringResource(R.string.settings_notifications_permission_denied)

    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var showTimeDialog by remember { mutableStateOf(false) }
    var pendingEnableType by remember { mutableStateOf<VoluntaryFastType?>(null) }

    val notifLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        val pending = pendingEnableType
        pendingEnableType = null
        if (granted && pending != null) {
            viewModel.setFastEnabled(pending, true)
        } else if (!granted) {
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
                        text = stringResource(R.string.voluntary_fasting_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = tokens.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("voluntary_fasting_back_button")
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
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            PrimaryTabRow(
                selectedTabIndex = selectedTab,
                containerColor = tokens.background,
                contentColor = accent,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp)
            ) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = {
                        Text(
                            text = stringResource(R.string.fasting_tab_voluntary),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    modifier = Modifier.testTag("fasting_tab_voluntary")
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = {
                        Text(
                            text = stringResource(R.string.fasting_tab_qada),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    modifier = Modifier.testTag("fasting_tab_qada")
                )
                Tab(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    text = {
                        Text(
                            text = stringResource(R.string.fasting_tab_log),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    modifier = Modifier.testTag("fasting_tab_log")
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .weight(1f),
                contentAlignment = Alignment.TopCenter
            ) {
                when (selectedTab) {
                    0 -> VoluntaryTabContent(
                        state = state,
                        isArabic = isArabic,
                        onToggleToday = viewModel::toggleTodayVoluntaryFast,
                        onOpenTimeDialog = { showTimeDialog = true },
                        onToggleFastType = { fastType, wantEnabled ->
                            if (!wantEnabled) {
                                viewModel.setFastEnabled(fastType, false)
                            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                val granted = ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.POST_NOTIFICATIONS
                                ) == PackageManager.PERMISSION_GRANTED
                                if (granted) {
                                    viewModel.setFastEnabled(fastType, true)
                                } else {
                                    pendingEnableType = fastType
                                    notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                }
                            } else {
                                viewModel.setFastEnabled(fastType, true)
                            }
                        }
                    )

                    1 -> QadaTrackingTab(
                        state = state,
                        snackbarHostState = snackbarHostState,
                        onSelectYear = viewModel::selectQadaYear,
                        onAdjustOwed = viewModel::adjustQadaOwed,
                        onToggleTodayQada = viewModel::logTodayQadaFast,
                        onSetReminderEnabled = viewModel::setQadaReminderEnabled,
                        onSetReminderDay = viewModel::setQadaReminderDayOfWeek
                    )

                    else -> FastingLogTab(
                        state = state,
                        onDeleteLog = viewModel::deleteLog
                    )
                }
            }
        }
    }

    if (showTimeDialog) {
        DailyDhikrTimePickerDialog(
            initialHour = state.settings.reminderHour,
            initialMinute = state.settings.reminderMinute,
            onConfirm = { h, m -> viewModel.setReminderTime(h, m) },
            onDismiss = { showTimeDialog = false },
            titleRes = R.string.voluntary_fasting_reminder_time
        )
    }
}

@Composable
private fun VoluntaryTabContent(
    state: VoluntaryFastingUiState,
    isArabic: Boolean,
    onToggleToday: () -> Unit,
    onOpenTimeDialog: () -> Unit,
    onToggleFastType: (VoluntaryFastType, Boolean) -> Unit
) {
    val tokens = SakinahThemeExt.tokens
    val accent = tokens.accentGold
    val context = LocalContext.current

    LazyColumn(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 640.dp),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 36.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            TodayFastingToggleCard(
                todayLogged = state.todayVoluntaryLogged,
                hijriOffset = state.hijriOffset,
                onToggleToday = onToggleToday
            )
        }

        item {
            SakinahCard(
                showPattern = true,
                patternColor = accent,
                accentBorderColor = accent.copy(alpha = 0.45f)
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
                            icon = Icons.Outlined.NightsStay,
                            tint = accent,
                            size = 42.dp,
                            iconSize = 22.dp
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.voluntary_fasting_title),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = accent
                            )
                            Text(
                                text = stringResource(R.string.voluntary_fasting_ramadan_note),
                                style = MaterialTheme.typography.bodySmall,
                                color = tokens.textSecondary
                            )
                        }
                    }
                    HorizontalDivider(color = tokens.cardBorder)
                    val formattedTime = String.format(
                        Locale.US,
                        "%02d:%02d",
                        state.settings.reminderHour,
                        state.settings.reminderMinute
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(onClick = onOpenTimeDialog)
                            .padding(horizontal = 4.dp, vertical = 8.dp)
                            .testTag("voluntary_fasting_time_item"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Schedule,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = stringResource(R.string.voluntary_fasting_reminder_time),
                            style = MaterialTheme.typography.bodyMedium,
                            color = tokens.textPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = accent.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, accent.copy(alpha = 0.45f))
                        ) {
                            Text(
                                text = formattedTime,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = accent,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
            }
        }

        items(
            items = VoluntaryFastType.entries,
            key = { it.name }
        ) { fastType ->
            val enabled = fastType in state.settings.enabledTypes
            SakinahCard(
                showPattern = false,
                accentBorderColor = if (enabled) accent.copy(alpha = 0.5f) else tokens.cardBorder
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 60.dp)
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                        .testTag("fast_item_${fastType.name.lowercase(Locale.ROOT)}"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(fastType.titleRes()),
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = tokens.textPrimary
                        )
                        Text(
                            text = stringResource(fastType.descRes()),
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.textSecondary
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Switch(
                        checked = enabled,
                        onCheckedChange = { wantEnabled -> onToggleFastType(fastType, wantEnabled) },
                        modifier = Modifier.testTag("fast_switch_${fastType.name.lowercase(Locale.ROOT)}")
                    )
                }
            }
        }

        item {
            SakinahCard(
                showPattern = false,
                accentBorderColor = tokens.accentCyan.copy(alpha = 0.4f)
            ) {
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
                            tint = tokens.accentCyan,
                            size = 38.dp,
                            iconSize = 20.dp
                        )
                        Text(
                            text = stringResource(R.string.voluntary_fasting_upcoming_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = tokens.textPrimary
                        )
                    }
                    if (state.isRamadanNow || state.upcomingFasts.isEmpty()) {
                        Text(
                            text = stringResource(R.string.voluntary_fasting_no_upcoming),
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.textSecondary
                        )
                    } else {
                        state.upcomingFasts.take(10).forEachIndexed { idx, upcoming ->
                            if (idx > 0) HorizontalDivider(color = tokens.cardBorder)
                            val hijriLabel = IslamicDateHelper.formatHijri(
                                gregorian = upcoming.date,
                                dayOffset = state.hijriOffset,
                                isArabic = isArabic
                            )
                            val gregLabel = IslamicDateHelper.formatGregorian(
                                gregorian = upcoming.date,
                                isArabic = isArabic
                            )
                            val labels = upcoming.types.joinToString(" · ") {
                                context.getString(it.titleRes())
                            }
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = labels,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = tokens.accentCyan
                                )
                                Text(
                                    text = "$hijriLabel • $gregLabel",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = tokens.textSecondary
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun VoluntaryFastType.titleRes(): Int = when (this) {
    VoluntaryFastType.SHAWWAL_SIX -> R.string.fast_shawwal_title
    VoluntaryFastType.TASUA_ASHURA -> R.string.fast_tasua_ashura_title
    VoluntaryFastType.MONDAY_THURSDAY -> R.string.fast_mon_thu_title
    VoluntaryFastType.DAWUD -> R.string.fast_dawud_title
    VoluntaryFastType.DHUL_HIJJAH_NINE -> R.string.fast_dhul_hijjah_nine_title
    VoluntaryFastType.ARAFAH -> R.string.fast_arafah_title
    VoluntaryFastType.WHITE_DAYS -> R.string.fast_white_days_title
}

private fun VoluntaryFastType.descRes(): Int = when (this) {
    VoluntaryFastType.SHAWWAL_SIX -> R.string.fast_shawwal_desc
    VoluntaryFastType.TASUA_ASHURA -> R.string.fast_tasua_ashura_desc
    VoluntaryFastType.MONDAY_THURSDAY -> R.string.fast_mon_thu_desc
    VoluntaryFastType.DAWUD -> R.string.fast_dawud_desc
    VoluntaryFastType.DHUL_HIJJAH_NINE -> R.string.fast_dhul_hijjah_nine_desc
    VoluntaryFastType.ARAFAH -> R.string.fast_arafah_desc
    VoluntaryFastType.WHITE_DAYS -> R.string.fast_white_days_desc
}
