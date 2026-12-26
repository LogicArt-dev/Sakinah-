package com.logicart.sakinah.core.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.logicart.sakinah.core.data.prefs.SettingsRepository
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import timber.log.Timber
import javax.inject.Inject

@AndroidEntryPoint
class FocusModeEndReceiver : BroadcastReceiver() {

    @Inject
    lateinit var settingsRepository: SettingsRepository

    override fun onReceive(context: Context, intent: Intent) {
        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                if (!settingsRepository.isFocusModeActive()) return@launch
                settingsRepository.setFocusModeActive(false)
                val managedEnd = settingsRepository.getDndManagedEndEpochMs()
                val nowMs = System.currentTimeMillis()
                val otherAppDndActive = settingsRepository.isFridayKhutbahDndActive() ||
                    settingsRepository.isRamadanQiyamDndActive()
                if (nowMs >= managedEnd - 5_000L && !otherAppDndActive) {
                    FocusModeHelper.deactivateDnd(context)
                    settingsRepository.setDndManagedEndEpochMs(0L)
                    Timber.d("Focus Mode deactivated")
                } else {
                    Timber.i("Focus Mode ended, keeping DND active for merged window until %d", managedEnd)
                }
            } catch (e: Exception) {
                Timber.e(e, "FocusModeEndReceiver failed")
            } finally {
                pendingResult.finish()
            }
        }
    }
}
