package com.logicart.sakinah.core.notifications

import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import com.logicart.sakinah.core.data.prefs.SettingsRepository
import timber.log.Timber

object FocusModeHelper {
    const val END_TOLERANCE_MS = 2_000L

    sealed interface DndEndDecision {
        data object NONE : DndEndDecision
        data object DEACTIVATE : DndEndDecision
        data class RESCHEDULE_REMAINING(val remainingMs: Long) : DndEndDecision
    }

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
     * Reads the device's current interruption filter so we can restore it exactly
     * after prayer Focus Mode ends (instead of blindly forcing INTERRUPTION_FILTER_ALL).
     */
    fun getCurrentInterruptionFilter(context: Context): Int {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M) {
            return NotificationManager.INTERRUPTION_FILTER_ALL
        }
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return NotificationManager.INTERRUPTION_FILTER_ALL
        return runCatching { nm.currentInterruptionFilter }
            .getOrDefault(NotificationManager.INTERRUPTION_FILTER_ALL)
    }

    /**
     * Sets interruption filter to PRIORITY only.
     * This silences notifications/media/ringtones while keeping alarms (Adhan/reminders)
     * active and leaving calls/network/airplane mode completely untouched.
     */
    fun activateDnd(context: Context): Boolean {
        if (!hasPermission(context)) return false
        return try {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_PRIORITY)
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
     * Restores the previously saved interruption filter when valid, or falls back
     * to [NotificationManager.INTERRUPTION_FILTER_ALL] if none was saved.
     */
    fun deactivateDnd(context: Context, restoreFilter: Int? = null): Boolean {
        if (!hasPermission(context)) return false
        val targetFilter = when (restoreFilter) {
            NotificationManager.INTERRUPTION_FILTER_ALL,
            NotificationManager.INTERRUPTION_FILTER_PRIORITY,
            NotificationManager.INTERRUPTION_FILTER_ALARMS,
            NotificationManager.INTERRUPTION_FILTER_NONE -> restoreFilter
            else -> NotificationManager.INTERRUPTION_FILTER_ALL
        }
        return try {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.setInterruptionFilter(targetFilter)
            true
        } catch (e: SecurityException) {
            false
        }
    }

    /**
     * Pure calculation for extending an active DND end timestamp without shortening
     * an already-running longer window.
     */
    fun computeExtendedEndTimeMs(
        nowEpochMs: Long,
        existingEndTimeMs: Long,
        isActive: Boolean,
        durationMinutes: Int
    ): Long {
        val safeDurationMs = durationMinutes.coerceIn(1, 240) * 60_000L
        val requestedEndMs = nowEpochMs + safeDurationMs
        val baseline = if (isActive && existingEndTimeMs > 0L) existingEndTimeMs else 0L
        return maxOf(baseline, requestedEndMs)
    }

    /**
     * Pure decision helper for FocusModeEndReceiver: either deactivate DND,
     * reschedule for the remaining window, or no-op if nothing is active.
     */
    fun resolveDndEndDecision(
        nowEpochMs: Long,
        endTimeMs: Long,
        isActive: Boolean
    ): DndEndDecision {
        if (!isActive && endTimeMs <= 0L) return DndEndDecision.NONE
        val remainingMs = endTimeMs - nowEpochMs
        return if (endTimeMs > 0L && remainingMs > END_TOLERANCE_MS) {
            DndEndDecision.RESCHEDULE_REMAINING(remainingMs)
        } else {
            DndEndDecision.DEACTIVATE
        }
    }

    /**
     * Safety net invoked on app start, boot, time change, and rescheduleAll:
     * if Sakinah activated DND and its persisted end time has already elapsed,
     * restore the saved interruption filter and clear all runtime DND flags.
     */
    suspend fun enforceAutoRevertIfExpired(
        context: Context,
        settingsRepository: SettingsRepository,
        nowEpochMs: Long = System.currentTimeMillis()
    ): Boolean {
        val anyAppDndActive = settingsRepository.isFocusModeActive() ||
            settingsRepository.isFridayKhutbahDndActive() ||
            settingsRepository.isRamadanQiyamDndActive()
        val endMs = maxOf(
            settingsRepository.getFocusModeEndTimeMs(),
            settingsRepository.getDndManagedEndEpochMs()
        )
        if (!anyAppDndActive && endMs <= 0L) return false
        if (endMs > 0L && nowEpochMs >= endMs) {
            val prevFilter = settingsRepository.getFocusModePrevFilter()
            deactivateDnd(context, prevFilter)
            settingsRepository.clearFocusModeRuntimeState()
            Timber.i("FocusModeHelper safety net reverted expired DND (end=%d, prevFilter=%s)", endMs, prevFilter)
            return true
        }
        return false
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
        val mergedEndMs = computeExtendedEndTimeMs(
            nowEpochMs = nowEpochMs,
            existingEndTimeMs = currentManagedEndEpochMs,
            isActive = isAppDndActive || currentManagedEndEpochMs > nowEpochMs,
            durationMinutes = requestedDurationMinutes
        )
        val wasExtended = isAppDndActive || currentManagedEndEpochMs > nowEpochMs
        return DndMergeResult(
            mergedEndEpochMs = mergedEndMs,
            shouldActivateSystemDnd = !isSystemDndActive,
            wasExtended = wasExtended
        )
    }
}
