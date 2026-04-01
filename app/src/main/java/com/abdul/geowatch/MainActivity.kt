package com.abdul.geowatch

import android.Manifest
import android.content.pm.PackageManager
import android.location.Location
import android.os.Bundle
import android.os.Looper
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : AppCompatActivity() {
    private lateinit var fusedLocationClient: FusedLocationProviderClient
    private lateinit var latitudeValue: TextView
    private lateinit var longitudeValue: TextView
    private lateinit var accuracyValue: TextView
    private lateinit var statusValue: TextView
    private lateinit var versionValue: TextView
    private lateinit var updatedAtValue: TextView

    private val locationCallback = object : LocationCallback() {
        override fun onLocationResult(result: LocationResult) {
            val location = result.lastLocation ?: return
            renderLocation(location)
        }
    }

    private val permissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { grants ->
            val approved = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
                grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
            if (approved) {
                startLocationUpdates()
            } else {
                showPermissionDenied()
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)
        latitudeValue = findViewById(R.id.latitudeValue)
        longitudeValue = findViewById(R.id.longitudeValue)
        accuracyValue = findViewById(R.id.accuracyValue)
        statusValue = findViewById(R.id.statusValue)
        versionValue = findViewById(R.id.versionValue)
        updatedAtValue = findViewById(R.id.updatedAtValue)

        versionValue.text = getString(R.string.version_value, resolveAppVersion())
    }

    override fun onStart() {
        super.onStart()
        ensureLocationPermission()
    }

    override fun onStop() {
        fusedLocationClient.removeLocationUpdates(locationCallback)
        super.onStop()
    }

    override fun onDestroy() {
        fusedLocationClient.removeLocationUpdates(locationCallback)
        super.onDestroy()
    }

    private fun ensureLocationPermission() {
        val hasFine = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val hasCoarse = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        if (hasFine || hasCoarse) {
            startLocationUpdates()
            return
        }

        statusValue.text = getString(R.string.status_waiting_permission)
        permissionLauncher.launch(
            arrayOf(
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_COARSE_LOCATION
            )
        )
    }

    private fun startLocationUpdates() {
        statusValue.text = getString(R.string.status_searching)

        val request = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 3_000L)
            .setMinUpdateIntervalMillis(2_000L)
            .build()

        fusedLocationClient.lastLocation.addOnSuccessListener { location ->
            if (location != null) {
                renderLocation(location)
            }
        }

        @Suppress("MissingPermission")
        fusedLocationClient.requestLocationUpdates(
            request,
            locationCallback,
            Looper.getMainLooper()
        )
    }

    private fun renderLocation(location: Location) {
        latitudeValue.text = formatCoordinate(location.latitude)
        longitudeValue.text = formatCoordinate(location.longitude)
        accuracyValue.text = getString(
            R.string.accuracy_value,
            String.format(Locale.US, "%.1f", location.accuracy)
        )
        statusValue.text = getString(
            R.string.last_update_compact,
            formatTimestamp(location.time.takeIf { it > 0 } ?: System.currentTimeMillis())
        )
        updatedAtValue.text = getString(R.string.version_value, resolveAppVersion())
    }

    private fun showPermissionDenied() {
        latitudeValue.text = "--"
        longitudeValue.text = "--"
        accuracyValue.text = getString(R.string.accuracy_unknown)
        statusValue.text = getString(R.string.status_permission_denied)
        updatedAtValue.text = getString(R.string.version_value, resolveAppVersion())
    }

    private fun formatCoordinate(value: Double): String {
        return String.format(Locale.US, "%.6f", value)
    }

    private fun resolveAppVersion(): String {
        return runCatching {
            packageManager.getPackageInfo(packageName, 0).versionName ?: "1.0"
        }.getOrDefault("1.0")
    }

    private fun formatTimestamp(timeMillis: Long): String {
        return SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date(timeMillis))
    }
}
