package com.logicart.sakinah.feature.settings

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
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
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.NetworkCheck
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.logicart.sakinah.R
import com.logicart.sakinah.core.design.SakinahThemeExt
import com.logicart.sakinah.core.packs.DiagnosticEvent
import com.logicart.sakinah.core.packs.DiagnosticLogger
import com.logicart.sakinah.core.packs.ManifestCacheStatus
import com.logicart.sakinah.core.packs.PackState
import com.logicart.sakinah.core.packs.ui.formatPackSizeText
import com.logicart.sakinah.core.ui.SakinahCard
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PackDiagnosticsScreen(
    onBack: () -> Unit,
    viewModel: PackDiagnosticsViewModel = hiltViewModel()
) {
    val tokens = SakinahThemeExt.tokens
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var showDeleteAllDialog by remember { mutableStateOf(false) }

    LaunchedEffect(uiState.statusMessageRes) {
        val msgRes = uiState.statusMessageRes ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(context.getString(msgRes))
        viewModel.clearStatusMessage()
    }

    if (showDeleteAllDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteAllDialog = false },
            title = { Text(stringResource(R.string.pack_diag_delete_all_confirm_title)) },
            text = { Text(stringResource(R.string.pack_diag_delete_all_confirm_body)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.deleteAllPacks()
                        showDeleteAllDialog = false
                    },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("pack_diag_delete_all_confirm_btn")
                ) {
                    Text(
                        text = stringResource(R.string.pack_diag_delete_all_btn),
                        color = MaterialTheme.colorScheme.error
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showDeleteAllDialog = false },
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
                        text = stringResource(R.string.pack_diag_title),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("pack_diag_back_btn")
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
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // 1) CDN Status Section
            item(key = "cdn_header") {
                DiagnosticsSectionHeader(
                    icon = Icons.Outlined.NetworkCheck,
                    title = stringResource(R.string.pack_diag_section_cdn)
                )
            }
            items(uiState.cdnRows, key = { "cdn_${it.index}" }) { row ->
                CdnStatusCard(
                    row = row,
                    onTest = { viewModel.testCdn(row.index) }
                )
            }

            // 2) Manifest Section
            item(key = "manifest_section") {
                Spacer(modifier = Modifier.height(4.dp))
                ManifestStatusCard(
                    uiState = uiState,
                    onRefresh = { viewModel.refreshManifest() },
                    onClearCache = { viewModel.clearCache() }
                )
            }

            // 3) Packs Status Section
            item(key = "packs_section") {
                Spacer(modifier = Modifier.height(4.dp))
                PacksStatusTableCard(packs = uiState.packs)
            }

            // 4) Storage Section
            item(key = "storage_section") {
                Spacer(modifier = Modifier.height(4.dp))
                StorageStatusCard(
                    rootPath = uiState.storageRootPath,
                    usedBytes = uiState.usedBytes,
                    freeBytes = uiState.freeBytes,
                    onDeleteAll = { showDeleteAllDialog = true }
                )
            }

            // 5) Log Viewer Section
            item(key = "log_section") {
                Spacer(modifier = Modifier.height(4.dp))
                LogViewerCard(
                    logs = uiState.logs,
                    onCopy = {
                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                        cm?.setPrimaryClip(ClipData.newPlainText("sakinah_pack_diag", DiagnosticLogger.formatForClipboard()))
                    }
                )
            }
        }
    }
}

@Composable
private fun DiagnosticsSectionHeader(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String
) {
    val tokens = SakinahThemeExt.tokens
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 600.dp)
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tokens.accentPrimary,
            modifier = Modifier.size(20.dp)
        )
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = tokens.textPrimary
        )
    }
}

@Composable
private fun CdnStatusCard(
    row: CdnStatusRow,
    onTest: () -> Unit
) {
    val tokens = SakinahThemeExt.tokens
    SakinahCard(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 600.dp)
            .testTag("pack_diag_cdn_${row.index}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = row.name,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = tokens.textPrimary
                )
                when (val s = row.status) {
                    CdnCheckStatus.Idle -> Unit
                    CdnCheckStatus.Checking -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                            Text(
                                text = stringResource(R.string.pack_diag_cdn_checking),
                                style = MaterialTheme.typography.labelSmall,
                                color = tokens.textSecondary
                            )
                        }
                    }
                    is CdnCheckStatus.Done -> {
                        val ok = s.result.reachable
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = (if (ok) tokens.accentSuccess else MaterialTheme.colorScheme.error).copy(alpha = 0.14f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = if (ok) Icons.Outlined.CheckCircle else Icons.Outlined.ErrorOutline,
                                    contentDescription = null,
                                    tint = if (ok) tokens.accentSuccess else MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = stringResource(
                                        if (ok) R.string.pack_diag_cdn_ok else R.string.pack_diag_cdn_fail
                                    ),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (ok) tokens.accentSuccess else MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                }
            }

            Text(
                text = row.url,
                style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                color = tokens.textSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                val detailText = when (val s = row.status) {
                    is CdnCheckStatus.Done -> {
                        val r = s.result
                        if (r.reachable) {
                            stringResource(
                                R.string.pack_diag_cdn_metrics_ok,
                                r.httpCode ?: 200,
                                r.packCount ?: 0,
                                r.responseTimeMs
                            )
                        } else {
                            stringResource(
                                R.string.pack_diag_cdn_metrics_fail,
                                r.error ?: "Error",
                                r.responseTimeMs
                            )
                        }
                    }
                    else -> ""
                }
                Text(
                    text = detailText,
                    style = MaterialTheme.typography.labelSmall,
                    color = tokens.textSecondary,
                    modifier = Modifier.weight(1f).padding(end = 8.dp)
                )
                OutlinedButton(
                    onClick = onTest,
                    enabled = row.status !is CdnCheckStatus.Checking,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("pack_diag_test_cdn_${row.index}")
                ) {
                    Text(stringResource(R.string.pack_diag_test_btn))
                }
            }
        }
    }
}

@Composable
private fun ManifestStatusCard(
    uiState: PackDiagnosticsUiState,
    onRefresh: () -> Unit,
    onClearCache: () -> Unit
) {
    val tokens = SakinahThemeExt.tokens
    val cacheStatusText = when (uiState.cacheInfo.status) {
        ManifestCacheStatus.FRESH -> stringResource(R.string.pack_diag_cache_fresh)
        ManifestCacheStatus.STALE -> stringResource(R.string.pack_diag_cache_stale)
        ManifestCacheStatus.NONE -> stringResource(R.string.pack_diag_cache_none)
    }
    val fmt = remember { SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US) }
    val lastFetchStr = if (uiState.cacheInfo.fetchedAtMs > 0L) {
        fmt.format(Date(uiState.cacheInfo.fetchedAtMs))
    } else {
        "—"
    }

    SakinahCard(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 600.dp)
            .testTag("pack_diag_manifest_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = stringResource(R.string.pack_diag_section_manifest),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = tokens.textPrimary
            )
            Text(
                text = stringResource(R.string.pack_diag_cache_status_line, cacheStatusText),
                style = MaterialTheme.typography.bodySmall,
                color = tokens.textSecondary
            )
            Text(
                text = stringResource(R.string.pack_diag_last_fetch_line, lastFetchStr),
                style = MaterialTheme.typography.bodySmall,
                color = tokens.textSecondary
            )
            Text(
                text = stringResource(R.string.pack_diag_pack_count_line, uiState.manifestPackCount),
                style = MaterialTheme.typography.bodySmall,
                color = tokens.textSecondary
            )
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onRefresh,
                    enabled = !uiState.isRefreshingManifest,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("pack_diag_refresh_manifest_btn")
                ) {
                    if (uiState.isRefreshingManifest) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.pack_action_refresh_catalog), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                OutlinedButton(
                    onClick = onClearCache,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("pack_diag_clear_cache_btn")
                ) {
                    Text(stringResource(R.string.pack_diag_clear_cache_btn), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

@Composable
private fun PacksStatusTableCard(packs: List<PackDiagnosticRow>) {
    val tokens = SakinahThemeExt.tokens
    val context = LocalContext.current
    SakinahCard(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 600.dp)
            .testTag("pack_diag_packs_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = stringResource(R.string.pack_diag_section_packs),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = tokens.textPrimary
            )
            packs.forEachIndexed { idx, row ->
                val stateLabel = when (row.state) {
                    is PackState.Installed -> if (row.outdated) {
                        stringResource(R.string.pack_badge_update_available)
                    } else {
                        stringResource(R.string.pack_badge_installed)
                    }
                    PackState.NotInstalled -> stringResource(R.string.pack_badge_needs_download)
                    PackState.Queued -> "Queued"
                    is PackState.Downloading -> "${row.state.progressPercent}%"
                    PackState.Verifying -> stringResource(R.string.pack_verifying)
                    is PackState.Failed -> "Failed (${row.state.error.name})"
                }
                val verLabel = if (row.installedVersion != null) {
                    "v${row.installedVersion}/v${row.latestVersion}"
                } else {
                    "—/v${row.latestVersion}"
                }
                val essentialTag = if (row.essential) {
                    stringResource(R.string.pack_badge_essential)
                } else {
                    stringResource(R.string.pack_badge_optional)
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                        Text(
                            text = "${row.id} • $essentialTag",
                            style = MaterialTheme.typography.labelMedium.copy(fontFamily = FontFamily.Monospace),
                            color = tokens.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "$stateLabel • $verLabel",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (row.outdated) tokens.accentWarm else tokens.textSecondary
                        )
                    }
                    Text(
                        text = formatPackSizeText(context, row.sizeBytes),
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.textSecondary
                    )
                }
                if (idx < packs.lastIndex) {
                    HorizontalDivider(color = tokens.cardBorder)
                }
            }
        }
    }
}

@Composable
private fun StorageStatusCard(
    rootPath: String,
    usedBytes: Long,
    freeBytes: Long,
    onDeleteAll: () -> Unit
) {
    val tokens = SakinahThemeExt.tokens
    val context = LocalContext.current
    SakinahCard(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 600.dp)
            .testTag("pack_diag_storage_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Outlined.Storage, contentDescription = null, tint = tokens.accentPrimary)
                Text(
                    text = stringResource(R.string.pack_diag_section_storage),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = tokens.textPrimary
                )
            }
            Text(
                text = rootPath,
                style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                color = tokens.textSecondary
            )
            Text(
                text = stringResource(
                    R.string.pack_diag_storage_used_line,
                    if (usedBytes == 0L) "0.0 MB" else formatPackSizeText(context, usedBytes)
                ),
                style = MaterialTheme.typography.bodySmall,
                color = tokens.textSecondary
            )
            Text(
                text = stringResource(
                    R.string.pack_diag_storage_free_line,
                    formatPackSizeText(context, freeBytes)
                ),
                style = MaterialTheme.typography.bodySmall,
                color = tokens.textSecondary
            )
            OutlinedButton(
                onClick = onDeleteAll,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("pack_diag_delete_all_btn")
            ) {
                Icon(Icons.Outlined.DeleteSweep, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(stringResource(R.string.pack_diag_delete_all_btn))
            }
        }
    }
}

@Composable
private fun LogViewerCard(
    logs: List<DiagnosticEvent>,
    onCopy: () -> Unit
) {
    val tokens = SakinahThemeExt.tokens
    val fmt = remember { SimpleDateFormat("HH:mm:ss", Locale.US) }
    SakinahCard(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 600.dp)
            .testTag("pack_diag_logs_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Outlined.BugReport, contentDescription = null, tint = tokens.accentPrimary)
                    Text(
                        text = stringResource(R.string.pack_diag_section_logs),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = tokens.textPrimary
                    )
                }
                TextButton(
                    onClick = onCopy,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("pack_diag_copy_logs_btn")
                ) {
                    Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(stringResource(R.string.pack_diag_copy_logs_btn))
                }
            }
            if (logs.isEmpty()) {
                Text(
                    text = stringResource(R.string.pack_diag_logs_empty),
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.textSecondary
                )
            } else {
                logs.forEach { ev ->
                    Text(
                        text = "[${fmt.format(Date(ev.timestampMs))}] ${ev.type}: ${ev.message}",
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                        color = tokens.textSecondary
                    )
                }
            }
        }
    }
}
