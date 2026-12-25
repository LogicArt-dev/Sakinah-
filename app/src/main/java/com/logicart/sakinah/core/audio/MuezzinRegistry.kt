package com.logicart.sakinah.core.audio

import android.content.Context
import androidx.annotation.StringRes
import com.logicart.sakinah.R

data class Muezzin(
    val id: String,
    @StringRes val nameRes: Int,
    val assetPath: String,
    val cacheFileName: String
)

object MuezzinRegistry {
    val TOBAR = Muezzin(
        id = "tobar",
        nameRes = R.string.muezzin_tobar,
        assetPath = "audio/tobar_adhan.mp3",
        cacheFileName = "tobar_adhan.mp3"
    )

    val WARDA = Muezzin(
        id = "warda",
        nameRes = R.string.muezzin_warda,
        assetPath = "audio/warda_adhan.mp3",
        cacheFileName = "warda_adhan.mp3"
    )

    val JAZI = Muezzin(
        id = "jazi",
        nameRes = R.string.muezzin_jazi,
        assetPath = "audio/jazi_adhan.mp3",
        cacheFileName = "jazi_adhan.mp3"
    )

    val ALL: List<Muezzin> = listOf(TOBAR, WARDA, JAZI)

    fun byId(id: String?): Muezzin =
        ALL.firstOrNull { it.id == id } ?: TOBAR

    fun isAvailable(context: Context, muezzin: Muezzin): Boolean {
        val dir = muezzin.assetPath.substringBeforeLast('/', "")
        val fileName = muezzin.assetPath.substringAfterLast('/')
        val files = runCatching { context.assets.list(dir) }.getOrNull().orEmpty()
        return files.contains(fileName)
    }
}
