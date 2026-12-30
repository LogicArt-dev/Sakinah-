package com.logicart.sakinah.core.packs

import android.content.Context
import android.os.StatFs
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import timber.log.Timber
import java.io.FileOutputStream
import java.io.IOException
import java.net.ConnectException
import java.net.HttpURLConnection
import java.net.SocketTimeoutException
import java.net.URL
import java.net.UnknownHostException

@EntryPoint
@InstallIn(SingletonComponent::class)
interface PackDownloadWorkerEntryPoint {
    fun packManager(): PackManager
}

class PackDownloadWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val packId = inputData.getString(KEY_PACK_ID).orEmpty()
        if (packId.isBlank() || PackCatalog.byId(packId) == null) {
            return Result.failure()
        }

        val packManager = EntryPointAccessors.fromApplication(
            applicationContext,
            PackDownloadWorkerEntryPoint::class.java
        ).packManager()

        if (PackStorage.isPackInstalled(applicationContext, packId)) {
            packManager.refreshInstalledStates()
            return Result.success()
        }

        if (runAttemptCount >= MAX_RETRIES) {
            packManager.updateWorkerState(packId, PackState.Failed(PackError.MAX_RETRIES))
            return Result.failure()
        }

        // Refresh manifest if stale/expired before verifying SHA-256
        packManager.refreshManifest(forceRefresh = false)
        val meta = packManager.resolveMeta(packId)
        if (meta == null) {
            packManager.updateWorkerState(packId, PackState.Failed(PackError.NOT_FOUND))
            return Result.failure()
        }

        val requiredBytes = (meta.sizeBytes * 2L).coerceAtLeast(MIN_REQUIRED_BYTES)
        if (!hasEnoughSpace(requiredBytes)) {
            packManager.updateWorkerState(packId, PackState.Failed(PackError.DISK_FULL))
            return Result.failure()
        }

        val partFile = PackStorage.partFile(applicationContext, packId)
        partFile.parentFile?.let { if (!it.exists()) it.mkdirs() }

        return try {
            val outcome = downloadWithResume(packManager, meta, partFile)
            when (outcome) {
                DownloadStepOutcome.STOPPED -> Result.retry()
                is DownloadStepOutcome.PermanentError -> {
                    if (outcome.error == PackError.CHECKSUM_MISMATCH) {
                        partFile.delete()
                    }
                    packManager.updateWorkerState(packId, PackState.Failed(outcome.error))
                    Result.failure()
                }
                is DownloadStepOutcome.TransientError -> {
                    if (runAttemptCount + 1 >= MAX_RETRIES) {
                        packManager.updateWorkerState(packId, PackState.Failed(PackError.MAX_RETRIES))
                        Result.failure()
                    } else {
                        packManager.updateWorkerState(packId, PackState.Failed(outcome.error))
                        Result.retry()
                    }
                }
                DownloadStepOutcome.Downloaded -> {
                    if (isStopped) return Result.retry()

                    packManager.updateWorkerState(packId, PackState.Verifying)
                    val checksumOk = if (meta.sha256.isNotBlank()) {
                        PackVerifier.verifySha256(partFile, meta.sha256)
                    } else {
                        false
                    }
                    if (!checksumOk) {
                        partFile.delete()
                        packManager.updateWorkerState(packId, PackState.Failed(PackError.CHECKSUM_MISMATCH))
                        return Result.failure()
                    }

                    val tempZip = PackStorage.tempZipFile(applicationContext, packId)
                    if (tempZip.exists()) tempZip.delete()
                    if (!partFile.renameTo(tempZip)) {
                        partFile.copyTo(tempZip, overwrite = true)
                        partFile.delete()
                    }

                    val installed = PackStorage.installZip(
                        context = applicationContext,
                        packId = packId,
                        zipFile = tempZip,
                        sha256 = meta.sha256,
                        version = meta.version
                    )
                    if (!installed) {
                        tempZip.delete()
                        packManager.updateWorkerState(packId, PackState.Failed(PackError.DISK_FULL))
                        return Result.failure()
                    }

                    packManager.updateWorkerState(
                        packId = packId,
                        newState = PackState.Installed(
                            sizeBytes = PackStorage.installedSizeBytes(applicationContext, packId),
                            installedAtMs = PackStorage.installedAtMs(applicationContext, packId)
                        ),
                        notifyReadyIfQueueFinished = true
                    )
                    Result.success()
                }
            }
        } catch (e: SocketTimeoutException) {
            Timber.w(e, "Pack download timed out: %s", packId)
            retryOrFail(packManager, packId, PackError.TIMEOUT)
        } catch (e: UnknownHostException) {
            Timber.w(e, "Pack download no internet: %s", packId)
            retryOrFail(packManager, packId, PackError.NO_INTERNET)
        } catch (e: ConnectException) {
            Timber.w(e, "Pack download connect failed: %s", packId)
            retryOrFail(packManager, packId, PackError.NO_INTERNET)
        } catch (e: IOException) {
            Timber.w(e, "Pack download IO error: %s", packId)
            val err = if (e.message?.contains("ENOSPC", ignoreCase = true) == true) {
                PackError.DISK_FULL
            } else {
                PackError.NO_INTERNET
            }
            if (err == PackError.DISK_FULL) {
                packManager.updateWorkerState(packId, PackState.Failed(err))
                Result.failure()
            } else {
                retryOrFail(packManager, packId, err)
            }
        } catch (e: Exception) {
            Timber.e(e, "Unexpected pack download failure: %s", packId)
            packManager.updateWorkerState(packId, PackState.Failed(PackError.SERVER_ERROR))
            Result.failure()
        }
    }

    private fun retryOrFail(
        packManager: PackManager,
        packId: String,
        error: PackError
    ): Result {
        return if (runAttemptCount + 1 >= MAX_RETRIES) {
            packManager.updateWorkerState(packId, PackState.Failed(PackError.MAX_RETRIES))
            Result.failure()
        } else {
            packManager.updateWorkerState(packId, PackState.Failed(error))
            Result.retry()
        }
    }

    private fun downloadWithResume(
        packManager: PackManager,
        meta: ResolvedPackMeta,
        partFile: java.io.File
    ): DownloadStepOutcome {
        var existingBytes = if (partFile.exists()) partFile.length() else 0L
        if (meta.sizeBytes > 0L && existingBytes > meta.sizeBytes) {
            partFile.delete()
            existingBytes = 0L
        }
        if (meta.sizeBytes > 0L && existingBytes == meta.sizeBytes &&
            meta.sha256.isNotBlank() && PackVerifier.verifySha256(partFile, meta.sha256)
        ) {
            return DownloadStepOutcome.Downloaded
        }

        val conn = openRedirectSafeConnection(meta.downloadUrl, existingBytes)
        try {
            val code = conn.responseCode
            if (code == 404) {
                return DownloadStepOutcome.PermanentError(PackError.NOT_FOUND)
            }
            if (code == 416) {
                // Range invalid or file complete; reset and retry cleanly
                partFile.delete()
                return DownloadStepOutcome.TransientError(PackError.SERVER_ERROR)
            }
            if (code >= 500) {
                return DownloadStepOutcome.TransientError(PackError.SERVER_ERROR)
            }
            if (code !in 200..299 && code != 206) {
                return DownloadStepOutcome.TransientError(PackError.SERVER_ERROR)
            }

            val isAppend = (code == 206 && existingBytes > 0L)
            if (!isAppend && existingBytes > 0L) {
                partFile.delete()
                existingBytes = 0L
            }

            val contentLength = conn.contentLengthLong.takeIf { it > 0L } ?: 0L
            val totalBytes = when {
                isAppend && contentLength > 0L -> existingBytes + contentLength
                !isAppend && contentLength > 0L -> contentLength
                else -> meta.sizeBytes.coerceAtLeast(1L)
            }

            var downloaded = existingBytes
            var lastReportMs = 0L
            var lastReportedPct = -1
            val buffer = ByteArray(64 * 1024)

            conn.inputStream.use { input ->
                FileOutputStream(partFile, isAppend).use { output ->
                    while (true) {
                        if (isStopped) {
                            output.flush()
                            return DownloadStepOutcome.STOPPED
                        }
                        val read = input.read(buffer)
                        if (read < 0) break
                        if (read > 0) {
                            output.write(buffer, 0, read)
                            downloaded += read
                            val now = System.currentTimeMillis()
                            val pct = ((downloaded * 100L) / totalBytes).toInt().coerceIn(0, 100)
                            if (pct != lastReportedPct && (pct - lastReportedPct >= 2 || now - lastReportMs >= 300L)) {
                                lastReportMs = now
                                lastReportedPct = pct
                                packManager.updateWorkerState(
                                    meta.id,
                                    PackState.Downloading(
                                        progressPercent = pct,
                                        downloadedBytes = downloaded,
                                        totalBytes = totalBytes
                                    )
                                )
                            }
                        }
                    }
                    output.flush()
                }
            }
            packManager.updateWorkerState(
                meta.id,
                PackState.Downloading(
                    progressPercent = 100,
                    downloadedBytes = downloaded,
                    totalBytes = totalBytes
                )
            )
            return DownloadStepOutcome.Downloaded
        } finally {
            conn.disconnect()
        }
    }

    private fun openRedirectSafeConnection(urlString: String, rangeOffset: Long): HttpURLConnection {
        var currentUrl = urlString
        var hops = 0
        while (hops < 5) {
            val conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = false
                connectTimeout = 15_000
                readTimeout = 30_000
                requestMethod = "GET"
                setRequestProperty("User-Agent", "SakinahAndroid/1.0")
                if (rangeOffset > 0L) {
                    setRequestProperty("Range", "bytes=$rangeOffset-")
                }
            }
            val code = conn.responseCode
            if (code in 300..399) {
                val loc = conn.getHeaderField("Location").orEmpty()
                conn.disconnect()
                if (loc.isBlank()) throw IOException("Redirect without Location header")
                currentUrl = URL(URL(currentUrl), loc).toString()
                hops++
                continue
            }
            return conn
        }
        throw IOException("Too many HTTP redirects")
    }

    private fun hasEnoughSpace(requiredBytes: Long): Boolean {
        return runCatching {
            val root = PackStorage.packsRoot(applicationContext)
            val stat = StatFs(root.absolutePath)
            stat.availableBytes >= requiredBytes
        }.getOrDefault(true)
    }

    private sealed class DownloadStepOutcome {
        data object Downloaded : DownloadStepOutcome()
        data object STOPPED : DownloadStepOutcome()
        data class TransientError(val error: PackError) : DownloadStepOutcome()
        data class PermanentError(val error: PackError) : DownloadStepOutcome()
    }

    companion object {
        const val KEY_PACK_ID = "pack_id"
        private const val MAX_RETRIES = 3
        private const val MIN_REQUIRED_BYTES = 4L * 1024L * 1024L
    }
}
