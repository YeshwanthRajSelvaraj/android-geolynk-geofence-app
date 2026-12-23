package com.yesh.gpsapp.location

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.os.Looper
import androidx.core.content.ContextCompat
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource

/**
 * LocationHelper encapsulates single-shot and continuous GPS tracking.
 */
class LocationHelper(private val context: Context) {

    private val fusedLocationClient: FusedLocationProviderClient =
        LocationServices.getFusedLocationProviderClient(context)

    private var locationCallback: LocationCallback? = null
    private var isTracking = false

    interface LocationResultListener {
        fun onLocationReceived(latitude: Double, longitude: Double, accuracy: Float, provider: String)
        fun onError(errorMessage: String)
    }

    fun hasLocationPermission(): Boolean {
        val fineLocation = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        val coarseLocation = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        return fineLocation || coarseLocation
    }

    fun isTracking(): Boolean = isTracking

    @SuppressLint("MissingPermission")
    fun getCurrentLocation(listener: LocationResultListener) {
        if (!hasLocationPermission()) {
            listener.onError("Location permission is not granted.")
            return
        }

        val cancellationTokenSource = CancellationTokenSource()
        fusedLocationClient.getCurrentLocation(
            Priority.PRIORITY_HIGH_ACCURACY,
            cancellationTokenSource.token
        ).addOnSuccessListener { location: Location? ->
            if (location != null) {
                dispatch(location, listener)
            } else {
                getLastKnownLocation(listener)
            }
        }.addOnFailureListener { exception ->
            listener.onError("Failed to obtain location: ${exception.localizedMessage}")
        }
    }

    @SuppressLint("MissingPermission")
    fun startContinuousTracking(listener: LocationResultListener) {
        if (!hasLocationPermission()) {
            listener.onError("Location permission is not granted.")
            return
        }
        if (isTracking) return

        val request = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 2000L)
            .setMinUpdateIntervalMillis(1000L)
            .setMinUpdateDistanceMeters(1f)
            .build()

        val callback = object : LocationCallback() {
            override fun onLocationResult(result: LocationResult) {
                val location = result.lastLocation ?: return
                dispatch(location, listener)
            }
        }
        locationCallback = callback
        fusedLocationClient.requestLocationUpdates(request, callback, Looper.getMainLooper())
        isTracking = true

        // Immediate fix so UI updates without waiting for first interval
        getCurrentLocation(listener)
    }

    fun stopContinuousTracking() {
        locationCallback?.let { fusedLocationClient.removeLocationUpdates(it) }
        locationCallback = null
        isTracking = false
    }

    @SuppressLint("MissingPermission")
    private fun getLastKnownLocation(listener: LocationResultListener) {
        if (!hasLocationPermission()) {
            listener.onError("Location permission is not granted.")
            return
        }

        fusedLocationClient.lastLocation
            .addOnSuccessListener { location: Location? ->
                if (location != null) {
                    dispatch(location, listener)
                } else {
                    listener.onError(
                        "Location is currently unavailable. Please ensure GPS/Location is enabled."
                    )
                }
            }
            .addOnFailureListener { exception ->
                listener.onError("Failed to get last location: ${exception.localizedMessage}")
            }
    }

    private fun dispatch(location: Location, listener: LocationResultListener) {
        val provider = location.provider ?: "FusedLocationProvider"
        listener.onLocationReceived(
            latitude = location.latitude,
            longitude = location.longitude,
            accuracy = location.accuracy,
            provider = provider
        )
    }
}
