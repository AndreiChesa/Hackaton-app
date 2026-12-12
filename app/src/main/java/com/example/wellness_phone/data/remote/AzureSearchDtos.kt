package com.example.wellness_phone.data.remote

import kotlinx.serialization.Serializable

/*
 * Azure Maps Search response (`search/fuzzy/json`), only the fields we use.
 * Every field is optional: an incomplete result is skipped when mapping instead of failing the whole response.
 */

@Serializable
data class SearchResponseDto(
    val results: List<SearchResultDto> = emptyList(),
)

@Serializable
data class SearchResultDto(
    val type: String? = null,
    val id: String? = null,
    val dist: Double? = null,
    val poi: PoiDto? = null,
    val address: AddressDto? = null,
    val position: PositionDto? = null,
)

@Serializable
data class PoiDto(
    val name: String? = null,
)

@Serializable
data class AddressDto(
    val streetName: String? = null,
    val streetNumber: String? = null,
    val municipality: String? = null,
    val freeformAddress: String? = null,
)

@Serializable
data class PositionDto(
    val lat: Double? = null,
    val lon: Double? = null,
)
