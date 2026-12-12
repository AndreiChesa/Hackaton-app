package com.example.wellness_phone.data.location

import com.example.wellness_phone.data.model.GeoPoint

/** A single location reading with its horizontal accuracy and fix timestamp. */
data class LocationFix(
    val point: GeoPoint,
    val accuracyMeters: Float,
    val timestampMillis: Long,
)

/** On-demand single-fix location source. Never tracks continuously in the background. */
interface LocationProvider {
    suspend fun getCurrentLocation(): Result<LocationFix>
}
