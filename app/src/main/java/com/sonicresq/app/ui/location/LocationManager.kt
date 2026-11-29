package com.sonicresq.app.ui.location

import android.content.Context
import com.sonicresq.app.data.location.LocationProvider
import com.sonicresq.app.domain.location.LocationResult

class LocationManager(
    context: Context
) {

    private val locationProvider = LocationProvider(context)

    fun hasPermission(): Boolean {
        return locationProvider.hasLocationPermission()
    }

    suspend fun getCurrentLocation(): LocationResult {
        return locationProvider.getCurrentLocation()
    }
}