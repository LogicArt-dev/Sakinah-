package com.logicart.sakinah.core.notifications

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.PowerManager
import android.provider.Settings
import timber.log.Timber

object PowerReliabilityHelper {

    fun isIgnoringBatteryOptimizations(context: Context): Boolean {
        val powerManager = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
            ?: return false
        return powerManager.isIgnoringBatteryOptimizations(context.packageName)
    }

    fun isExactAlarmAllowed(context: Context): Boolean = ExactAlarmHelper.canScheduleExact(context)

    fun canUseFullScreenIntent(context: Context): Boolean =
        FullScreenIntentHelper.canUseFullScreenIntent(context)

    fun canDrawOverlays(context: Context): Boolean =
        FullScreenIntentHelper.canDrawOverlays(context)

    fun openOverlaySettings(context: Context) {
        FullScreenIntentHelper.openOverlaySettings(context)
    }

    fun openFullScreenIntentSettings(context: Context) {
        FullScreenIntentHelper.openFullScreenIntentSettings(context)
    }

    fun openBatteryOptimizationSettings(context: Context) {
        val requestIntent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
            data = Uri.parse("package:${context.packageName}")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val openedDirect = runCatching {
            context.startActivity(requestIntent)
        }.onFailure { err ->
            Timber.w(err, "Direct battery optimization prompt failed; falling back to settings list")
        }.isSuccess

        if (!openedDirect) {
            val fallbackIntent = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            runCatching {
                context.startActivity(fallbackIntent)
            }.onFailure { err ->
                Timber.w(err, "Fallback battery optimization settings failed")
                openAppDetailsSettings(context)
            }
        }
    }

    fun openExactAlarmSettings(context: Context) {
        ExactAlarmHelper.openExactAlarmSettings(context)
    }

    fun openAppDetailsSettings(context: Context) {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.parse("package:${context.packageName}")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching {
            context.startActivity(intent)
        }.onFailure { err ->
            Timber.w(err, "Unable to open app details settings")
        }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        if (android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.TIRAMISU) return true
        return androidx.core.content.ContextCompat.checkSelfPermission(
            context,
            android.Manifest.permission.POST_NOTIFICATIONS
        ) == android.content.pm.PackageManager.PERMISSION_GRANTED
    }

    fun openNotificationSettings(context: Context) {
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
            val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            val opened = runCatching { context.startActivity(intent) }.isSuccess
            if (opened) return
        }
        openAppDetailsSettings(context)
    }
}
