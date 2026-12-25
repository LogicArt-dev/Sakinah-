package com.logicart.sakinah.core.notifications

import android.app.ForegroundServiceStartNotAllowedException
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.content.ContextCompat
import com.logicart.sakinah.core.audio.ReminderAudioService
import com.logicart.sakinah.core.data.prefs.SettingsRepository
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import timber.log.Timber
import javax.inject.Inject

@AndroidEntryPoint
class SalawatReminderReceiver : BroadcastReceiver() {

    @Inject
    lateinit var settingsRepository: SettingsRepository

    @Inject
    lateinit var salawatRandomScheduler: SalawatRandomScheduler

    override fun onReceive(context: Context, intent: Intent) {
        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                if (settingsRepository.isSalawatRemindersEnabled()) {
                    try {
                        ContextCompat.startForegroundService(
                            context,
                            ReminderAudioService.startIntent(
                                context,
                                type = ReminderAudioService.TYPE_SALAWAT
                            )
                        )
                    } catch (err: Exception) {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                            err is ForegroundServiceStartNotAllowedException
                        ) {
                            Timber.e(err, "Foreground service start blocked for Salawat reminder")
                        } else {
                            Timber.e(err, "Failed to start ReminderAudioService for Salawat")
                        }
                    }
                    salawatRandomScheduler.rescheduleAll()
                }
            } catch (err: Exception) {
                Timber.w(err, "Error handling SalawatReminderReceiver")
            } finally {
                pendingResult.finish()
            }
        }
    }
}
