package com.yesh.gpsapp

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.core.os.bundleOf
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import com.google.android.material.snackbar.Snackbar
import com.yesh.gpsapp.databinding.FragmentFirstBinding
import com.yesh.gpsapp.location.LocationHelper
import java.util.Locale

class FirstFragment : Fragment() {

    private var _binding: FragmentFirstBinding? = null
    private val binding get() = _binding!!

    private lateinit var locationHelper: LocationHelper
    private var currentLatitude: Double = 12.9716
    private var currentLongitude: Double = 77.5946
    private var hasFix = false

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val granted = permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            startTracking()
        } else {
            Snackbar.make(binding.root, "Location permission is required.", Snackbar.LENGTH_LONG).show()
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentFirstBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        locationHelper = LocationHelper(requireContext())

        binding.tvGreeting.text = getString(R.string.greeting_format, "Yeshwanth")
        binding.mapView.setLocation(currentLatitude, currentLongitude)

        setupClicks()
        requestNotificationPermissionIfNeeded()
    }

    private fun setupClicks() {
        binding.btnToggleTracking.setOnClickListener {
            if (locationHelper.isTracking()) stopTracking() else ensurePermissionAndStart()
        }
        binding.actionGetLocation.setOnClickListener {
            ensurePermissionThen {
                locationHelper.getCurrentLocation(locationListener)
            }
        }
        binding.actionCreateGeofence.setOnClickListener { navigateToCreateGeofence() }
        binding.navMap.setOnClickListener { navigateToCreateGeofence() }
        binding.btnRecenter.setOnClickListener {
            binding.mapView.setLocation(currentLatitude, currentLongitude)
        }
        binding.actionGeofences.setOnClickListener {
            Toast.makeText(requireContext(), "Open Create Geofence to manage zones", Toast.LENGTH_SHORT).show()
            navigateToCreateGeofence()
        }
        binding.actionSettings.setOnClickListener {
            Toast.makeText(requireContext(), "Settings coming soon", Toast.LENGTH_SHORT).show()
        }
        binding.navSettings.setOnClickListener {
            Toast.makeText(requireContext(), "Settings coming soon", Toast.LENGTH_SHORT).show()
        }
    }

    private fun navigateToCreateGeofence() {
        val args = bundleOf(
            "latitude" to currentLatitude,
            "longitude" to currentLongitude
        )
        findNavController().navigate(R.id.action_FirstFragment_to_SecondFragment, args)
    }

    private fun ensurePermissionAndStart() {
        ensurePermissionThen { startTracking() }
    }

    private fun ensurePermissionThen(onGranted: () -> Unit) {
        if (locationHelper.hasLocationPermission()) {
            onGranted()
        } else {
            val perms = mutableListOf(
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_COARSE_LOCATION
            )
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                perms.add(Manifest.permission.POST_NOTIFICATIONS)
            }
            permissionLauncher.launch(perms.toTypedArray())
        }
    }

    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                requireContext(),
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                permissionLauncher.launch(arrayOf(Manifest.permission.POST_NOTIFICATIONS))
            }
        }
    }

    private fun startTracking() {
        locationHelper.startContinuousTracking(locationListener)
        updateTrackingUi(true)
    }

    private fun stopTracking() {
        locationHelper.stopContinuousTracking()
        updateTrackingUi(false)
    }

    private fun updateTrackingUi(tracking: Boolean) {
        if (_binding == null) return
        binding.tvLiveBadge.visibility = if (tracking) View.VISIBLE else View.GONE
        binding.tvTrackingSubtitle.text = if (tracking) {
            getString(R.string.tracking_subtitle)
        } else {
            getString(R.string.tracking_idle)
        }
        binding.btnToggleTracking.text = if (tracking) {
            getString(R.string.stop_tracking)
        } else {
            getString(R.string.start_tracking)
        }
        binding.btnToggleTracking.setIconResource(
            if (tracking) R.drawable.ic_geo_stop else R.drawable.ic_geo_play
        )
    }

    private val locationListener = object : LocationHelper.LocationResultListener {
        override fun onLocationReceived(
            latitude: Double,
            longitude: Double,
            accuracy: Float,
            provider: String
        ) {
            if (_binding == null) return
            hasFix = true
            currentLatitude = latitude
            currentLongitude = longitude
            binding.tvLatitude.text = String.format(Locale.US, "%.6f°", latitude)
            binding.tvLongitude.text = String.format(Locale.US, "%.6f°", longitude)
            binding.tvAccuracy.text = String.format(Locale.US, "± %.1f m", accuracy)
            binding.tvUpdated.text = getString(R.string.just_now)
            binding.mapView.setLocation(latitude, longitude)
        }

        override fun onError(errorMessage: String) {
            if (_binding == null) return
            Snackbar.make(binding.root, errorMessage, Snackbar.LENGTH_LONG).show()
        }
    }

    override fun onDestroyView() {
        locationHelper.stopContinuousTracking()
        _binding = null
        super.onDestroyView()
    }
}
