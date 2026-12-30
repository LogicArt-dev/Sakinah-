package com.logicart.sakinah.feature.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.BugReport
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.logicart.sakinah.R
import com.logicart.sakinah.core.design.SakinahThemeExt
import com.logicart.sakinah.core.packs.PackState
import com.logicart.sakinah.core.packs.ResolvedPackMeta
import com.logicart.sakinah.core.packs.toMessageRes
import com.logicart.sakinah.core.packs.ui.formatPackSizeText
import com.logicart.sakinah.core.ui.SakinahCard

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ContentManagementScreen(
    onBack: () -> Unit,
    onOpenDiagnostics: () -> Unit = {},
    viewModel: ContentManagementViewModel = hiltViewModel()
) {
    val tokens = SakinahThemeExt.tokens
    val context = LocalContext.current
    val packStates by viewModel.packStates.collectAsStateWithLifecycle()
    val outdatedPackIds by viewModel.outdatedPackIds.collectAsStateWithLifecycle()
    val packMetas by viewModel.packMetas.collectAsStateWithLifecycle()
    val wifiOnly by viewModel.wifiOnly.collectAsStateWithLifecycle()
    val autoDownload by viewModel.autoDownloadEnabled.collectAsStateWithLifecycle()
    val totalInstalledBytes by viewModel.totalInstalledBytes.collectAsStateWithLifecycle()
    val isRefreshing by viewModel.isRefreshing.collectAsStateWithLifecycle()
    val statusMessageRes by viewModel.statusMessageRes.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    var packPendingDelete by remember { mutableStateOf<ResolvedPackMeta?>(null) }

    LaunchedEffect(statusMessageRes) {
        val msgId = statusMessageRes ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(context.getString(msgId))
        viewModel.clearStatusMessage()
    }

    packPendingDelete?.let { target ->
        val title = stringResource(target.titleRes)
        val installedBytes = (packStates[target.id] as? PackState.Installed)?.sizeBytes ?: target.sizeBytes
        val sizeStr = formatPackSizeText(context, installedBytes)
        AlertDialog(
            onDismissRequest = { packPendingDelete = null },
            title = { Text(stringResource(R.string.pack_mgmt_delete_confirm_title, title)) },
            text = { Text(stringResource(R.string.pack_mgmt_delete_confirm_body, sizeStr)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.deletePack(target.id)
                        packPendingDelete = null
                    },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("pack_delete_confirm_btn")
                ) {
                    Text(
                        text = stringResource(R.string.pack_action_delete),
                        color = MaterialTheme.colorScheme.error
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { packPendingDelete = null },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text(stringResource(R.string.pack_action_cancel))
                }
            }
        )
    }

    Scaffold(
        containerColor = tokens.background,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.settings_content_management_title),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("content_mgmt_back_btn")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = stringResource(R.string.knowledge_back)
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = tokens.background,
                    titleContentColor = tokens.textPrimary,
                    navigationIconContentColor = tokens.textPrimary
                )
            )
        }
    ) { innerPadding ->
        val installedCount = packStates.values.count { it is PackState.Installed }
        val hasMissing = installedCount < packMetas.size
        val storageText = if (totalInstalledBytes == 0L) {
            "0.0 MB"
        } else {
            formatPackSizeText(context, totalInstalledBytes)
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "summary_card") {
                SakinahCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 600.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Storage,
                                contentDescription = null,
                                tint = tokens.accentPrimary
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.pack_mgmt_storage_summary, storageText),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = tokens.textPrimary
                                )
                                Text(
                                    text = stringResource(
                                        R.string.settings_content_management_subtitle,
                                        installedCount,
                                        packMetas.size,
                                        storageText
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = tokens.textSecondary
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (hasMissing) {
                                Button(
                                    onClick = { viewModel.downloadAllMissing() },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = tokens.accentPrimary,
                                        contentColor = tokens.onAccentPrimary
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("pack_mgmt_download_missing_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.CloudDownload,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(stringResource(R.string.pack_action_download_missing))
                                }
                            }
                            OutlinedButton(
                                onClick = { viewModel.refreshCatalog() },
                                enabled = !isRefreshing,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("pack_mgmt_refresh_btn")
                            ) {
                                if (isRefreshing) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        strokeWidth = 2.dp
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Outlined.Refresh,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(stringResource(R.string.pack_action_refresh_catalog))
                            }
                        }
                    }
                }
            }

            item(key = "prefs_card") {
                SakinahCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 600.dp)
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                                Text(
                                    text = stringResource(R.string.pack_mgmt_wifi_only_title),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = tokens.textPrimary
                                )
                                Text(
                                    text = stringResource(R.string.pack_mgmt_wifi_only_subtitle),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = tokens.textSecondary
                                )
                            }
                            Switch(
                                checked = wifiOnly,
                                onCheckedChange = { viewModel.setWifiOnly(it) },
                                modifier = Modifier.testTag("pack_mgmt_wifi_switch")
                            )
                        }

                        HorizontalDivider(color = tokens.cardBorder)

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                                Text(
                                    text = stringResource(R.string.pack_mgmt_auto_download_title),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = tokens.textPrimary
                                )
                                Text(
                                    text = stringResource(R.string.pack_mgmt_auto_download_subtitle),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = tokens.textSecondary
                                )
                            }
                            Switch(
                                checked = autoDownload,
                                onCheckedChange = { viewModel.setAutoDownloadEnabled(it) },
                                modifier = Modifier.testTag("pack_mgmt_auto_switch")
                            )
                        }
                    }
                }
            }

            items(packMetas, key = { it.id }) { meta ->
                val state = packStates[meta.id] ?: PackState.NotInstalled
                val isOutdated = meta.id in outdatedPackIds
                PackManagementItemCard(
                    meta = meta,
                    state = state,
                    isOutdated = isOutdated,
                    onDownload = { viewModel.downloadPack(meta.id) },
                    onUpdate = { viewModel.updatePack(meta.id) },
                    onCancel = { viewModel.cancelPack(meta.id) },
                    onRequestDelete = { packPendingDelete = meta }
                )
            }

            item(key = "diagnostics_entry") {
                Spacer(modifier = Modifier.height(4.dp))
                OutlinedButton(
                    onClick = onOpenDiagnostics,
                    border = BorderStroke(1.dp, tokens.cardBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 600.dp)
                        .heightIn(min = 48.dp)
                        .testTag("content_mgmt_diagnostics_btn")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.BugReport,
                        contentDescription = null,
                        tint = tokens.accentPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.pack_diag_open_btn),
                        color = tokens.textPrimary
                    )
                }
            }
        }
    }
}

@Composable
private fun PackManagementItemCard(
    meta: ResolvedPackMeta,
    state: PackState,
    isOutdated: Boolean,
    onDownload: () -> Unit,
    onUpdate: () -> Unit,
    onCancel: () -> Unit,
    onRequestDelete: () -> Unit
) {
    val tokens = SakinahThemeExt.tokens
    val context = LocalContext.current
    val sizeText = formatPackSizeText(
        context,
        (state as? PackState.Installed)?.sizeBytes?.takeIf { it > 0L } ?: meta.sizeBytes
    )

    SakinahCard(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 600.dp)
            .testTag("pack_mgmt_card_${meta.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                    Text(
                        text = stringResource(meta.titleRes),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = tokens.textPrimary
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = stringResource(meta.descRes),
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.textSecondary
                    )
                }
                Text(
                    text = sizeText,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = tokens.textSecondary
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (meta.essential) {
                        tokens.accentPrimary.copy(alpha = 0.14f)
                    } else {
                        tokens.surfaceVariant
                    }
                ) {
                    Text(
                        text = stringResource(
                            if (meta.essential) R.string.pack_badge_essential else R.string.pack_badge_optional
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (meta.essential) tokens.accentPrimary else tokens.textSecondary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }

                when (state) {
                    is PackState.Installed -> {
                        if (isOutdated) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = tokens.accentWarm.copy(alpha = 0.14f)
                            ) {
                                Text(
                                    text = stringResource(R.string.pack_badge_update_available),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = tokens.accentWarm,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        } else {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = tokens.accentSuccess.copy(alpha = 0.14f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.CheckCircle,
                                        contentDescription = null,
                                        tint = tokens.accentSuccess,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = stringResource(R.string.pack_badge_installed),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = tokens.accentSuccess
                                    )
                                }
                            }
                        }
                    }

                    PackState.NotInstalled -> {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = tokens.accentWarm.copy(alpha = 0.14f)
                        ) {
                            Text(
                                text = stringResource(R.string.pack_badge_needs_download),
                                style = MaterialTheme.typography.labelSmall,
                                color = tokens.accentWarm,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }

                    else -> Unit
                }
            }

            when (state) {
                is PackState.Downloading -> {
                    LinearProgressIndicator(
                        progress = { state.progressPercent.coerceIn(0, 100) / 100f },
                        modifier = Modifier.fillMaxWidth(),
                        color = tokens.accentPrimary,
                        trackColor = tokens.surfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.pack_progress_percent, state.progressPercent, sizeText),
                            style = MaterialTheme.typography.labelMedium,
                            color = tokens.textSecondary
                        )
                        TextButton(
                            onClick = onCancel,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("pack_mgmt_cancel_${meta.id}")
                        ) {
                            Text(stringResource(R.string.pack_action_cancel))
                        }
                    }
                }

                PackState.Queued -> {
                    LinearProgressIndicator(
                        modifier = Modifier.fillMaxWidth(),
                        color = tokens.accentPrimary,
                        trackColor = tokens.surfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(
                            onClick = onCancel,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("pack_mgmt_cancel_${meta.id}")
                        ) {
                            Text(stringResource(R.string.pack_action_cancel))
                        }
                    }
                }

                PackState.Verifying -> {
                    LinearProgressIndicator(
                        modifier = Modifier.fillMaxWidth(),
                        color = tokens.accentSuccess,
                        trackColor = tokens.surfaceVariant
                    )
                    Text(
                        text = stringResource(R.string.pack_verifying),
                        style = MaterialTheme.typography.labelMedium,
                        color = tokens.textSecondary
                    )
                }

                is PackState.Failed -> {
                    Text(
                        text = stringResource(state.error.toMessageRes()),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                    OutlinedButton(
                        onClick = onDownload,
                        border = BorderStroke(1.dp, tokens.accentPrimary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("pack_mgmt_retry_${meta.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Refresh,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.pack_action_retry))
                    }
                }

                is PackState.Installed -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (isOutdated) {
                            Button(
                                onClick = onUpdate,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = tokens.accentPrimary,
                                    contentColor = tokens.onAccentPrimary
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("pack_mgmt_update_${meta.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.CloudDownload,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(stringResource(R.string.pack_action_update))
                            }
                        }
                        OutlinedButton(
                            onClick = onRequestDelete,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("pack_mgmt_delete_${meta.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.DeleteOutline,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.pack_action_delete),
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }

                PackState.NotInstalled -> {
                    Button(
                        onClick = onDownload,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = tokens.accentPrimary,
                            contentColor = tokens.onAccentPrimary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("pack_mgmt_download_${meta.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CloudDownload,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.pack_action_download))
                    }
                }
            }
        }
    }
}
