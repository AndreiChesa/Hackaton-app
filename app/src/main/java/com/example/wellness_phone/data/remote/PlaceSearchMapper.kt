package com.example.wellness_phone.data.remote

import com.example.wellness_phone.data.model.PlaceCategory
import com.example.wellness_phone.data.model.Quest
import com.example.wellness_phone.util.isValidCoordinate

/** Maps Azure POI category results to place pins. Results without a name, id or valid coordinates are skipped. */
fun List<SearchResultDto>.toPlaces(category: PlaceCategory): List<Quest> =
    mapNotNull { it.toPlace(category) }.distinctBy { it.id }

internal fun SearchResultDto.toPlace(category: PlaceCategory): Quest? {
    val name = poi?.name?.trim()?.takeIf { it.isNotEmpty() } ?: return null
    val placeId = id?.takeIf { it.isNotBlank() } ?: return null
    val lat = position?.lat ?: return null
    val lon = position.lon ?: return null
    if (!isValidCoordinate(lat, lon)) return null

    return Quest(
        id = placeId,
        title = name,
        address = formatGymAddress(address),
        latitude = lat,
        longitude = lon,
        category = category,
    )
}
