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
                val currentManagedEnd = settingsRepository.getDndManagedEndEpochMs()
                val appDndActive = settingsRepository.isFocusModeActive() ||
                    settingsRepository.isFridayKhutbahDndActive() ||
                    settingsRepository.isRamadanQiyamDndActive()
                val merge = FocusModeHelper.resolveDndMerge(
                    nowEpochMs = nowMs,
                    currentManagedEndEpochMs = currentManagedEnd,
                    requestedDurationMinutes = duration,
                    isAppDndActive = appDndActive,
                    isSystemDndActive = FocusModeHelper.isAnyDndActive(context)
                )

                if (merge.shouldActivateSystemDnd && !FocusModeHelper.activateDnd(context)) {
                    return@launch
                }

                settingsRepository.setDndManagedEndEpochMs(merge.mergedEndEpochMs)
                settingsRepository.setFocusModeActive(true)
                val remainingMinutes = ((merge.mergedEndEpochMs - nowMs + 59_999L) / 60_000L)
                    .toInt()
                    .coerceAtLeast(1)
                focusModeScheduler.scheduleEnd(remainingMinutes)
                // Roll forward the 7-day start-alarm window without cancelling the newly scheduled end alarm.
                focusModeScheduler.rescheduleAll(cancelEndAlarm = false)
                if (merge.wasExtended) {
                    Timber.i("Focus Mode (%s) merged/extended existing DND window until %d", prayer.name, merge.mergedEndEpochMs)
                } else {
                    Timber.d("Focus Mode (%s) activated for %d minutes (end in %d min)", prayer.name, duration, remainingMinutes)
                }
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
