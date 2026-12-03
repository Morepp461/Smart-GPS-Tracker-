package com.example.location

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import android.os.Looper
import androidx.core.content.ContextCompat
import com.example.model.GpsProfile
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority

class FusedLocationTracker(private val context: Context) {

    private val fusedClient: FusedLocationProviderClient =
        LocationServices.getFusedLocationProviderClient(context)
    private val locationManager: LocationManager? =
        context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager

    private var activeCallback: LocationCallback? = null
    private var activeGpsListener: LocationListener? = null
    private var currentProfile: GpsProfile = GpsProfile.BALANCED

    fun hasLocationPermission(): Boolean {
        val fine = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        return fine || coarse
    }

    fun isLocationEnabled(): Boolean {
        val manager = locationManager ?: return false
        return runCatching {
            manager.isProviderEnabled(LocationManager.GPS_PROVIDER) ||
                manager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)
        }.getOrDefault(false)
    }

    @SuppressLint("MissingPermission")
    fun startUpdates(
        profile: GpsProfile,
        onFix: (RawGpsFix) -> Unit,
        onProviderStateChanged: (Boolean) -> Unit
    ) {
        if (!hasLocationPermission()) return
        stopUpdates()
        currentProfile = profile

        val intervalMs = when (profile) {
            GpsProfile.HIGH_ACCURACY -> 2_000L
            GpsProfile.BALANCED -> 4_000L
        }
        val minIntervalMs = when (profile) {
            GpsProfile.HIGH_ACCURACY -> 1_000L
            GpsProfile.BALANCED -> 2_000L
        }
        val priority = when (profile) {
            GpsProfile.HIGH_ACCURACY -> Priority.PRIORITY_HIGH_ACCURACY
            GpsProfile.BALANCED -> Priority.PRIORITY_BALANCED_POWER_ACCURACY
        }

        val request = LocationRequest.Builder(priority, intervalMs)
            .setMinUpdateIntervalMillis(minIntervalMs)
            .setWaitForAccurateLocation(false)
            .build()

        val callback = object : LocationCallback() {
            override fun onLocationResult(result: LocationResult) {
                for (loc in result.locations) {
                    onFix(loc.toRawGpsFix())
                }
            }
        }
        activeCallback = callback
        runCatching {
            fusedClient.requestLocationUpdates(request, callback, Looper.getMainLooper())
        }

        // Also register passive/GPS provider state listener to detect GPS toggle off/on immediately
        val listener = object : LocationListener {
            override fun onLocationChanged(location: Location) {
                // FusedLocationProvider is primary; direct GPS fix used if Fused is silent
                if (activeCallback == null) {
                    onFix(location.toRawGpsFix())
                }
            }

            override fun onProviderEnabled(provider: String) {
                onProviderStateChanged(isLocationEnabled())
            }

            override fun onProviderDisabled(provider: String) {
                onProviderStateChanged(isLocationEnabled())
            }

            @Deprecated("Deprecated in API 29")
            override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) = Unit
        }
        activeGpsListener = listener
        runCatching {
            if (locationManager?.isProviderEnabled(LocationManager.GPS_PROVIDER) == true) {
                locationManager.requestLocationUpdates(
                    LocationManager.GPS_PROVIDER,
                    intervalMs * 2,
                    3f,
                    listener,
                    Looper.getMainLooper()
                )
            }
        }
    }

    fun updateProfile(
        profile: GpsProfile,
        onFix: (RawGpsFix) -> Unit,
        onProviderStateChanged: (Boolean) -> Unit
    ) {
        if (currentProfile != profile && activeCallback != null) {
            startUpdates(profile, onFix, onProviderStateChanged)
        }
    }

    fun stopUpdates() {
        activeCallback?.let { cb ->
            runCatching { fusedClient.removeLocationUpdates(cb) }
        }
        activeCallback = null
        activeGpsListener?.let { listener ->
            runCatching { locationManager?.removeUpdates(listener) }
        }
        activeGpsListener = null
    }

    private fun Location.toRawGpsFix(): RawGpsFix = RawGpsFix(
        latitude = latitude,
        longitude = longitude,
        timestampMs = if (time > 0L) time else System.currentTimeMillis(),
        horizontalAccuracyMeters = if (hasAccuracy()) accuracy else 999f,
        altitudeMeters = if (hasAltitude()) altitude else null,
        verticalAccuracyMeters = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O && hasVerticalAccuracy()) {
            verticalAccuracyMeters
        } else null,
        speedMps = if (hasSpeed()) speed else null,
        bearingDeg = if (hasBearing()) bearing else null
    )
}
