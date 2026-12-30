package com.logicart.sakinah.core.packs

import android.content.Context
import androidx.work.WorkManager
import com.logicart.sakinah.core.data.prefs.SettingsRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PackAutoDownloader @Inject constructor(
    @ApplicationContext private val context: Context,
    private val settingsRepository: SettingsRepository,
    private val packManager: PackManager
) {
    suspend fun checkAndAutoDownload() {
        val autoEnabled = settingsRepository.isPackAutoDownloadEnabled()
        if (!autoEnabled) return
        val wifiOnly = settingsRepository.isPackWifiOnly()
        packManager.enqueueMissing(essentialOnly = true, wifiOnly = wifiOnly)
    }

    fun cancel(packId: String) {
        packManager.cancelDownload(packId)
    }

    fun cancelAll() {
        packManager.cancelAll()
    }
}
