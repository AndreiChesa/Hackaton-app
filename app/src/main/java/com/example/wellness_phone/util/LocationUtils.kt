package com.example.wellness_phone.util

import java.util.Locale
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/** Raza medie a Pământului, folosită de formula Haversine. */
const val EARTH_RADIUS_METERS = 6_371_000.0

/** Raza în care utilizatorul e considerat „în sală”: 100 m, ca să tolereze deviația GPS din interior. */
const val DEFAULT_QUEST_RADIUS_METERS = 100.0

fun isValidCoordinate(latitude: Double, longitude: Double): Boolean =
    latitude in -90.0..90.0 && longitude in -180.0..180.0

/**
 * Distanța pe suprafața Pământului dintre două puncte, în metri (formula Haversine).
 *
 * @throws IllegalArgumentException dacă vreo coordonată e în afara intervalelor valide sau NaN.
 */
fun distanceInMeters(lat1: Double, lng1: Double, lat2: Double, lng2: Double): Double {
    require(isValidCoordinate(lat1, lng1)) { "Coordonate invalide: ($lat1, $lng1)" }
    require(isValidCoordinate(lat2, lng2)) { "Coordonate invalide: ($lat2, $lng2)" }

    val dLat = Math.toRadians(lat2 - lat1)
    val dLng = Math.toRadians(lng2 - lng1)
    val a = sin(dLat / 2).pow(2) +
        cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLng / 2).pow(2)
    val c = 2 * atan2(sqrt(a), sqrt(1 - a))
    return EARTH_RADIUS_METERS * c
}

/**
 * `true` dacă utilizatorul e la cel mult [radiusMeters] de quest (limita e inclusă).
 *
 * @throws IllegalArgumentException pentru coordonate invalide sau rază negativă.
 */
fun isWithinQuestRadius(
    userLat: Double,
    userLng: Double,
    questLat: Double,
    questLng: Double,
    radiusMeters: Double = DEFAULT_QUEST_RADIUS_METERS,
): Boolean {
    require(radiusMeters >= 0.0) { "Raza trebuie să fie pozitivă: $radiusMeters" }
    return distanceInMeters(userLat, userLng, questLat, questLng) <= radiusMeters
}

/** Ex: 349.6 → „350 m”, 1530.0 → „1.5 km”. */
fun formatDistance(meters: Double): String =
    if (meters < 1_000) "${meters.roundToInt()} m"
    else String.format(Locale.US, "%.1f km", meters / 1_000)
