package com.sonicresq.app.domain.location

import com.sonicresq.app.domain.model.LocationSource

data class LocationResult(
    val location: String,
    val latitude: Double?,
    val longitude: Double?,
    val accuracyMeters: Float?,
    val source: LocationSource,
    val timestamp: Long
)