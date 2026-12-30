package com.logicart.sakinah.core.packs

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PackManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val _states = MutableStateFlow<Map<String, PackState>>(buildInitialStates())
    val states: StateFlow<Map<String, PackState>> = _states.asStateFlow()

    private val _manifest = MutableStateFlow(loadInitialManifest())
    val manifest: StateFlow<PackManifest> = _manifest.asStateFlow()

    private val _packChangedTick = MutableStateFlow(0L)
    val packChangedTick: StateFlow<Long> = _packChangedTick.asStateFlow()

    private var onPackStorageChangedListener: ((String) -> Unit)? = null

    fun setOnPackStorageChangedListener(listener: (String) -> Unit) {
        onPackStorageChangedListener = listener
    }

    private fun loadInitialManifest(): PackManifest {
        return ManifestCache.readStaleFallback(context) ?: PackCatalog.bundledFallbackManifest()
    }

    private fun buildInitialStates(): Map<String, PackState> {
        return PackCatalog.ALL_IDS.associateWith { id ->
            if (PackStorage.isPackInstalled(context, id)) {
                PackState.Installed(
                    sizeBytes = PackStorage.installedSizeBytes(context, id),
                    installedAtMs = PackStorage.installedAtMs(context, id)
                )
            } else {
                PackState.NotInstalled
            }
        }
    }

    fun refreshInstalledStates() {
        _states.update { current ->
            PackCatalog.ALL_IDS.associateWith { id ->
                val existing = current[id]
                if (PackStorage.isPackInstalled(context, id)) {
                    PackState.Installed(
                        sizeBytes = PackStorage.installedSizeBytes(context, id),
                        installedAtMs = PackStorage.installedAtMs(context, id)
                    )
                } else if (existing is PackState.Queued || existing is PackState.Downloading || existing is PackState.Verifying) {
                    existing
                } else {
                    PackState.NotInstalled
                }
            }
        }
    }

    fun isInstalled(packId: String): Boolean =
        _states.value[packId] is PackState.Installed || PackStorage.isPackInstalled(context, packId)

    fun areAllEssentialInstalled(): Boolean =
        PackCatalog.ESSENTIAL_IDS.all { isInstalled(it) }

    fun resolveMeta(packId: String): ResolvedPackMeta? =
        PackCatalog.resolveMeta(packId, _manifest.value)

    fun allResolvedMeta(): List<ResolvedPackMeta> =
        PackCatalog.ALL_IDS.mapNotNull { resolveMeta(it) }

    suspend fun refreshManifest(forceRefresh: Boolean = true): ManifestLoadResult {
        val result = ManifestCache.getManifest(context, forceRefresh = forceRefresh)
        _manifest.value = result.manifest
        return result
    }

    fun enqueueDownload(
        packId: String,
        wifiOnly: Boolean,
        existingPolicy: ExistingWorkPolicy = ExistingWorkPolicy.KEEP
    ) {
        if (PackCatalog.byId(packId) == null) return
        if (PackStorage.isPackInstalled(context, packId)) {
            refreshInstalledStates()
            return
        }

        val currentState = _states.value[packId]
        if (existingPolicy == ExistingWorkPolicy.KEEP &&
            (currentState is PackState.Queued || currentState is PackState.Downloading || currentState is PackState.Verifying)
        ) {
            return
        }

        updateStateInternal(packId, PackState.Queued)

        val constraints = Constraints.Builder()
            .setRequiredNetworkType(if (wifiOnly) NetworkType.UNMETERED else NetworkType.CONNECTED)
            .setRequiresStorageNotLow(true)
            .build()

        val request = OneTimeWorkRequestBuilder<PackDownloadWorker>()
            .setConstraints(constraints)
            .setInputData(workDataOf(PackDownloadWorker.KEY_PACK_ID to packId))
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 15L, TimeUnit.SECONDS)
            .addTag(WORK_TAG_PACK_DOWNLOAD)
            .addTag(packTag(packId))
            .build()

        WorkManager.getInstance(context)
            .enqueueUniqueWork(uniqueWorkName(packId), existingPolicy, request)
    }

    fun enqueueMissing(essentialOnly: Boolean, wifiOnly: Boolean) {
        val targetIds = if (essentialOnly) PackCatalog.ESSENTIAL_IDS else PackCatalog.ALL_IDS
        targetIds.forEach { packId ->
            if (!isInstalled(packId)) {
                enqueueDownload(packId = packId, wifiOnly = wifiOnly, existingPolicy = ExistingWorkPolicy.KEEP)
            }
        }
    }

    fun cancelDownload(packId: String) {
        WorkManager.getInstance(context).cancelUniqueWork(uniqueWorkName(packId))
        PackStorage.cleanupTempFiles(context, packId)
        val restored = if (PackStorage.isPackInstalled(context, packId)) {
            PackState.Installed(
                sizeBytes = PackStorage.installedSizeBytes(context, packId),
                installedAtMs = PackStorage.installedAtMs(context, packId)
            )
        } else {
            PackState.NotInstalled
        }
        updateStateInternal(packId, restored, forceNotificationUpdate = true)
    }

    fun cancelAll() {
        WorkManager.getInstance(context).cancelAllWorkByTag(WORK_TAG_PACK_DOWNLOAD)
        PackCatalog.ALL_IDS.forEach { packId ->
            PackStorage.cleanupTempFiles(context, packId)
        }
        _states.update {
            PackCatalog.ALL_IDS.associateWith { id ->
                if (PackStorage.isPackInstalled(context, id)) {
                    PackState.Installed(
                        sizeBytes = PackStorage.installedSizeBytes(context, id),
                        installedAtMs = PackStorage.installedAtMs(context, id)
                    )
                } else {
                    PackState.NotInstalled
                }
            }
        }
        PackNotificationHelper.cancelAggregate(context)
    }

    fun deletePack(packId: String): Boolean {
        WorkManager.getInstance(context).cancelUniqueWork(uniqueWorkName(packId))
        val deleted = PackStorage.deletePack(context, packId)
        if (deleted) {
            invalidateContentLoaders(packId)
            onPackStorageChangedListener?.invoke(packId)
            _packChangedTick.update { it + 1L }
            updateStateInternal(packId, PackState.NotInstalled, forceNotificationUpdate = true)
        }
        return deleted
    }

    fun updateWorkerState(
        packId: String,
        newState: PackState,
        notifyReadyIfQueueFinished: Boolean = false
    ) {
        if (newState is PackState.Installed) {
            invalidateContentLoaders(packId)
            onPackStorageChangedListener?.invoke(packId)
            _packChangedTick.update { it + 1L }
        }
        updateStateInternal(
            packId = packId,
            newState = newState,
            forceNotificationUpdate = newState is PackState.Installed || newState is PackState.Failed || newState is PackState.Verifying
        )
        if (notifyReadyIfQueueFinished && newState is PackState.Installed && !hasActiveDownloads()) {
            PackNotificationHelper.notifyAllReady(context)
        }
    }

    private fun invalidateContentLoaders(packId: String) {
        com.logicart.sakinah.core.hadith.HadithLoader.invalidateForPack(packId)
        if (packId == PackIds.TAFSEER_MUYASSAR ||
            packId == PackIds.TAFSEER_SADI ||
            packId == PackIds.TAFSEER_IBN_KATHIR
        ) {
            com.logicart.sakinah.core.quran.TafseerLoader.invalidateCache()
        } else if (packId == PackIds.RUQYAH_MAHER) {
            com.logicart.sakinah.core.audio.RuqyahPlayerService.checkAsset(context)
        }
    }

    fun hasActiveDownloads(stateMap: Map<String, PackState> = _states.value): Boolean {
        return stateMap.values.any {
            it is PackState.Queued || it is PackState.Downloading || it is PackState.Verifying
        }
    }

    private fun updateStateInternal(
        packId: String,
        newState: PackState,
        forceNotificationUpdate: Boolean = false
    ) {
        var snapshot: Map<String, PackState> = emptyMap()
        _states.update { prev ->
            snapshot = prev.toMutableMap().apply { put(packId, newState) }
            snapshot
        }
        PackNotificationHelper.notifyAggregateProgress(
            context = context,
            states = snapshot,
            force = forceNotificationUpdate
        )
    }

    companion object {
        const val WORK_TAG_PACK_DOWNLOAD = "pack_download"
        fun uniqueWorkName(packId: String): String = "pack_download_$packId"
        fun packTag(packId: String): String = "pack_$packId"
    }
}
