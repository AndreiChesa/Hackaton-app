package com.example.wellness_phone.data.model

/**
 * Kinds of places the Map offers next to the user's own tasks (#38).
 * The ids are Azure Maps POI category ids, checked against the live category tree on 12 Dec 2026.
 * Azure has no board-game café or climbing-gym category, so those fall under cafés and sport.
 */
enum class PlaceCategory(val searchQuery: String, val azureCategoryIds: List<Int>) {
    CAFE("cafe", listOf(9376002, 9376006)), // Café, Coffee Shop
    PARK("park", listOf(9362008)), // Park
    LIBRARY("library", listOf(9913)), // Library
    MUSEUM("museum", listOf(7317)), // Museum
    CINEMA("cinema", listOf(7342)), // Movie Theater
    SPORT("gym", listOf(7320002, 7320004, 7320005)), // Fitness Club & Center, Sports Center, Thematic Sport Center
}
