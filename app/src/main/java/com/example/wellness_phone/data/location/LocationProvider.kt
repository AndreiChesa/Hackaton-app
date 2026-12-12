package com.example.wellness_phone.data.location

import com.example.wellness_phone.data.model.GeoPoint

/**
 * A single location reading.
 * [ageMillis] is monotonic sensor age (from `elapsedRealtimeNanos`), independent of demo time travel.
 * [accuracyMeters] is `null` if the provider did not report horizontal accuracy.
 */
data class LocationFix(
    val point: GeoPoint,
    val accuracyMeters: Float?,
    val ageMillis: Long,
)

/** On-demand single-fix location source. Never tracks continuously in the background. */
interface LocationProvider {
    suspend fun getCurrentLocation(): Result<LocationFix>
}
