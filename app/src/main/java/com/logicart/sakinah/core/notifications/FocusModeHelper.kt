package com.logicart.sakinah.core.notifications

import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings

object FocusModeHelper {
    fun hasPermission(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M) return false
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        return nm.isNotificationPolicyAccessGranted
    }

    fun openPermissionSettings(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M) return
        val intent = Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    /**
     * Sets interruption filter to ALARMS only.
     * This allows USAGE_ALARM audio (Adhan) to play while blocking regular notifications.
     */
    fun activateDnd(context: Context): Boolean {
        if (!hasPermission(context)) return false
        return try {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_ALARMS)
            true
        } catch (e: SecurityException) {
            false
        }
    }

    fun isAnyDndActive(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M) return false
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return false
        return nm.currentInterruptionFilter != NotificationManager.INTERRUPTION_FILTER_ALL
    }

    /**
     * Turns DND off (filter ALL).
     * Note: If the user had manually set DND before, this WILL clear it.
     * Acceptable trade-off for simplicity in v1. Documented behavior.
     */
    fun deactivateDnd(context: Context): Boolean {
        if (!hasPermission(context)) return false
        return try {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_ALL)
            true
        } catch (e: SecurityException) {
            false
        }
    }

    data class DndMergeResult(
        val mergedEndEpochMs: Long,
        val shouldActivateSystemDnd: Boolean,
        val wasExtended: Boolean
    )

    fun resolveDndMerge(
        nowEpochMs: Long,
        currentManagedEndEpochMs: Long,
        requestedDurationMinutes: Int,
        isAppDndActive: Boolean,
        isSystemDndActive: Boolean
    ): DndMergeResult {
        val safeDurationMs = requestedDurationMinutes.coerceIn(1, 240) * 60_000L
        val requestedEndMs = nowEpochMs + safeDurationMs
        val mergedEndMs = maxOf(currentManagedEndEpochMs, requestedEndMs)
        val wasExtended = isAppDndActive || currentManagedEndEpochMs > nowEpochMs
        return DndMergeResult(
            mergedEndEpochMs = mergedEndMs,
            shouldActivateSystemDnd = !isSystemDndActive,
            wasExtended = wasExtended
        )
    }
}
