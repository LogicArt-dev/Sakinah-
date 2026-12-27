package com.logicart.sakinah.core.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.logicart.sakinah.core.data.prefs.SettingsRepository
import com.logicart.sakinah.core.prayer.PrayerName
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
                val prayer = intent.getStringExtra(EXTRA_PRAYER_NAME)
                    ?.let { raw -> runCatching { PrayerName.valueOf(raw) }.getOrNull() }
                    ?: return@launch

                val prayerSettings = settingsRepository.getPerPrayerSettings(prayer)
                if (!prayerSettings.focusModeEnabled) {
                    Timber.d("Focus Mode disabled for %s; ignoring alarm", prayer.name)
                    return@launch
                }
                if (!FocusModeHelper.hasPermission(context)) {
                    Timber.w("Focus Mode DND permission missing for %s; skipping", prayer.name)
                    return@launch
                }

                val extraDuration = intent.getIntExtra(EXTRA_DURATION_MINUTES, -1)
                val duration = (if (extraDuration > 0) extraDuration else prayerSettings.focusModeDurationMinutes)
                    .coerceIn(5, 60)
                val nowMs = System.currentTimeMillis()
                val appDndActive = settingsRepository.isFocusModeActive() ||
                    settingsRepository.isFridayKhutbahDndActive() ||
                    settingsRepository.isRamadanQiyamDndActive()
                val existingEndMs = maxOf(
                    settingsRepository.getFocusModeEndTimeMs(),
                    settingsRepository.getDndManagedEndEpochMs()
                )
                val endTimeMs = FocusModeHelper.computeExtendedEndTimeMs(
                    nowEpochMs = nowMs,
                    existingEndTimeMs = existingEndMs,
                    isActive = appDndActive,
                    durationMinutes = duration
                )

                // Save user's previous interruption filter ONLY if Sakinah DND is not already active.
                if (!appDndActive && settingsRepository.getFocusModePrevFilter() == null) {
                    val prevFilter = FocusModeHelper.getCurrentInterruptionFilter(context)
                    settingsRepository.setFocusModePrevFilter(prevFilter)
                }

                val isSystemDndActive = FocusModeHelper.isAnyDndActive(context)
                if (!isSystemDndActive && !FocusModeHelper.activateDnd(context)) {
                    if (!appDndActive) {
                        settingsRepository.setFocusModePrevFilter(null)
                    }
                    return@launch
                }

                settingsRepository.setFocusModeEndTimeMs(endTimeMs)
                settingsRepository.setDndManagedEndEpochMs(endTimeMs)
                settingsRepository.setFocusModeActive(true)
                // Always schedule/replace the end alarmClock even if Focus Mode was already active.
                focusModeScheduler.scheduleEndAt(endTimeMs)
                // Roll forward the 7-day start-alarm window without cancelling the newly scheduled end alarm.
                focusModeScheduler.rescheduleAll(cancelEndAlarm = false)
                Timber.d(
                    "Focus Mode (%s) active until %d (duration=%d min, extended=%b)",
                    prayer.name,
                    endTimeMs,
                    duration,
                    appDndActive && existingEndMs > nowMs
                )
            } catch (e: Exception) {
                Timber.e(e, "FocusModeStartReceiver failed")
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val EXTRA_PRAYER_NAME = "prayer_name"
        const val EXTRA_DURATION_MINUTES = "duration_minutes"
    }
}
