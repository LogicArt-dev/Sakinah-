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

    @Inject
    lateinit var focusModeScheduler: FocusModeScheduler

    override fun onReceive(context: Context, intent: Intent) {
        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val nowMs = System.currentTimeMillis()
                val anyAppDndActive = settingsRepository.isFocusModeActive() ||
                    settingsRepository.isFridayKhutbahDndActive() ||
                    settingsRepository.isRamadanQiyamDndActive()
                val endTimeMs = maxOf(
                    settingsRepository.getFocusModeEndTimeMs(),
                    settingsRepository.getDndManagedEndEpochMs()
                )
                when (val decision = FocusModeHelper.resolveDndEndDecision(nowMs, endTimeMs, anyAppDndActive)) {
                    FocusModeHelper.DndEndDecision.NONE -> return@launch
                    is FocusModeHelper.DndEndDecision.RESCHEDULE_REMAINING -> {
                        Timber.i(
                            "FocusModeEndReceiver fired early; rescheduling for remaining %d ms (end=%d)",
                            decision.remainingMs,
                            endTimeMs
                        )
                        focusModeScheduler.scheduleEndAt(endTimeMs)
                    }
                    FocusModeHelper.DndEndDecision.DEACTIVATE -> {
                        val prevFilter = settingsRepository.getFocusModePrevFilter()
                        FocusModeHelper.deactivateDnd(context, prevFilter)
                        settingsRepository.clearFocusModeRuntimeState()
                        Timber.d("Focus Mode deactivated and restored filter=%s", prevFilter)
                    }
                }
            } catch (e: Exception) {
                Timber.e(e, "FocusModeEndReceiver failed")
            } finally {
                pendingResult.finish()
            }
        }
    }
}
