package com.yesh.gpsapp

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.SeekBar
import androidx.activity.result.contract.ActivityResultContracts
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import com.google.android.material.snackbar.Snackbar
import com.yesh.gpsapp.databinding.FragmentSecondBinding
import com.yesh.gpsapp.geofence.GeofenceManager
import com.yesh.gpsapp.map.GeoLynkMapView
import java.util.Locale

class SecondFragment : Fragment() {

    private var _binding: FragmentSecondBinding? = null
    private val binding get() = _binding!!

    private lateinit var geofenceManager: GeofenceManager
    private var centerLat = 12.9716
    private var centerLng = 77.5946
    private var radiusMeters = 200f
    private var enterAndExit = true
    private var pendingCreate = false

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val fine = permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true
        if (fine && pendingCreate) {
            pendingCreate = false
            registerGeofence()
        } else if (!fine) {
            binding.tvGeofenceStatus.text = "Precise location permission required."
            Snackbar.make(binding.root, "Grant Precise Location to create geofences.", Snackbar.LENGTH_LONG).show()
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentSecondBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        geofenceManager = GeofenceManager(requireContext())

        centerLat = arguments?.getDouble("latitude") ?: 12.9716
        centerLng = arguments?.getDouble("longitude") ?: 77.5946

        binding.mapView.setLocation(centerLat, centerLng)
        binding.mapView.setGeofenceVisible(true)
        binding.mapView.setGeofenceRadiusMeters(radiusMeters)
        binding.mapView.onMapTapListener = object : GeoLynkMapView.OnMapTapListener {
            override fun onMapTapped(latitude: Double, longitude: Double) {
                centerLat = latitude
                centerLng = longitude
            }
        }

        // SeekBar: progress 0..950 maps to 50..1000m
        binding.sliderRadius.progress = (radiusMeters - 50f).toInt().coerceIn(0, 950)
        binding.tvRadiusValue.text = getString(R.string.radius_meters, radiusMeters.toInt())
        binding.sliderRadius.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                radiusMeters = 50f + progress
                binding.tvRadiusValue.text = getString(R.string.radius_meters, radiusMeters.toInt())
                binding.mapView.setGeofenceRadiusMeters(radiusMeters)
            }
            override fun onStartTrackingTouch(seekBar: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {}
        })

        binding.btnBack.setOnClickListener {
            findNavController().navigateUp()
        }

        binding.optionEnterExit.setOnClickListener { selectAlertType(enterAndExit = true) }
        binding.optionEnterOnly.setOnClickListener { selectAlertType(enterAndExit = false) }
        selectAlertType(true)

        binding.btnCreateGeofence.setOnClickListener { onCreateClicked() }
    }

    private fun selectAlertType(enterAndExit: Boolean) {
        this.enterAndExit = enterAndExit
        binding.optionEnterExit.isSelected = enterAndExit
        binding.optionEnterOnly.isSelected = !enterAndExit
        binding.iconEnterExitCheck.visibility = if (enterAndExit) View.VISIBLE else View.INVISIBLE
        binding.iconEnterOnlyCheck.visibility = if (enterAndExit) View.INVISIBLE else View.VISIBLE
    }

    private fun onCreateClicked() {
        centerLat = binding.mapView.getCenterLatitude()
        centerLng = binding.mapView.getCenterLongitude()

        if (!geofenceManager.hasFineLocationPermission()) {
            pendingCreate = true
            val perms = mutableListOf(
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_COARSE_LOCATION
            )
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                perms.add(Manifest.permission.POST_NOTIFICATIONS)
            }
            permissionLauncher.launch(perms.toTypedArray())
            return
        }
        registerGeofence()
    }

    private fun registerGeofence() {
        val name = binding.etName.text?.toString()?.trim().orEmpty()
        val requestId = if (name.isNotEmpty()) {
            "GeoLynk_${name.replace("\\s+".toRegex(), "_")}"
        } else {
            GeofenceManager.DEFAULT_GEOFENCE_ID
        }
        val transitions = if (enterAndExit) {
            GeofenceManager.TRANSITION_ENTER_EXIT
        } else {
            GeofenceManager.TRANSITION_ENTER_ONLY
        }

        binding.tvGeofenceStatus.text = "Registering geofence..."
        binding.btnCreateGeofence.isEnabled = false

        geofenceManager.addGeofence(
            latitude = centerLat,
            longitude = centerLng,
            radiusMeters = radiusMeters,
            requestId = requestId,
            transitionTypes = transitions,
            callback = object : GeofenceManager.GeofenceCallback {
                override fun onSuccess(message: String) {
                    if (_binding == null) return
                    binding.btnCreateGeofence.isEnabled = true
                    val desc = binding.etDescription.text?.toString()?.trim().orEmpty()
                    val extra = buildString {
                        append(message)
                        if (name.isNotEmpty()) append(" Name: $name.")
                        if (desc.isNotEmpty()) append(" $desc")
                        append(
                            String.format(
                                Locale.US,
                                " Center: %.5f, %.5f",
                                centerLat,
                                centerLng
                            )
                        )
                    }
                    binding.tvGeofenceStatus.text = extra
                    Snackbar.make(binding.root, "Geofence created successfully", Snackbar.LENGTH_LONG).show()
                }

                override fun onFailure(errorMessage: String) {
                    if (_binding == null) return
                    binding.btnCreateGeofence.isEnabled = true
                    binding.tvGeofenceStatus.text = errorMessage
                    Snackbar.make(binding.root, errorMessage, Snackbar.LENGTH_LONG).show()
                }
            }
        )
    }

    override fun onDestroyView() {
        _binding = null
        super.onDestroyView()
    }
}
