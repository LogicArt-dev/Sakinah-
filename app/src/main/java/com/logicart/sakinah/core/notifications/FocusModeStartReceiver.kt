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
class FocusModeStartReceiver : BroadcastReceiver() {

    @Inject
    lateinit var settingsRepository: SettingsRepository

    @Inject
    lateinit var focusModeScheduler: FocusModeScheduler

    override fun onReceive(context: Context, intent: Intent) {
        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                if (!settingsRepository.isFocusModeEnabled()) return@launch
                if (!FocusModeHelper.hasPermission(context)) return@launch
                if (settingsRepository.isFocusModeActive()) return@launch // already in a focus window

                val activated = FocusModeHelper.activateDnd(context)
                if (!activated) return@launch

                settingsRepository.setFocusModeActive(true)
                val duration = settingsRepository.getFocusModeDurationMinutes()
                focusModeScheduler.scheduleEnd(duration)
                // Roll forward the 2-day start-alarm window without cancelling the newly scheduled end alarm.
                focusModeScheduler.rescheduleAll(cancelEndAlarm = false)
                Timber.d("Focus Mode activated for $duration minutes")
            } catch (e: Exception) {
                Timber.e(e, "FocusModeStartReceiver failed")
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val EXTRA_PRAYER_NAME = "prayer_name"
    }
}
