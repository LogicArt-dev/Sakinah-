package com.logicart.sakinah.feature.settings

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.work.ExistingWorkPolicy
import com.logicart.sakinah.R
import com.logicart.sakinah.core.data.prefs.SettingsRepository
import com.logicart.sakinah.core.packs.PackAutoDownloader
import com.logicart.sakinah.core.packs.PackCatalog
import com.logicart.sakinah.core.packs.PackManager
import com.logicart.sakinah.core.packs.PackState
import com.logicart.sakinah.core.packs.PackStorage
import com.logicart.sakinah.core.packs.ResolvedPackMeta
import com.logicart.sakinah.core.packs.toMessageRes
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ContentManagementViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val packManager: PackManager,
    private val packAutoDownloader: PackAutoDownloader,
    private val settingsRepository: SettingsRepository
) : ViewModel() {

    val packStates: StateFlow<Map<String, PackState>> = packManager.states
    val outdatedPackIds: StateFlow<Set<String>> = packManager.outdatedPackIds

    val packMetas: StateFlow<List<ResolvedPackMeta>> = packManager.manifest
        .map { manifest ->
            PackCatalog.ALL_IDS.mapNotNull { id -> PackCatalog.resolveMeta(id, manifest) }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = packManager.allResolvedMeta()
        )

    val wifiOnly: StateFlow<Boolean> = settingsRepository.packWifiOnly
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), true)

    val autoDownloadEnabled: StateFlow<Boolean> = settingsRepository.packAutoDownloadEnabled
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), true)

    val totalInstalledBytes: StateFlow<Long> = packStates
        .map { PackStorage.totalInstalledBytes(context) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), PackStorage.totalInstalledBytes(context))

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    private val _statusMessageRes = MutableStateFlow<Int?>(null)
    val statusMessageRes: StateFlow<Int?> = _statusMessageRes.asStateFlow()

    init {
        packManager.refreshInstalledStates()
    }

    fun downloadPack(packId: String) {
        viewModelScope.launch {
            val isWifiOnly = settingsRepository.isPackWifiOnly()
            packManager.enqueueDownload(
                packId = packId,
                wifiOnly = isWifiOnly,
                existingPolicy = ExistingWorkPolicy.REPLACE
            )
        }
    }

    fun updatePack(packId: String) {
        viewModelScope.launch {
            val isWifiOnly = settingsRepository.isPackWifiOnly()
            packManager.enqueueDownload(
                packId = packId,
                wifiOnly = isWifiOnly,
                existingPolicy = ExistingWorkPolicy.REPLACE,
                forceUpdate = true
            )
        }
    }

    fun downloadAllMissing() {
        viewModelScope.launch {
            val isWifiOnly = settingsRepository.isPackWifiOnly()
            packManager.enqueueMissing(essentialOnly = false, wifiOnly = isWifiOnly)
        }
    }

    fun cancelPack(packId: String) {
        packManager.cancelDownload(packId)
    }

    fun deletePack(packId: String) {
        packManager.deletePack(packId)
    }

    fun setWifiOnly(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setPackWifiOnly(enabled)
            // Re-enqueue active/failed downloads with the updated constraint if needed
            val statesSnapshot = packStates.value
            statesSnapshot.forEach { (id, state) ->
                if (state is PackState.Queued || state is PackState.Downloading) {
                    packManager.enqueueDownload(
                        packId = id,
                        wifiOnly = enabled,
                        existingPolicy = ExistingWorkPolicy.REPLACE
                    )
                }
            }
        }
    }

    fun setAutoDownloadEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setPackAutoDownloadEnabled(enabled)
            if (enabled) {
                packAutoDownloader.checkAndAutoDownload()
            }
        }
    }

    fun refreshCatalog() {
        viewModelScope.launch {
            _isRefreshing.value = true
            val result = packManager.refreshManifest(forceRefresh = true)
            _isRefreshing.value = false
            _statusMessageRes.value = when {
                result.fromNetwork -> R.string.pack_mgmt_catalog_updated
                result.detailedError != null -> result.detailedError.toMessageRes()
                result.error != null -> R.string.pack_error_manifest
                else -> R.string.pack_mgmt_catalog_updated
            }
        }
    }

    fun clearStatusMessage() {
        _statusMessageRes.value = null
    }
}
