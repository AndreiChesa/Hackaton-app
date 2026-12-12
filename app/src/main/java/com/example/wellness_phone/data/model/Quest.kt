package com.example.wellness_phone.data.model

data class Quest(
    val id: String,
    val title: String,
    val address: String,
    val latitude: Double,
    val longitude: Double,
    val isCompleted: Boolean = false,
    val category: PlaceCategory = PlaceCategory.GENERIC,
)
