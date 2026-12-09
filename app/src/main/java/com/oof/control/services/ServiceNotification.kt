package com.oof.control.services

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import androidx.core.app.NotificationCompat
import com.oof.control.MainActivity
import com.oof.control.R

/**
 * One notification for all of the app's foreground services.
 *
 * ColorOS kills background services of normal apps, so the services run in the foreground, but they must not each
 * add an entry to the notification shade. They all use the battery stats notification (same channel and id): when it
 * is already there it is reused unchanged, otherwise a minimal one is created.
 */
object ServiceNotification {

    fun startForeground(service: Service) {
        val nm = service.getSystemService(NotificationManager::class.java)
        val notification = existing(nm) ?: build(service, nm)
        val id = BatteryStatsService.NOTIFICATION_ID
        if (Build.VERSION.SDK_INT >= 34) {
            service.startForeground(id, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            service.startForeground(id, notification)
        }
    }

    private fun existing(nm: NotificationManager): Notification? =
        try {
            nm.activeNotifications.firstOrNull { it.id == BatteryStatsService.NOTIFICATION_ID }?.notification
        } catch (_: Exception) {
            null
        }

    private fun build(service: Service, nm: NotificationManager): Notification {
        nm.createNotificationChannel(
            NotificationChannel(BatteryStatsService.CHANNEL_ID, "Battery Statistics", NotificationManager.IMPORTANCE_LOW).apply {
                description = "Shows battery usage statistics"
                setShowBadge(false)
            }
        )
        val open = PendingIntent.getActivity(
            service, 0, Intent(service, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        return NotificationCompat.Builder(service, BatteryStatsService.CHANNEL_ID)
            .setContentTitle("OOF Control")
            .setSmallIcon(R.drawable.ic_notification)
            .setContentIntent(open)
            .setOngoing(true)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }
}
