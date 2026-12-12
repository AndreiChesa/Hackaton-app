package com.example.wellness_phone.data.model

/** A map pin: one of the user's tasks, or a place from the map search ([category] is null for tasks). */
data class Quest(
    val id: String,
    val title: String,
    val address: String,
    val latitude: Double,
    val longitude: Double,
    val isCompleted: Boolean = false,
    val category: PlaceCategory? = null,
)
