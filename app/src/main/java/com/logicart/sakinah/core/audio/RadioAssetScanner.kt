package com.logicart.sakinah.core.audio

import android.content.Context
import java.util.Locale

data class RadioTrack(
    val fileName: String,
    val assetPath: String,
    val displayTitle: String
)

object RadioAssetScanner {
    const val RADIO_ASSET_DIR = "audio/radio"

    fun scanTracks(context: Context): List<RadioTrack> {
        val entries = runCatching { context.assets.list(RADIO_ASSET_DIR) }.getOrNull().orEmpty()
        return parseTrackNames(entries)
    }

    fun parseTrackNames(entries: Array<out String>): List<RadioTrack> {
        return entries
            .filter { it.lowercase(Locale.US).endsWith(".mp3") }
            .sorted()
            .map { fileName ->
                val baseName = fileName.substringBeforeLast('.')
                    .replace('_', ' ')
                    .replace('-', ' ')
                    .trim()
                    .replace(Regex("\\s+"), " ")
                    .ifBlank { fileName }
                RadioTrack(
                    fileName = fileName,
                    assetPath = "$RADIO_ASSET_DIR/$fileName",
                    displayTitle = baseName
                )
            }
    }
}
