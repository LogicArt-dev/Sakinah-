package com.logicart.sakinah.core.audio

import android.content.Context
import android.media.AudioManager
import com.logicart.sakinah.core.data.prefs.PerPrayerSettings
import java.io.File

sealed interface AdhanMediaChoice {
    data class CustomFile(val file: File) : AdhanMediaChoice
    data class BundledMuezzin(val muezzin: Muezzin, val fallbackUsed: Boolean) : AdhanMediaChoice
}

object AdhanAudioPolicy {

    fun isCallActive(mode: Int): Boolean =
        mode == AudioManager.MODE_IN_CALL || mode == AudioManager.MODE_IN_COMMUNICATION

    fun isCallActive(context: Context): Boolean {
        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
            ?: return false
        return isCallActive(audioManager.mode)
    }

    fun isUsableCustomFile(path: String?): Boolean {
        if (path.isNullOrBlank()) return false
        val file = File(path)
        return file.exists() && file.isFile && file.canRead() && file.length() > 0L
    }

    fun resolveAdhanMediaChoice(
        source: String,
        customFilePath: String?,
        muezzinId: String?
    ): AdhanMediaChoice {
        if (source == PerPrayerSettings.SOURCE_CUSTOM) {
            if (isUsableCustomFile(customFilePath)) {
                return AdhanMediaChoice.CustomFile(File(customFilePath!!))
            }
            return AdhanMediaChoice.BundledMuezzin(
                muezzin = MuezzinRegistry.TOBAR,
                fallbackUsed = true
            )
        }
        return AdhanMediaChoice.BundledMuezzin(
            muezzin = MuezzinRegistry.byId(muezzinId),
            fallbackUsed = false
        )
    }
}
