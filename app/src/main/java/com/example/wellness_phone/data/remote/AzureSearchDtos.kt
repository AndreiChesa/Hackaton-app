package com.example.wellness_phone.data.remote

import kotlinx.serialization.Serializable

/*
 * Răspunsul Azure Maps Search (`search/fuzzy/json`), doar câmpurile folosite.
 * Toate câmpurile sunt opționale: un rezultat incomplet e ignorat la mapare, nu strică tot răspunsul.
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
