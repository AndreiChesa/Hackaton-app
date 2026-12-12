package com.example.wellness_phone.data.location

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.os.CancellationSignal
import android.os.SystemClock
import androidx.core.content.ContextCompat
import com.example.wellness_phone.data.model.GeoPoint
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume

/**
 * [LocationProvider] backed by Android's platform [LocationManager.getCurrentLocation].
 * Reads a single fix on demand with no Play Services dependency.
 */
class PlatformLocationProvider(context: Context) : LocationProvider {

    private val appContext = context.applicationContext
    private val locationManager = appContext.getSystemService(Context.LOCATION_SERVICE) as LocationManager

    @SuppressLint("MissingPermission")
    override suspend fun getCurrentLocation(): Result<LocationFix> {
        if (!hasLocationPermission()) {
            return Result.failure(SecurityException("Location permission not granted"))
        }

        val provider = selectProvider()
            ?: return Result.failure(IllegalStateException("No enabled location provider"))

        val location = withTimeoutOrNull(FIX_TIMEOUT_MS) {
            requestSingleFix(provider)
        } ?: return Result.failure(IllegalStateException("Could not obtain a location fix"))

        val ageMillis = ((SystemClock.elapsedRealtimeNanos() - location.elapsedRealtimeNanos)
            .coerceAtLeast(0L)) / NANOS_PER_MILLI
        val accuracy = if (location.hasAccuracy()) location.accuracy else null

        return Result.success(
            LocationFix(
                point = GeoPoint(location.latitude, location.longitude),
                accuracyMeters = accuracy,
                ageMillis = ageMillis,
            ),
        )
    }

    @SuppressLint("MissingPermission")
    private suspend fun requestSingleFix(provider: String): Location? =
        suspendCancellableCoroutine { cont ->
            val signal = CancellationSignal()
            cont.invokeOnCancellation { signal.cancel() }
            try {
                locationManager.getCurrentLocation(
                    provider,
                    signal,
                    appContext.mainExecutor,
                ) { location ->
                    if (cont.isActive) cont.resume(location)
                }
            } catch (_: Exception) {
                if (cont.isActive) cont.resume(null)
            }
        }

    private fun selectProvider(): String? {
        val candidates = listOf(
            LocationManager.FUSED_PROVIDER,
            LocationManager.GPS_PROVIDER,
            LocationManager.NETWORK_PROVIDER,
        )
        return candidates.firstOrNull { provider ->
            runCatching { locationManager.isProviderEnabled(provider) }.getOrDefault(false)
        }
    }

    private fun hasLocationPermission(): Boolean =
        listOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
            .any { ContextCompat.checkSelfPermission(appContext, it) == PackageManager.PERMISSION_GRANTED }

    private companion object {
        const val FIX_TIMEOUT_MS = 15_000L
        const val NANOS_PER_MILLI = 1_000_000L
    }
}
