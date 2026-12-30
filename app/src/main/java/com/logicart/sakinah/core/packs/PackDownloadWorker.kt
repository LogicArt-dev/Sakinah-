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
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.io.InputStream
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

internal interface CdnDownloadConnection {
    val responseCode: Int
    val contentLengthLong: Long
    val inputStream: InputStream
    fun disconnect()
}

internal sealed class DownloadStepOutcome {
    data object Downloaded : DownloadStepOutcome()
    data object STOPPED : DownloadStepOutcome()
    data class TransientError(val error: PackError) : DownloadStepOutcome()
    data class PermanentError(val error: PackError) : DownloadStepOutcome()
}

class PackDownloadWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val packId = inputData.getString(KEY_PACK_ID).orEmpty()
        val forceUpdate = inputData.getBoolean(KEY_FORCE_UPDATE, false)
        if (packId.isBlank() || PackCatalog.byId(packId) == null) {
            return Result.failure()
        }

        val packManager = EntryPointAccessors.fromApplication(
            applicationContext,
            PackDownloadWorkerEntryPoint::class.java
        ).packManager()

        if (!forceUpdate && PackStorage.isPackInstalled(applicationContext, packId)) {
            packManager.refreshInstalledStates()
            return Result.success()
        }

        if (runAttemptCount >= MAX_RETRIES) {
            packManager.updateWorkerState(packId, PackState.Failed(PackError.MAX_RETRIES))
            DiagnosticLogger.log("DOWNLOAD_FAIL", "$packId reached max retries")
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
            DiagnosticLogger.log("DOWNLOAD_FAIL", "$packId insufficient storage")
            return Result.failure()
        }

        val partFile = PackStorage.partFile(applicationContext, packId)
        partFile.parentFile?.let { if (!it.exists()) it.mkdirs() }
        if (forceUpdate && partFile.exists()) {
            partFile.delete()
        }

        return try {
            DiagnosticLogger.log("DOWNLOAD_START", "Starting $packId (v${meta.version}, forceUpdate=$forceUpdate)")
            val outcome = downloadFromCdns(
                meta = meta,
                partFile = partFile,
                isStoppedCheck = { isStopped },
                onProgress = { pct, downloaded, total ->
                    packManager.updateWorkerState(
                        meta.id,
                        PackState.Downloading(
                            progressPercent = pct,
                            downloadedBytes = downloaded,
                            totalBytes = total
                        )
                    )
                },
                openConnection = { url, rangeOffset ->
                    val http = openRedirectSafeConnection(url, rangeOffset)
                    object : CdnDownloadConnection {
                        override val responseCode: Int get() = http.responseCode
                        override val contentLengthLong: Long get() = http.contentLengthLong
                        override val inputStream: InputStream get() = http.inputStream
                        override fun disconnect() = http.disconnect()
                    }
                }
            )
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
                        DiagnosticLogger.log("DOWNLOAD_FAIL", "$packId SHA-256 checksum mismatch")
                        packManager.updateWorkerState(packId, PackState.Failed(PackError.CHECKSUM_MISMATCH))
                        return Result.failure()
                    }

                    val tempZip = PackStorage.tempZipFile(applicationContext, packId)
                    if (tempZip.exists()) tempZip.delete()
                    if (!partFile.renameTo(tempZip)) {
                        partFile.copyTo(tempZip, overwrite = true)
                        partFile.delete()
                    }

                    // Atomically replaces any previous installed version via staging swap
                    val installed = PackStorage.installZip(
                        context = applicationContext,
                        packId = packId,
                        zipFile = tempZip,
                        sha256 = meta.sha256,
                        version = meta.version
                    )
                    if (!installed) {
                        tempZip.delete()
                        DiagnosticLogger.log("DOWNLOAD_FAIL", "$packId extraction failed")
                        packManager.updateWorkerState(packId, PackState.Failed(PackError.DISK_FULL))
                        return Result.failure()
                    }

                    DiagnosticLogger.log("DOWNLOAD_OK", "Installed $packId v${meta.version}")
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
                PackError.PACK_ALL_CDNS_FAILED
            }
            if (err == PackError.DISK_FULL) {
                packManager.updateWorkerState(packId, PackState.Failed(err))
                Result.failure()
            } else {
                retryOrFail(packManager, packId, err)
            }
        } catch (e: Exception) {
            Timber.e(e, "Unexpected pack download failure: %s", packId)
            DiagnosticLogger.log("DOWNLOAD_FAIL", "$packId unexpected: ${e.message}")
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

    private fun openRedirectSafeConnection(urlString: String, rangeOffset: Long): HttpURLConnection {
        var currentUrl = urlString
        var hops = 0
        while (hops < 5) {
            val conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = false
                connectTimeout = 30_000
                readTimeout = 60_000
                requestMethod = "GET"
                setRequestProperty("Accept-Encoding", "identity")
                setRequestProperty("User-Agent", "Sakinah/1.0")
                if (rangeOffset > 0L) {
                    setRequestProperty("Range", "bytes=$rangeOffset-")
                }
            }
            val code = conn.responseCode
            if (code in 300..399) {
                val loc = conn.getHeaderField("Location").orEmpty()
                conn.disconnect()
                if (loc.isBlank()) throw IOException("Redirect without Location header")
                currentUrl = ManifestCache.resolveRedirectUrl(currentUrl, loc)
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

    companion object {
        const val KEY_PACK_ID = "pack_id"
        const val KEY_FORCE_UPDATE = "force_update"
        private const val MAX_RETRIES = 3
        private const val MIN_REQUIRED_BYTES = 4L * 1024L * 1024L

        internal fun downloadFromCdns(
            meta: ResolvedPackMeta,
            partFile: File,
            isStoppedCheck: () -> Boolean,
            onProgress: (pct: Int, downloaded: Long, total: Long) -> Unit,
            openConnection: (url: String, rangeOffset: Long) -> CdnDownloadConnection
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

            val cdnCount = ManifestUrls.packUrlCount()
            var notFoundCount = 0
            var diskFull = false

            for (cdnIndex in 0 until cdnCount) {
                if (isStoppedCheck()) return DownloadStepOutcome.STOPPED
                val url = ManifestUrls.packUrl(meta.id, cdnIndex)
                val cdnName = ManifestUrls.cdnName(cdnIndex)
                val useResume = cdnIndex == 0 && existingBytes > 0L
                val rangeOffset = if (useResume) existingBytes else 0L
                var conn: CdnDownloadConnection? = null
                try {
                    Timber.d("Trying pack CDN #%d (%s) for %s: %s", cdnIndex, cdnName, meta.id, url)
                    conn = openConnection(url, rangeOffset)
                    val code = conn.responseCode
                    if (code == 404) {
                        notFoundCount++
                        DiagnosticLogger.log("DOWNLOAD_CDN", "${meta.id} CDN#$cdnIndex ($cdnName) -> HTTP 404")
                        continue
                    }
                    if (code == 416) {
                        partFile.delete()
                        existingBytes = 0L
                        DiagnosticLogger.log("DOWNLOAD_CDN", "${meta.id} CDN#$cdnIndex ($cdnName) -> HTTP 416 (reset partial)")
                        continue
                    }
                    if (code !in 200..299 && code != 206) {
                        DiagnosticLogger.log("DOWNLOAD_CDN", "${meta.id} CDN#$cdnIndex ($cdnName) -> HTTP $code")
                        continue
                    }

                    val isAppend = code == 206 && useResume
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
                                if (isStoppedCheck()) {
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
                                        onProgress(pct, downloaded, totalBytes)
                                    }
                                }
                            }
                            output.flush()
                        }
                    }
                    onProgress(100, downloaded, totalBytes)
                    DiagnosticLogger.log("DOWNLOAD_CDN", "${meta.id} downloaded from CDN#$cdnIndex ($cdnName)")
                    return DownloadStepOutcome.Downloaded
                } catch (e: IOException) {
                    if (e.message?.contains("ENOSPC", ignoreCase = true) == true) {
                        diskFull = true
                        DiagnosticLogger.log("DOWNLOAD_CDN", "${meta.id} disk full on CDN#$cdnIndex ($cdnName)")
                        break
                    }
                    DiagnosticLogger.log("DOWNLOAD_CDN", "${meta.id} CDN#$cdnIndex ($cdnName) failed: ${e.message}")
                    Timber.w(e, "Pack CDN#%d (%s) failed for %s", cdnIndex, cdnName, meta.id)
                } catch (e: Exception) {
                    DiagnosticLogger.log("DOWNLOAD_CDN", "${meta.id} CDN#$cdnIndex ($cdnName) failed: ${e.message}")
                    Timber.w(e, "Pack CDN#%d (%s) failed for %s", cdnIndex, cdnName, meta.id)
                } finally {
                    conn?.disconnect()
                }
            }

            return when {
                diskFull -> DownloadStepOutcome.PermanentError(PackError.DISK_FULL)
                notFoundCount == cdnCount -> DownloadStepOutcome.TransientError(PackError.PACKS_NOT_FOUND_GITHUB)
                else -> DownloadStepOutcome.TransientError(PackError.PACK_ALL_CDNS_FAILED)
            }
        }
    }
}
