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

    @Inject
    lateinit var salawatRandomScheduler: SalawatRandomScheduler

    @Inject
    lateinit var preparationReminderScheduler: PreparationReminderScheduler

    @Inject
    lateinit var ramadanScheduler: RamadanScheduler

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action
        if (action != Intent.ACTION_BOOT_COMPLETED &&
            action != Intent.ACTION_MY_PACKAGE_REPLACED &&
            action != Intent.ACTION_TIMEZONE_CHANGED &&
            action != Intent.ACTION_TIME_CHANGED
        ) {
            return
        }

        Timber.d("BootReceiver triggered by %s — rescheduling alarms", action)
        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                runCatching { alarmScheduler.rescheduleAll() }
                    .onFailure { Timber.w(it, "Failed to reschedule prayer alarms on %s", action) }
                runCatching { focusModeScheduler.rescheduleAll() }
                    .onFailure { Timber.w(it, "Failed to reschedule Focus Mode alarms on %s", action) }
                runCatching { dailyDhikrScheduler.rescheduleAll() }
                    .onFailure { Timber.w(it, "Failed to reschedule Daily Dhikr alarm on %s", action) }
                runCatching { salawatRandomScheduler.rescheduleAll() }
                    .onFailure { Timber.w(it, "Failed to reschedule Salawat reminder on %s", action) }
                runCatching { preparationReminderScheduler.rescheduleAll() }
                    .onFailure { Timber.w(it, "Failed to reschedule Preparation reminders on %s", action) }
                runCatching { ramadanScheduler.rescheduleAll() }
                    .onFailure { Timber.w(it, "Failed to reschedule Ramadan alarms on %s", action) }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
