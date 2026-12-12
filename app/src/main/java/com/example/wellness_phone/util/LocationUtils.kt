package com.example.wellness_phone.util

import java.util.Locale
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

const val EARTH_RADIUS_METERS = 6_371_000.0

/** Maximum distance from a pin accepted by "I'm here" (issue #13). */
const val DEFAULT_QUEST_RADIUS_METERS = 150.0

/** Fixes older than 1 minute are rejected (issue #13). */
const val MAX_FIX_AGE_MILLIS = 60_000L

/** Fixes with accuracy worse than 100 m are rejected (issue #13). */
const val MAX_FIX_ACCURACY_METERS = 100f

fun isValidCoordinate(latitude: Double, longitude: Double): Boolean =
    latitude in -90.0..90.0 && longitude in -180.0..180.0

/** Haversine distance between two WGS84 coordinates in meters. */
fun distanceInMeters(lat1: Double, lng1: Double, lat2: Double, lng2: Double): Double {
    require(isValidCoordinate(lat1, lng1)) { "Invalid coordinates: ($lat1, $lng1)" }
    require(isValidCoordinate(lat2, lng2)) { "Invalid coordinates: ($lat2, $lng2)" }

    val dLat = Math.toRadians(lat2 - lat1)
    val dLng = Math.toRadians(lng2 - lng1)
    val a = sin(dLat / 2).pow(2) +
        cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLng / 2).pow(2)
    val c = 2 * atan2(sqrt(a), sqrt(1 - a))
    return EARTH_RADIUS_METERS * c
}

/** Returns `true` if the user is at most [radiusMeters] from the pin (inclusive). */
fun isWithinQuestRadius(
    userLat: Double,
    userLng: Double,
    questLat: Double,
    questLng: Double,
    radiusMeters: Double = DEFAULT_QUEST_RADIUS_METERS,
): Boolean {
    require(radiusMeters >= 0.0) { "Radius must be non-negative: $radiusMeters" }
    return distanceInMeters(userLat, userLng, questLat, questLng) <= radiusMeters
}

/** Formats meters as e.g. `350 m` or `1.5 km`. */
fun formatDistance(meters: Double): String =
    if (meters < 1_000) "${meters.roundToInt()} m"
    else String.format(Locale.US, "%.1f km", meters / 1_000)
