package com.logicart.sakinah.core.audio

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.logicart.sakinah.core.prayer.PrayerName
import timber.log.Timber
import java.io.File
import java.io.FileOutputStream
import java.util.Locale

data class CustomAdhanImportResult(
    val absolutePath: String,
    val displayName: String,
    val sizeBytes: Long
)

object CustomAdhanStorage {

    private const val DIR_CUSTOM_ADHAN = "custom_adhan"

    fun importAudioFile(
        context: Context,
        prayer: PrayerName,
        sourceUri: Uri
    ): CustomAdhanImportResult? {
        val resolver = context.contentResolver
        val rawDisplayName = queryDisplayName(context, sourceUri)
            ?: "adhan_${prayer.name.lowercase(Locale.ROOT)}.mp3"
        val ext = resolveExtension(rawDisplayName, resolver.getType(sourceUri))

        val destDir = File(context.filesDir, DIR_CUSTOM_ADHAN)
        if (!destDir.exists() && !destDir.mkdirs()) {
            Timber.w("Unable to create custom adhan directory: %s", destDir.absolutePath)
            return null
        }

        val prefix = "prayer_${prayer.name.lowercase(Locale.ROOT)}."
        destDir.listFiles()?.filter { it.name.startsWith(prefix) }?.forEach { stale ->
            runCatching { stale.delete() }
        }

        val targetFile = File(destDir, "${prefix}${ext}")
        return try {
            val stream = resolver.openInputStream(sourceUri) ?: return null
            stream.use { input ->
                FileOutputStream(targetFile).use { output ->
                    val buffer = ByteArray(16 * 1024)
                    var read: Int
                    while (input.read(buffer).also { read = it } != -1) {
                        output.write(buffer, 0, read)
                    }
                    output.flush()
                }
            }
            if (targetFile.exists() && targetFile.length() > 0L) {
                CustomAdhanImportResult(
                    absolutePath = targetFile.absolutePath,
                    displayName = rawDisplayName,
                    sizeBytes = targetFile.length()
                )
            } else {
                runCatching { targetFile.delete() }
                null
            }
        } catch (err: Exception) {
            Timber.w(err, "Failed importing custom adhan audio from %s", sourceUri)
            runCatching { if (targetFile.exists()) targetFile.delete() }
            null
        }
    }

    fun clearCustomFile(context: Context, prayer: PrayerName, currentPath: String? = null) {
        if (!currentPath.isNullOrBlank()) {
            runCatching { File(currentPath).takeIf { it.exists() }?.delete() }
        }
        val destDir = File(context.filesDir, DIR_CUSTOM_ADHAN)
        if (destDir.exists()) {
            val prefix = "prayer_${prayer.name.lowercase(Locale.ROOT)}."
            destDir.listFiles()?.filter { it.name.startsWith(prefix) }?.forEach { file ->
                runCatching { file.delete() }
            }
        }
    }

    private fun queryDisplayName(context: Context, uri: Uri): String? {
        return runCatching {
            context.contentResolver.query(
                uri,
                arrayOf(OpenableColumns.DISPLAY_NAME),
                null,
                null,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) cursor.getString(idx)?.takeIf { it.isNotBlank() } else null
                } else {
                    null
                }
            }
        }.getOrNull() ?: uri.lastPathSegment?.substringAfterLast('/')?.takeIf { it.isNotBlank() }
    }

    private fun resolveExtension(displayName: String, mimeType: String?): String {
        val fromName = displayName.substringAfterLast('.', "").lowercase(Locale.ROOT)
        if (fromName in ALLOWED_EXTENSIONS) return fromName
        return when (mimeType?.lowercase(Locale.ROOT)) {
            "audio/mpeg", "audio/mp3" -> "mp3"
            "audio/mp4", "audio/m4a", "audio/aac", "audio/x-m4a" -> "m4a"
            "audio/ogg", "application/ogg" -> "ogg"
            "audio/wav", "audio/x-wav" -> "wav"
            "audio/flac" -> "flac"
            else -> "mp3"
        }
    }

    private val ALLOWED_EXTENSIONS = setOf("mp3", "m4a", "aac", "ogg", "wav", "flac", "opus")
}
