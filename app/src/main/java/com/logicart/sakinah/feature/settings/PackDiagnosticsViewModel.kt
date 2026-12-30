package com.logicart.sakinah.feature.settings

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.logicart.sakinah.R
import com.logicart.sakinah.core.packs.CdnProbeResult
import com.logicart.sakinah.core.packs.DiagnosticEvent
import com.logicart.sakinah.core.packs.DiagnosticLogger
import com.logicart.sakinah.core.packs.ManifestCache
import com.logicart.sakinah.core.packs.ManifestCacheInfo
import com.logicart.sakinah.core.packs.ManifestCacheStatus
import com.logicart.sakinah.core.packs.ManifestUrls
import com.logicart.sakinah.core.packs.PackAutoDownloader
import com.logicart.sakinah.core.packs.PackManager
import com.logicart.sakinah.core.packs.PackState
import com.logicart.sakinah.core.packs.PackStorage
import com.logicart.sakinah.core.packs.ResolvedPackMeta
import com.logicart.sakinah.core.packs.toMessageRes
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed class CdnCheckStatus {
    data object Idle : CdnCheckStatus()
    data object Checking : CdnCheckStatus()
    data class Done(val result: CdnProbeResult) : CdnCheckStatus()
}

data class CdnStatusRow(
    val index: Int,
    val name: String,
    val url: String,
    val status: CdnCheckStatus = CdnCheckStatus.Idle
)

data class PackDiagnosticRow(
    val id: String,
    val titleRes: Int,
    val essential: Boolean,
    val state: PackState,
    val installedVersion: Int?,
    val latestVersion: Int,
    val sizeBytes: Long,
    val outdated: Boolean
)

data class PackDiagnosticsUiState(
    val cdnRows: List<CdnStatusRow> = (0 until ManifestUrls.manifestUrlCount()).map { i ->
        CdnStatusRow(
            index = i,
            name = ManifestUrls.cdnName(i),
            url = ManifestUrls.manifestUrl(i)
        )
    },
    val cacheInfo: ManifestCacheInfo = ManifestCacheInfo(ManifestCacheStatus.NONE, 0L, 0),
    val manifestPackCount: Int = 0,
    val isRefreshingManifest: Boolean = false,
    val packs: List<PackDiagnosticRow> = emptyList(),
    val storageRootPath: String = "",
    val usedBytes: Long = 0L,
    val freeBytes: Long = 0L,
    val logs: List<DiagnosticEvent> = emptyList(),
    val statusMessageRes: Int? = null
)

@HiltViewModel
class PackDiagnosticsViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val packManager: PackManager,
    private val packAutoDownloader: PackAutoDownloader
) : ViewModel() {

    private var cdnProbeRunner: suspend (Int, String) -> CdnProbeResult = { idx, url ->
        ManifestCache.probeCdn(index = idx, urlString = url)
    }

    private val _uiState = MutableStateFlow(PackDiagnosticsUiState())
    val uiState: StateFlow<PackDiagnosticsUiState> = _uiState.asStateFlow()

    init {
        refreshSnapshot()
        observeFlows()
        testAllCdns()
    }

    internal fun setCdnProbeRunnerForTest(runner: suspend (Int, String) -> CdnProbeResult) {
        cdnProbeRunner = runner
    }

    private fun observeFlows() {
        viewModelScope.launch {
            packManager.states.collect {
                refreshSnapshot()
            }
        }
        viewModelScope.launch {
            packManager.manifest.collect {
                refreshSnapshot()
            }
        }
        viewModelScope.launch {
            DiagnosticLogger.events.collect {
                _uiState.update { it.copy(logs = DiagnosticLogger.recent(20)) }
            }
        }
    }

    fun refreshSnapshot() {
        val metas = packManager.allResolvedMeta()
        val stateMap = packManager.states.value
        val packRows = metas.map { meta: ResolvedPackMeta ->
            val state = stateMap[meta.id] ?: PackState.NotInstalled
            val installedVer = packManager.installedVersion(meta.id)
            PackDiagnosticRow(
                id = meta.id,
                titleRes = meta.titleRes,
                essential = meta.essential,
                state = state,
                installedVersion = installedVer,
                latestVersion = meta.version,
                sizeBytes = (state as? PackState.Installed)?.sizeBytes?.takeIf { it > 0L } ?: meta.sizeBytes,
                outdated = installedVer != null && installedVer < meta.version
            )
        }
        _uiState.update { current ->
            current.copy(
                cacheInfo = ManifestCache.readCacheInfo(context),
                manifestPackCount = packManager.manifest.value.packs.size,
                packs = packRows,
                storageRootPath = PackStorage.packsRoot(context).absolutePath,
                usedBytes = PackStorage.totalInstalledBytes(context),
                freeBytes = PackStorage.freeSpaceBytes(context),
                logs = DiagnosticLogger.recent(20)
            )
        }
    }

    fun testAllCdns() {
        for (i in 0 until ManifestUrls.manifestUrlCount()) {
            testCdn(i)
        }
    }

    fun testCdn(index: Int) {
        if (index !in 0 until ManifestUrls.manifestUrlCount()) return
        val url = ManifestUrls.manifestUrl(index)
        updateCdnStatus(index, CdnCheckStatus.Checking)
        viewModelScope.launch {
            val result = cdnProbeRunner(index, url)
            updateCdnStatus(index, CdnCheckStatus.Done(result))
        }
    }

    private fun updateCdnStatus(index: Int, status: CdnCheckStatus) {
        _uiState.update { current ->
            current.copy(
                cdnRows = current.cdnRows.map { row ->
                    if (row.index == index) row.copy(status = status) else row
                }
            )
        }
    }

    fun refreshManifest() {
        viewModelScope.launch {
            _uiState.update { it.copy(isRefreshingManifest = true) }
            val result = packManager.refreshManifest(forceRefresh = true)
            _uiState.update { current ->
                current.copy(
                    isRefreshingManifest = false,
                    statusMessageRes = when {
                        result.fromNetwork -> R.string.pack_mgmt_catalog_updated
                        result.detailedError != null -> result.detailedError.toMessageRes()
                        result.error != null -> result.error.toMessageRes()
                        else -> R.string.pack_mgmt_catalog_updated
                    }
                )
            }
            refreshSnapshot()
        }
    }

    fun clearCache() {
        packManager.clearManifestCache()
        _uiState.update { it.copy(statusMessageRes = R.string.pack_diag_cache_cleared) }
        refreshSnapshot()
    }

    fun deleteAllPacks() {
        packAutoDownloader.cancelAll()
        packManager.deleteAllPacks()
        _uiState.update { it.copy(statusMessageRes = R.string.pack_diag_all_deleted) }
        refreshSnapshot()
    }

    fun clearStatusMessage() {
        _uiState.update { it.copy(statusMessageRes = null) }
    }
}
