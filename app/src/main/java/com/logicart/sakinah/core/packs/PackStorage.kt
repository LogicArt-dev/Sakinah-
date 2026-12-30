package com.logicart.sakinah.core.packs

import android.content.Context
import android.os.StatFs
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import timber.log.Timber
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipInputStream

@Serializable
data class PackInstallMarker(
    val packId: String,
    val version: Int = 1,
    val sha256: String = "",
    val installedAtMs: Long = 0L
)

object PackStorage {
    private const val PACKS_ROOT_DIR = "sakinah_packs"
    private const val MARKER_FILE_NAME = ".installed.json"
    private const val STAGING_PREFIX = ".staging_"

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun packsRoot(context: Context): File =
        File(context.filesDir, PACKS_ROOT_DIR).apply { if (!exists()) mkdirs() }

    fun packDir(context: Context, packId: String): File =
        File(packsRoot(context), packId)

    fun stagingDir(context: Context, packId: String): File =
        File(packsRoot(context), "$STAGING_PREFIX$packId")

    fun partFile(context: Context, packId: String): File =
        File(packsRoot(context), "$packId.zip.part")

    fun tempZipFile(context: Context, packId: String): File =
        File(packsRoot(context), "$packId.zip.tmp")

    fun markerFile(context: Context, packId: String): File =
        File(packDir(context, packId), MARKER_FILE_NAME)

    fun isPackInstalled(context: Context, packId: String): Boolean {
        val marker = markerFile(context, packId)
        if (!marker.exists() || !marker.isFile) return false
        val spec = PackCatalog.byId(packId) ?: return false
        val dir = packDir(context, packId)
        return spec.files.all { rel ->
            val f = resolveChildSafely(dir, rel)
            f != null && f.exists() && f.isFile && f.length() > 0L
        }
    }

    fun packFile(context: Context, packId: String, relativePath: String): File? {
        if (!isPackInstalled(context, packId)) return null
        val dir = packDir(context, packId)
        val file = resolveChildSafely(dir, relativePath) ?: return null
        return if (file.exists() && file.isFile && file.length() > 0L) file else null
    }

    fun installedAtMs(context: Context, packId: String): Long {
        val marker = markerFile(context, packId)
        if (!marker.exists()) return 0L
        return runCatching {
            json.decodeFromString<PackInstallMarker>(marker.readText()).installedAtMs
        }.getOrDefault(marker.lastModified())
    }

    fun installedVersion(context: Context, packId: String): Int? {
        if (!isPackInstalled(context, packId)) return null
        val marker = markerFile(context, packId)
        return runCatching {
            json.decodeFromString<PackInstallMarker>(marker.readText()).version
        }.getOrNull()
    }

    fun installedSizeBytes(context: Context, packId: String): Long {
        if (!isPackInstalled(context, packId)) return 0L
        val dir = packDir(context, packId)
        return dirSizeBytes(dir)
    }

    fun totalInstalledBytes(context: Context): Long =
        PackCatalog.ALL_IDS.sumOf { installedSizeBytes(context, it) }

    fun freeSpaceBytes(context: Context): Long = runCatching {
        val stat = StatFs(packsRoot(context).absolutePath)
        stat.availableBytes
    }.getOrDefault(0L)

    fun installZip(
        context: Context,
        packId: String,
        zipFile: File,
        sha256: String,
        version: Int = 1
    ): Boolean {
        if (!zipFile.exists() || !zipFile.isFile) return false
        val root = packsRoot(context)
        if (!root.exists()) root.mkdirs()

        val staging = stagingDir(context, packId)
        if (staging.exists()) staging.deleteRecursively()
        if (!staging.mkdirs()) return false

        val stagingCanonical = staging.canonicalPath
        var extractedCount = 0

        val extractOk = runCatching {
            ZipInputStream(zipFile.inputStream().buffered()).use { zis ->
                var entry = zis.nextEntry
                val buffer = ByteArray(64 * 1024)
                while (entry != null) {
                    val outFile = File(staging, entry.name)
                    val outCanonical = outFile.canonicalPath
                    // ZipSlip path traversal protection
                    if (outCanonical != stagingCanonical && !outCanonical.startsWith(stagingCanonical + File.separator)) {
                        throw SecurityException("Unsafe zip entry path: ${entry.name}")
                    }
                    if (entry.isDirectory) {
                        outFile.mkdirs()
                    } else {
                        outFile.parentFile?.let { parent ->
                            if (!parent.exists()) parent.mkdirs()
                        }
                        FileOutputStream(outFile).use { fos ->
                            var read = zis.read(buffer)
                            while (read >= 0) {
                                if (read > 0) fos.write(buffer, 0, read)
                                read = zis.read(buffer)
                            }
                            fos.fd.sync()
                        }
                        extractedCount++
                    }
                    zis.closeEntry()
                    entry = zis.nextEntry
                }
            }
            true
        }.getOrElse { err ->
            Timber.e(err, "Failed extracting pack zip for %s", packId)
            false
        }

        if (!extractOk || extractedCount == 0) {
            staging.deleteRecursively()
            return false
        }

        // Write completion marker into staging before swapping
        val marker = File(staging, MARKER_FILE_NAME)
        val markerPayload = PackInstallMarker(
            packId = packId,
            version = version,
            sha256 = sha256,
            installedAtMs = System.currentTimeMillis()
        )
        marker.writeText(json.encodeToString(markerPayload))

        val targetDir = packDir(context, packId)
        val backupDir = File(root, ".backup_$packId")
        if (backupDir.exists()) backupDir.deleteRecursively()

        if (targetDir.exists()) {
            if (!targetDir.renameTo(backupDir)) {
                targetDir.deleteRecursively()
            }
        }

        val moved = staging.renameTo(targetDir) || runCatching {
            staging.copyRecursively(targetDir, overwrite = true)
            staging.deleteRecursively()
            true
        }.getOrDefault(false)

        if (!moved) {
            if (backupDir.exists() && !targetDir.exists()) {
                backupDir.renameTo(targetDir)
            }
            staging.deleteRecursively()
            return false
        }

        if (backupDir.exists()) backupDir.deleteRecursively()
        zipFile.delete()
        partFile(context, packId).delete()
        return isPackInstalled(context, packId)
    }

    fun deletePack(context: Context, packId: String): Boolean {
        cleanupTempFiles(context, packId)
        val dir = packDir(context, packId)
        return if (dir.exists()) dir.deleteRecursively() else true
    }

    fun deleteAllPacks(context: Context): Boolean {
        var allOk = true
        PackCatalog.ALL_IDS.forEach { packId ->
            if (!deletePack(context, packId)) allOk = false
        }
        return allOk
    }

    fun cleanupTempFiles(context: Context, packId: String) {
        partFile(context, packId).delete()
        tempZipFile(context, packId).delete()
        val staging = stagingDir(context, packId)
        if (staging.exists()) staging.deleteRecursively()
    }

    private fun resolveChildSafely(parentDir: File, relativePath: String): File? {
        if (relativePath.isBlank() || relativePath.contains("..")) return null
        val candidate = File(parentDir, relativePath)
        val parentCanonical = runCatching { parentDir.canonicalPath }.getOrNull() ?: return null
        val candidateCanonical = runCatching { candidate.canonicalPath }.getOrNull() ?: return null
        if (!candidateCanonical.startsWith(parentCanonical + File.separator)) return null
        return candidate
    }

    private fun dirSizeBytes(dir: File): Long {
        if (!dir.exists()) return 0L
        return dir.walkTopDown()
            .filter { it.isFile && it.name != MARKER_FILE_NAME }
            .sumOf { it.length() }
    }
}
