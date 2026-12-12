package com.example.wellness_phone.data.model

/**
 * Un quest legat de un loc real de pe hartă: acum, o sală 18 GYM din Cluj-Napoca.
 * Se completează automat după ce utilizatorul stă suficient în raza lui (dwell timer).
 */
data class Quest(
    val id: String,
    val title: String,
    val address: String,
    val latitude: Double,
    val longitude: Double,
    val isCompleted: Boolean = false,
)
