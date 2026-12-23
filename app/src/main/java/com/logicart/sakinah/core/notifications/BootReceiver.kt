package com.logicart.sakinah.core.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import timber.log.Timber
import javax.inject.Inject

@AndroidEntryPoint
class BootReceiver : BroadcastReceiver() {

    @Inject
    lateinit var alarmScheduler: PrayerAlarmScheduler

    @Inject
    lateinit var focusModeScheduler: FocusModeScheduler

    @Inject
    lateinit var dailyDhikrScheduler: DailyDhikrScheduler

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action
        if (action != Intent.ACTION_BOOT_COMPLETED && action != Intent.ACTION_MY_PACKAGE_REPLACED) {
            return
        }

        Timber.d("BootReceiver triggered by %s — rescheduling alarms", action)
        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                alarmScheduler.rescheduleAll()
            } catch (err: Exception) {
                Timber.w(err, "Failed to reschedule prayer alarms on %s", action)
            }
            try {
                focusModeScheduler.rescheduleAll()
            } catch (err: Exception) {
                Timber.w(err, "Failed to reschedule Focus Mode alarms on %s", action)
            }
            try {
                dailyDhikrScheduler.rescheduleAll()
            } catch (err: Exception) {
                Timber.w(err, "Failed to reschedule Daily Dhikr alarm on %s", action)
            } finally {
                pendingResult.finish()
            }
        }
    }
}
