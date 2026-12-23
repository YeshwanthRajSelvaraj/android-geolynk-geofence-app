package com.yesh.gpsapp.geofence

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.google.android.gms.location.Geofence
import com.google.android.gms.location.GeofenceStatusCodes
import com.google.android.gms.location.GeofencingEvent
import com.yesh.gpsapp.notification.NotificationHelper

class GeofenceReceiver : BroadcastReceiver() {

    companion object {
        private const val TAG = "GeofenceReceiver"
    }

    override fun onReceive(context: Context, intent: Intent) {
        val geofencingEvent = GeofencingEvent.fromIntent(intent)
        if (geofencingEvent == null) {
            Log.e(TAG, "GeofencingEvent is null")
            return
        }

        if (geofencingEvent.hasError()) {
            val errorMessage = GeofenceStatusCodes.getStatusCodeString(geofencingEvent.errorCode)
            Log.e(TAG, "Geofencing error: $errorMessage")
            return
        }

        val transitionType = geofencingEvent.geofenceTransition
        val triggeringGeofences = geofencingEvent.triggeringGeofences ?: emptyList()
        val geofenceIds = triggeringGeofences.joinToString(", ") { it.requestId }
        val notificationHelper = NotificationHelper(context)

        when (transitionType) {
            Geofence.GEOFENCE_TRANSITION_ENTER -> {
                Log.d(TAG, "Geofence Entered: $geofenceIds")
                notificationHelper.sendGeofenceNotification(
                    title = "Geofence Entered",
                    message = "You entered $geofenceIds"
                )
            }
            Geofence.GEOFENCE_TRANSITION_EXIT -> {
                Log.d(TAG, "Geofence Exited: $geofenceIds")
                notificationHelper.sendGeofenceNotification(
                    title = "Geofence Exited",
                    message = "You left $geofenceIds"
                )
            }
            else -> Log.w(TAG, "Unknown geofence transition: $transitionType")
        }
    }
}
