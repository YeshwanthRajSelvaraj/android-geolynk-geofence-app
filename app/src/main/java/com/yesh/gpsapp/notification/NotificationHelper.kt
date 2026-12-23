package com.yesh.gpsapp.notification

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.yesh.gpsapp.MainActivity
import com.yesh.gpsapp.R

/**
 * NotificationHelper manages creating notification channels and displaying
 * user notifications when Geofence ENTER and EXIT events occur.
 */
class NotificationHelper(private val context: Context) {

    companion object {
        const val CHANNEL_ID = "geofence_channel_id"
        const val CHANNEL_NAME = "Geofence Notifications"
        const val CHANNEL_DESCRIPTION = "Alerts triggered when entering or exiting a geofenced area"
        const val NOTIFICATION_ID = 1001
    }

    init {
        createNotificationChannel()
    }

    /**
     * Android 8.0 (API 26+) requires notifications to be associated with a NotificationChannel.
     */
    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val importance = NotificationManager.IMPORTANCE_HIGH
            val channel = NotificationChannel(CHANNEL_ID, CHANNEL_NAME, importance).apply {
                description = CHANNEL_DESCRIPTION
                enableVibration(true)
            }
            val notificationManager =
                context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            notificationManager.createNotificationChannel(channel)
        }
    }

    /**
     * Displays a notification when a geofence transition occurs.
     *
     * @param title Title of the alert (e.g. "Geofence Entered" or "Geofence Exited")
     * @param message Detailed message with geofence ID or timestamp
     */
    fun sendGeofenceNotification(title: String, message: String) {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }

        val pendingIntent = PendingIntent.getActivity(
            context,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_map)
            .setContentTitle(title)
            .setContentText(message)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .build()

        try {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
        } catch (e: SecurityException) {
            // Handled if POST_NOTIFICATIONS permission is not granted on Android 13+
            e.printStackTrace()
        }
    }
}
