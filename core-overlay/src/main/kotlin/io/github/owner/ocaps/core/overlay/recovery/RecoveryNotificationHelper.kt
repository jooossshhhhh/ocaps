package io.github.owner.ocaps.core.overlay.recovery

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import io.github.owner.ocaps.core.overlay.R

/**
 * Posts and clears the "Ocaps stopped, tap to fix" recovery notification pointing directly
 * to the in-app ColorOS battery & auto-start setup guide.
 */
object RecoveryNotificationHelper {
    const val CHANNEL_ID = "ocaps_recovery"
    const val NOTIFICATION_ID = 1002
    const val EXTRA_OPEN_BATTERY_GUIDE = "io.github.owner.ocaps.extra.OPEN_BATTERY_GUIDE"

    fun showServiceStoppedNotification(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        ensureChannel(context, manager)

        val launchIntent =
            context.packageManager.getLaunchIntentForPackage(context.packageName)?.apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(EXTRA_OPEN_BATTERY_GUIDE, true)
            } ?: return

        val pendingIntent =
            PendingIntent.getActivity(
                context,
                NOTIFICATION_ID,
                launchIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )

        val notification =
            NotificationCompat
                .Builder(context, CHANNEL_ID)
                .setSmallIcon(android.R.drawable.stat_sys_warning)
                .setContentTitle(context.getString(R.string.ocaps_recovery_notif_title))
                .setContentText(context.getString(R.string.ocaps_recovery_notif_body))
                .setAutoCancel(true)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setContentIntent(pendingIntent)
                .build()

        runCatching { manager.notify(NOTIFICATION_ID, notification) }
    }

    fun dismiss(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        runCatching { manager.cancel(NOTIFICATION_ID) }
    }

    private fun ensureChannel(
        context: Context,
        manager: NotificationManager,
    ) {
        if (manager.getNotificationChannel(CHANNEL_ID) != null) return
        val channel =
            NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.ocaps_recovery_channel_name),
                NotificationManager.IMPORTANCE_HIGH,
            ).apply {
                description = context.getString(R.string.ocaps_recovery_channel_desc)
            }
        manager.createNotificationChannel(channel)
    }
}
