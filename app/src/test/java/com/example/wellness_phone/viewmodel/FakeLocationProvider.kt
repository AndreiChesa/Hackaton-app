package com.example.wellness_phone.viewmodel

import com.example.wellness_phone.data.location.LocationFix
import com.example.wellness_phone.data.location.LocationProvider
import com.example.wellness_phone.data.model.GeoPoint

class FakeLocationProvider : LocationProvider {

    var nextResult: Result<LocationFix> = Result.failure(IllegalStateException("No fix configured"))
    var requestCount: Int = 0
        private set

    fun setFix(
        point: GeoPoint,
        accuracyMeters: Float = 15f,
        timestampMillis: Long = 0L,
    ) {
        nextResult = Result.success(LocationFix(point, accuracyMeters, timestampMillis))
    }

    fun setFailure(error: Throwable) {
        nextResult = Result.failure(error)
    }

    override suspend fun getCurrentLocation(): Result<LocationFix> {
        requestCount++
        return nextResult
    }
}
