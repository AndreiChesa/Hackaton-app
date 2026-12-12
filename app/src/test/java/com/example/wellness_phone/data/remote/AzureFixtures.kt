package com.example.wellness_phone.data.remote

import kotlinx.serialization.json.Json

/**
 * Real Azure Maps Search response for "18 gym" around Cluj, trimmed to the fields we use:
 * 7 18 Gym locations plus 2 results that are not 18 GYM (Club Kangoo Jumps, Playtopia Cluj).
 */
object AzureFixtures {
    val searchJson: String by lazy {
        checkNotNull(javaClass.classLoader?.getResource("azure/search_18gym.json")) { "Lipsește fixture-ul" }.readText()
    }

    val searchResults: List<SearchResultDto> by lazy {
        Json { ignoreUnknownKeys = true }.decodeFromString<SearchResponseDto>(searchJson).results
    }

    const val GYM_COUNT = 7
    const val KANGOO_ID = "fX-kDyQTF5U-vt1_UXQrkA"
    const val PLAYTOPIA_ID = "HNnX7yCpoLT2PlECR9GDNA"
}
