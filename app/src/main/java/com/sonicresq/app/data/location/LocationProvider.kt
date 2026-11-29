package com.sonicresq.app.data.location

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import androidx.core.content.ContextCompat
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.sonicresq.app.domain.location.LocationResult
import com.sonicresq.app.domain.model.LocationSource
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

class LocationProvider(
    private val context: Context
) {

    private val fusedLocationClient =
        LocationServices.getFusedLocationProviderClient(context)

    fun hasLocationPermission(): Boolean {

        val fineGranted =
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED

        val coarseGranted =
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_COARSE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED

        return fineGranted || coarseGranted
    }

    @SuppressLint("MissingPermission")
    suspend fun getCurrentLocation(): LocationResult {

        if (!hasLocationPermission()) {
            return LocationResult(
                location = "UNKNOWN",
                latitude = null,
                longitude = null,
                accuracyMeters = null,
                source = LocationSource.UNKNOWN,
                timestamp = System.currentTimeMillis()
            )
        }

        val location = suspendCancellableCoroutine<Location?> { continuation ->

            fusedLocationClient
                .getCurrentLocation(
                    Priority.PRIORITY_HIGH_ACCURACY,
                    null
                )
                .addOnSuccessListener { result ->
                    continuation.resume(result)
                }
                .addOnFailureListener {
                    continuation.resume(null)
                }
        }

        return location?.toLocationResult()
            ?: getLastKnownLocation()
    }

    @SuppressLint("MissingPermission")
    private suspend fun getLastKnownLocation(): LocationResult {

        val lastLocation =
            suspendCancellableCoroutine<Location?> { continuation ->

                fusedLocationClient
                    .lastLocation
                    .addOnSuccessListener { result ->
                        continuation.resume(result)
                    }
                    .addOnFailureListener {
                        continuation.resume(null)
                    }
            }

        return lastLocation?.let {
            it.toLocationResult(
                source = LocationSource.LAST_KNOWN
            )
        } ?: LocationResult(
            location = "UNKNOWN",
            latitude = null,
            longitude = null,
            accuracyMeters = null,
            source = LocationSource.UNKNOWN,
            timestamp = System.currentTimeMillis()
        )
    }

    private fun Location.toLocationResult(
        source: LocationSource = LocationSource.GPS
    ): LocationResult {

        return LocationResult(
            location = "${latitude},${longitude}",
            latitude = latitude,
            longitude = longitude,
            accuracyMeters =
                if (hasAccuracy()) accuracy else null,
            source = source,
            timestamp = System.currentTimeMillis()
        )
    }
}