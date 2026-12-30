package com.logicart.sakinah.core.packs

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.logicart.sakinah.R
import com.logicart.sakinah.core.notifications.SukunDailyNotifier
import com.logicart.sakinah.main.MainActivity
import java.util.concurrent.atomic.AtomicLong

object PackNotificationHelper {
    const val CHANNEL_PACK_DOWNLOADS = "pack_downloads"
    const val NOTIF_AGGREGATE = 7001
    const val NOTIF_ALL_READY = 7002
    const val ROUTE_CONTENT_MANAGEMENT = "content_management"

    private const val PROGRESS_THROTTLE_MS = 1000L
    private val lastProgressNotifyMs = AtomicLong(0L)

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return
        val channel = NotificationChannel(
            CHANNEL_PACK_DOWNLOADS,
            context.getString(R.string.pack_channel_name),
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = context.getString(R.string.pack_channel_desc)
            setSound(null, null)
            enableVibration(false)
            setShowBadge(false)
        }
        manager.createNotificationChannel(channel)
    }

    fun notifyAggregateProgress(
        context: Context,
        states: Map<String, PackState>,
        force: Boolean = false
    ) {
        val activeStates = states.values.filter {
            it is PackState.Queued || it is PackState.Downloading || it is PackState.Verifying
        }
        if (activeStates.isEmpty()) {
            cancelAggregate(context)
            return
        }

        val now = System.currentTimeMillis()
        val prev = lastProgressNotifyMs.get()
        if (!force && now - prev < PROGRESS_THROTTLE_MS) return
        lastProgressNotifyMs.set(now)

        if (!canPostNotifications(context)) return
        ensureChannel(context)

        val completedCount = states.count { (id, state) ->
            id in PackCatalog.ESSENTIAL_IDS && state is PackState.Installed
        }
        val activeCount = activeStates.size
        val totalPacks = (completedCount + activeCount).coerceAtLeast(activeCount)

        val percentSum = activeStates.sumOf { state ->
            when (state) {
                is PackState.Queued -> 0
                is PackState.Downloading -> state.progressPercent.coerceIn(0, 100)
                is PackState.Verifying -> 99
                else -> 100
            }
        }
        val aggregatePercent = ((completedCount * 100 + percentSum) / totalPacks.coerceAtLeast(1))
            .coerceIn(0, 100)

        val title = context.getString(R.string.pack_notif_downloading_title)
        val body = context.getString(
            R.string.pack_notif_downloading_body,
            completedCount.coerceAtMost(totalPacks),
            totalPacks,
            aggregatePercent
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_PACK_DOWNLOADS)
            .setSmallIcon(android.R.drawable.stat_sys_download)
            .setContentTitle(title)
            .setContentText(body)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setProgress(100, aggregatePercent, false)
            .setContentIntent(contentManagementPendingIntent(context))
            .build()

        postSafely(context, NOTIF_AGGREGATE, notification)
    }

    fun notifyPausedWifi(context: Context) {
        if (!canPostNotifications(context)) return
        ensureChannel(context)
        val notification = NotificationCompat.Builder(context, CHANNEL_PACK_DOWNLOADS)
            .setSmallIcon(android.R.drawable.stat_sys_download_done)
            .setContentTitle(context.getString(R.string.pack_notif_downloading_title))
            .setContentText(context.getString(R.string.pack_notif_paused_wifi))
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setAutoCancel(true)
            .setContentIntent(contentManagementPendingIntent(context))
            .build()
        postSafely(context, NOTIF_AGGREGATE, notification)
    }

    fun notifyAllReady(context: Context) {
        cancelAggregate(context)
        if (!canPostNotifications(context)) return
        ensureChannel(context)
        val notification = NotificationCompat.Builder(context, CHANNEL_PACK_DOWNLOADS)
            .setSmallIcon(android.R.drawable.stat_sys_download_done)
            .setContentTitle(context.getString(R.string.pack_notif_complete_title))
            .setContentText(context.getString(R.string.pack_notif_complete_body))
            .setAutoCancel(true)
            .setSilent(true)
            .setContentIntent(contentManagementPendingIntent(context))
            .build()
        postSafely(context, NOTIF_ALL_READY, notification)
    }

    fun cancelAggregate(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return
        runCatching { manager.cancel(NOTIF_AGGREGATE) }
    }

    private fun contentManagementPendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(SukunDailyNotifier.EXTRA_NAVIGATE_ROUTE, ROUTE_CONTENT_MANAGEMENT)
        }
        return PendingIntent.getActivity(
            context,
            NOTIF_AGGREGATE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun canPostNotifications(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    private fun postSafely(
        context: Context,
        id: Int,
        notification: android.app.Notification
    ) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return
        runCatching { manager.notify(id, notification) }
    }
}
