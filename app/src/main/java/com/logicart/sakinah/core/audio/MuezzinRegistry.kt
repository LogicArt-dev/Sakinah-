package com.logicart.sakinah.core.audio

import android.content.Context
import androidx.annotation.StringRes
import com.logicart.sakinah.R
import com.logicart.sakinah.core.packs.PackIds
import com.logicart.sakinah.core.packs.PackStorage
import timber.log.Timber
import java.io.File
import java.io.FileOutputStream

data class Muezzin(
    val id: String,
    @StringRes val nameRes: Int,
    val assetPath: String,
    val cacheFileName: String,
    val videoAssetPath: String = "",
    val videoCacheFileName: String = "",
    val phraseJsonPath: String = "",
    val isEssential: Boolean = false
)

data class ResolvedMuezzinMedia(
    val assetPath: String,
    val cacheFileName: String,
    val isVideo: Boolean
)

object MuezzinRegistry {
    val TOBAR = Muezzin(
        id = "tobar",
        nameRes = R.string.muezzin_tobar,
        assetPath = "audio/tobar_adhan.mp3",
        cacheFileName = "tobar_adhan.mp3",
        videoAssetPath = "video/adhan_tobar.mp4",
        videoCacheFileName = "adhan_tobar.mp4",
        phraseJsonPath = "video/adhan_phrases_tobar.json",
        isEssential = true
    )

    val WARDA = Muezzin(
        id = "warda",
        nameRes = R.string.muezzin_warda,
        assetPath = "audio/warda_adhan.mp3",
        cacheFileName = "warda_adhan.mp3",
        videoAssetPath = "video/adhan_warda.mp4",
        videoCacheFileName = "adhan_warda.mp4",
        phraseJsonPath = "video/adhan_phrases_warda.json",
        isEssential = false
    )

    val JAZI = Muezzin(
        id = "jazi",
        nameRes = R.string.muezzin_jazi,
        assetPath = "audio/jazi_adhan.mp3",
        cacheFileName = "jazi_adhan.mp3",
        videoAssetPath = "video/adhan_jazi.mp4",
        videoCacheFileName = "adhan_jazi.mp4",
        phraseJsonPath = "video/adhan_phrases_jazi.json",
        isEssential = false
    )

    val ABDULBASIT = Muezzin(
        id = "abdulbasit",
        nameRes = R.string.muezzin_abdulbasit,
        assetPath = "audio/abdulbasit_adhan.mp3",
        cacheFileName = "abdulbasit_adhan.mp3",
        isEssential = false
    )

    val BANNA = Muezzin(
        id = "banna",
        nameRes = R.string.muezzin_banna,
        assetPath = "audio/banna_adhan.mp3",
        cacheFileName = "banna_adhan.mp3",
        isEssential = false
    )

    val YASSER = Muezzin(
        id = "yasser",
        nameRes = R.string.muezzin_yasser,
        assetPath = "audio/yasser_adhan.mp3",
        cacheFileName = "yasser_adhan.mp3",
        isEssential = false
    )

    val MANSOUR = Muezzin(
        id = "mansour",
        nameRes = R.string.muezzin_mansour,
        assetPath = "audio/mansour_adhan.mp3",
        cacheFileName = "mansour_adhan.mp3",
        isEssential = false
    )

    val RIFAAT = Muezzin(
        id = "rifaat",
        nameRes = R.string.muezzin_rifaat,
        assetPath = "audio/rifaat_adhan.mp3",
        cacheFileName = "rifaat_adhan.mp3",
        isEssential = true
    )

    val MINSHAWI = Muezzin(
        id = "minshawi",
        nameRes = R.string.muezzin_minshawi,
        assetPath = "audio/minshawi_adhan.mp3",
        cacheFileName = "minshawi_adhan.mp3",
        isEssential = true
    )

    val ALL: List<Muezzin> = listOf(
        TOBAR,
        WARDA,
        JAZI,
        ABDULBASIT,
        BANNA,
        YASSER,
        MANSOUR,
        RIFAAT,
        MINSHAWI
    )

    fun byId(id: String?): Muezzin =
        ALL.firstOrNull { it.id == id } ?: TOBAR

    fun hasAsset(context: Context, assetPath: String): Boolean {
        if (assetPath.isBlank()) return false
        val dir = assetPath.substringBeforeLast('/', "")
        val fileName = assetPath.substringAfterLast('/')
        val files = runCatching { context.assets.list(dir) }.getOrNull().orEmpty()
        return files.contains(fileName)
    }

    private fun hasPackOrAsset(context: Context, assetPath: String, isEssential: Boolean): Boolean {
        if (assetPath.isBlank()) return false
        if (!isEssential && PackStorage.packFile(context, PackIds.ADHAN_EXTRA, assetPath) != null) {
            return true
        }
        return hasAsset(context, assetPath)
    }

    fun hasVideo(context: Context, muezzin: Muezzin): Boolean =
        hasPackOrAsset(context, muezzin.videoAssetPath, muezzin.isEssential)

    fun resolveMediaSource(context: Context, muezzin: Muezzin): ResolvedMuezzinMedia? {
        if (hasPackOrAsset(context, muezzin.videoAssetPath, muezzin.isEssential)) {
            return ResolvedMuezzinMedia(
                assetPath = muezzin.videoAssetPath,
                cacheFileName = muezzin.videoCacheFileName.ifBlank {
                    muezzin.videoAssetPath.substringAfterLast('/')
                },
                isVideo = true
            )
        }
        if (hasPackOrAsset(context, muezzin.assetPath, muezzin.isEssential)) {
            return ResolvedMuezzinMedia(
                assetPath = muezzin.assetPath,
                cacheFileName = muezzin.cacheFileName.ifBlank {
                    muezzin.assetPath.substringAfterLast('/')
                },
                isVideo = false
            )
        }
        return null
    }

    fun isAvailable(context: Context, muezzin: Muezzin): Boolean =
        resolveMediaSource(context, muezzin) != null

    fun resolveCachedFile(
        context: Context,
        assetPath: String,
        cacheFileName: String,
        minValidBytes: Long = MIN_VALID_CACHE_BYTES
    ): File? {
        if (assetPath.isBlank()) return null
        PackStorage.packFile(context, PackIds.ADHAN_EXTRA, assetPath)?.let { packFile ->
            if (packFile.length() > minValidBytes) {
                return packFile
            }
        }
        if (!hasAsset(context, assetPath)) return null
        val safeName = cacheFileName.ifBlank { assetPath.substringAfterLast('/') }
        val outFile = File(context.cacheDir, safeName)
        if (outFile.exists() && outFile.length() > minValidBytes) {
            Timber.d("Reusing cached Adhan media: %s (%d bytes)", outFile.absolutePath, outFile.length())
            return outFile
        }
        return try {
            context.assets.open(assetPath).use { input ->
                FileOutputStream(outFile).use { output ->
                    val buffer = ByteArray(16 * 1024)
                    var read: Int
                    while (input.read(buffer).also { read = it } != -1) {
                        output.write(buffer, 0, read)
                    }
                    output.flush()
                }
            }
            if (outFile.length() > minValidBytes) {
                Timber.d("Copied Adhan asset %s to cache (%d bytes)", assetPath, outFile.length())
                outFile
            } else {
                runCatching { outFile.delete() }
                null
            }
        } catch (err: Exception) {
            Timber.w(err, "Unable to copy Adhan asset %s to cache", assetPath)
            runCatching { if (outFile.exists()) outFile.delete() }
            null
        }
    }

    private const val MIN_VALID_CACHE_BYTES = 10_000L
}
