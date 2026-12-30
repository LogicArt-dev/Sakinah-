package com.logicart.sakinah.core.packs

import androidx.annotation.StringRes
import com.logicart.sakinah.R

enum class PackError {
    NO_INTERNET,
    WIFI_ONLY_PAUSED,
    CHECKSUM_MISMATCH,
    SERVER_ERROR,
    NOT_FOUND,
    DISK_FULL,
    TIMEOUT,
    MAX_RETRIES,
    UNKNOWN
}

@StringRes
fun PackError.toMessageRes(): Int = when (this) {
    PackError.NO_INTERNET -> R.string.pack_error_no_internet
    PackError.WIFI_ONLY_PAUSED -> R.string.pack_error_wifi_only
    PackError.CHECKSUM_MISMATCH -> R.string.pack_error_checksum
    PackError.SERVER_ERROR -> R.string.pack_error_server
    PackError.NOT_FOUND -> R.string.pack_error_not_found
    PackError.DISK_FULL -> R.string.pack_error_disk_full
    PackError.TIMEOUT -> R.string.pack_error_timeout
    PackError.MAX_RETRIES -> R.string.pack_error_max_retries
    PackError.UNKNOWN -> R.string.pack_error_server
}

sealed class PackState {
    data object NotInstalled : PackState()
    data object Queued : PackState()
    data class Downloading(
        val progressPercent: Int,
        val downloadedBytes: Long,
        val totalBytes: Long
    ) : PackState()
    data object Verifying : PackState()
    data class Installed(
        val sizeBytes: Long,
        val installedAtMs: Long
    ) : PackState()
    data class Failed(val error: PackError) : PackState()
}
