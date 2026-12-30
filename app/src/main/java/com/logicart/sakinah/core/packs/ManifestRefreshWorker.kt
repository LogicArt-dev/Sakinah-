package com.logicart.sakinah.core.packs

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import timber.log.Timber
import java.util.concurrent.TimeUnit

@EntryPoint
@InstallIn(SingletonComponent::class)
interface ManifestRefreshWorkerEntryPoint {
    fun packManager(): PackManager
}

class ManifestRefreshWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        return try {
            val packManager = EntryPointAccessors.fromApplication(
                applicationContext,
                ManifestRefreshWorkerEntryPoint::class.java
            ).packManager()
            val result = packManager.refreshManifest(forceRefresh = true)
            if (result.fromNetwork) {
                DiagnosticLogger.log("MANIFEST_RETRY", "Periodic manifest refresh succeeded; cancelling schedule")
                cancel(applicationContext)
                Result.success()
            } else {
                DiagnosticLogger.log("MANIFEST_RETRY", "Periodic manifest refresh failed (${result.detailedError ?: result.error})")
                Result.retry()
            }
        } catch (e: Exception) {
            Timber.w(e, "ManifestRefreshWorker failed")
            DiagnosticLogger.log("MANIFEST_RETRY", "Periodic manifest refresh exception: ${e.message}")
            Result.retry()
        }
    }

    companion object {
        const val WORK_TAG = "manifest_refresh"
        const val UNIQUE_WORK_NAME = "manifest_refresh"

        fun schedule(context: Context) {
            runCatching {
                val constraints = Constraints.Builder()
                    .setRequiredNetworkType(NetworkType.CONNECTED)
                    .build()
                val request = PeriodicWorkRequestBuilder<ManifestRefreshWorker>(1L, TimeUnit.HOURS)
                    .setConstraints(constraints)
                    .addTag(WORK_TAG)
                    .build()
                WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                    UNIQUE_WORK_NAME,
                    ExistingPeriodicWorkPolicy.KEEP,
                    request
                )
                DiagnosticLogger.log("MANIFEST_RETRY", "Scheduled 1h periodic manifest refresh")
            }.onFailure { err ->
                Timber.w(err, "Failed scheduling ManifestRefreshWorker")
            }
        }

        fun cancel(context: Context) {
            runCatching {
                WorkManager.getInstance(context).cancelUniqueWork(UNIQUE_WORK_NAME)
            }.onFailure { err ->
                Timber.w(err, "Failed cancelling ManifestRefreshWorker")
            }
        }
    }
}
