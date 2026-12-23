package com.yesh.gpsapp.geofence

import android.Manifest
import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import com.google.android.gms.common.api.ApiException
import com.google.android.gms.location.Geofence
import com.google.android.gms.location.GeofenceStatusCodes
import com.google.android.gms.location.GeofencingClient
import com.google.android.gms.location.GeofencingRequest
import com.google.android.gms.location.LocationServices

/**
 * Registers / removes circular geofences via Play Services GeofencingClient.
 * Uses an explicit Intent + FLAG_MUTABLE PendingIntent (required for geofence callbacks on API 31+).
 */
class GeofenceManager(private val context: Context) {

    private val geofencingClient: GeofencingClient =
        LocationServices.getGeofencingClient(context)

    companion object {
        const val ACTION_GEOFENCE_EVENT = "com.yesh.gpsapp.ACTION_GEOFENCE_EVENT"
        const val DEFAULT_GEOFENCE_ID = "GeoLynk_Geofence_1"
        const val DEFAULT_RADIUS_METERS = 200.0f
        const val TRANSITION_ENTER_EXIT =
            Geofence.GEOFENCE_TRANSITION_ENTER or Geofence.GEOFENCE_TRANSITION_EXIT
        const val TRANSITION_ENTER_ONLY = Geofence.GEOFENCE_TRANSITION_ENTER
    }

    interface GeofenceCallback {
        fun onSuccess(message: String)
        fun onFailure(errorMessage: String)
    }

    private fun geofencePendingIntent(): PendingIntent {
        val intent = Intent(context, GeofenceReceiver::class.java).apply {
            action = ACTION_GEOFENCE_EVENT
        }
        // Geofencing requires a mutable PendingIntent so Play Services can fill transition extras.
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
        return PendingIntent.getBroadcast(context, 1001, intent, flags)
    }

    fun hasFineLocationPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun createGeofence(
        requestId: String = DEFAULT_GEOFENCE_ID,
        latitude: Double,
        longitude: Double,
        radiusMeters: Float = DEFAULT_RADIUS_METERS,
        transitionTypes: Int = TRANSITION_ENTER_EXIT
    ): Geofence {
        return Geofence.Builder()
            .setRequestId(requestId)
            .setCircularRegion(latitude, longitude, radiusMeters.coerceIn(50f, 1000f))
            .setExpirationDuration(Geofence.NEVER_EXPIRE)
            .setTransitionTypes(transitionTypes)
            .setNotificationResponsiveness(5000)
            .build()
    }

    @SuppressLint("MissingPermission")
    fun addGeofence(
        latitude: Double,
        longitude: Double,
        radiusMeters: Float = DEFAULT_RADIUS_METERS,
        requestId: String = DEFAULT_GEOFENCE_ID,
        transitionTypes: Int = TRANSITION_ENTER_EXIT,
        callback: GeofenceCallback
    ) {
        if (!hasFineLocationPermission()) {
            callback.onFailure("Fine location permission is required to add a geofence.")
            return
        }

        val geofence = createGeofence(
            requestId = requestId,
            latitude = latitude,
            longitude = longitude,
            radiusMeters = radiusMeters,
            transitionTypes = transitionTypes
        )
        val request = GeofencingRequest.Builder()
            .setInitialTrigger(GeofencingRequest.INITIAL_TRIGGER_ENTER)
            .addGeofence(geofence)
            .build()

        // Remove existing then add — avoids "too many geofences" / stale PendingIntent issues
        val pi = geofencePendingIntent()
        geofencingClient.removeGeofences(pi).addOnCompleteListener {
            geofencingClient.addGeofences(request, pi)
                .addOnSuccessListener {
                    callback.onSuccess(
                        "Geofence registered (${radiusMeters.toInt()}m). You'll be notified on transitions."
                    )
                }
                .addOnFailureListener { exception ->
                    callback.onFailure(mapGeofenceError(exception))
                }
        }
    }

    fun removeGeofences(callback: GeofenceCallback) {
        geofencingClient.removeGeofences(geofencePendingIntent())
            .addOnSuccessListener { callback.onSuccess("Geofence removed.") }
            .addOnFailureListener { exception ->
                callback.onFailure(mapGeofenceError(exception))
            }
    }

    private fun mapGeofenceError(exception: Exception): String {
        if (exception is ApiException) {
            val code = exception.statusCode
            val detail = GeofenceStatusCodes.getStatusCodeString(code)
            return when (code) {
                GeofenceStatusCodes.GEOFENCE_NOT_AVAILABLE ->
                    "Geofencing unavailable. Enable Google Location Accuracy / Location services."
                GeofenceStatusCodes.GEOFENCE_TOO_MANY_GEOFENCES ->
                    "Too many geofences. Remove existing ones and try again."
                GeofenceStatusCodes.GEOFENCE_INSUFFICIENT_LOCATION_PERMISSION ->
                    "Location permission insufficient. Grant Precise Location."
                else -> "Geofence error ($code): $detail"
            }
        }
        return "Failed to update geofence: ${exception.localizedMessage ?: exception.message}"
    }
}
