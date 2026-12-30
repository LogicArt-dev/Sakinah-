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
class PeriodicDhikrReceiver : BroadcastReceiver() {

    @Inject
    lateinit var notifier: PeriodicDhikrNotifier

    @Inject
    lateinit var scheduler: PeriodicDhikrScheduler

    @Inject
    lateinit var settingsRepository: SettingsRepository

    override fun onReceive(context: Context, intent: Intent) {
        val pendingResult = goAsync()
        val action = intent.action ?: ACTION_ALARM
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                when (action) {
                    ACTION_NEXT -> {
                        notifier.sendNextNotification()
                    }
                    ACTION_SNOOZE -> {
                        notifier.dismissNotification()
                        scheduler.scheduleSnooze(PeriodicDhikrScheduler.DEFAULT_SNOOZE_MINUTES)
                    }
                    ACTION_INCREMENT -> {
                        notifier.handleIncrementAndUpdate()
                    }
                    else -> {
                        val settings = settingsRepository.getPeriodicDhikrSettings()
                        if (!settings.enabled) return@launch
                        if (scheduler.isWithinActiveHours()) {
                            notifier.sendNextNotification()
                        }
                        scheduler.rescheduleAll()
                    }
                }
            } catch (err: Exception) {
                Timber.e(err, "PeriodicDhikrReceiver failed for action=%s", action)
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val ACTION_ALARM = "com.logicart.sakinah.action.PERIODIC_DHIKR_ALARM"
        const val ACTION_NEXT = "com.logicart.sakinah.action.PERIODIC_DHIKR_NEXT"
        const val ACTION_SNOOZE = "com.logicart.sakinah.action.PERIODIC_DHIKR_SNOOZE"
        const val ACTION_INCREMENT = "com.logicart.sakinah.action.PERIODIC_DHIKR_INCREMENT"
    }
}
