package com.logicart.sakinah.core.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.logicart.sakinah.main.MainActivity
import timber.log.Timber

object AlarmSchedulingUtils {

    fun scheduleReliableAlarm(
        context: Context,
        alarmManager: AlarmManager,
        triggerAtMillis: Long,
        operation: PendingIntent,
        showIntentRequestCode: Int,
        tag: String = "SakinahAlarm"
    ) {
        if (ExactAlarmHelper.canScheduleExact(context)) {
            val showIntent = PendingIntent.getActivity(
                context,
                showIntentRequestCode,
                Intent(context, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            try {
                alarmManager.setAlarmClock(
                    AlarmManager.AlarmClockInfo(triggerAtMillis, showIntent),
                    operation
                )
                return
            } catch (err: SecurityException) {
                Timber.w(err, "setAlarmClock denied for %s; falling back to setAndAllowWhileIdle", tag)
            }
        }
        alarmManager.setAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP,
            triggerAtMillis,
            operation
        )
    }
}
