package com.example.wellness_phone.data.repository

import com.example.wellness_phone.data.model.FallbackReason
import com.example.wellness_phone.data.model.GeoPoint
import com.example.wellness_phone.data.model.Quest
import com.example.wellness_phone.data.model.QuestCatalog
import com.example.wellness_phone.data.model.QuestSource
import com.example.wellness_phone.data.remote.AzureMapsSearchClient
import com.example.wellness_phone.data.remote.MissingApiKeyException
import com.example.wellness_phone.data.remote.toGymQuests

/** Search parameters for 18 GYM locations around Cluj-Napoca (15 km radius). */
object GymSearch {
    const val QUERY = "18 gym"
    val CENTER = GeoPoint(46.7712, 23.6236)
    const val RADIUS_METERS = 15_000
    const val LIMIT = 20
    const val COUNTRY_SET = "RO"
}

/** Loads 18 GYM map pins from Azure Maps, falling back to [fallbackGyms] when offline. [otherPlaces] are always added. */
class GymQuestRepository(
    private val searchClient: AzureMapsSearchClient,
    private val fallbackGyms: List<Quest> = ClujGymsFallback.gyms,
    private val otherPlaces: List<Quest> = builtInPlaces(),
) : QuestRepository {

    override suspend fun getQuests(): Result<QuestCatalog> {
        val catalog = searchClient
            .searchFuzzy(GymSearch.QUERY, GymSearch.CENTER, GymSearch.RADIUS_METERS, GymSearch.LIMIT, GymSearch.COUNTRY_SET)
            .fold(
                onSuccess = { results ->
                    val gyms = results.toGymQuests()
                    if (gyms.isEmpty()) fallback(FallbackReason.NO_RESULTS) else QuestCatalog(gyms, QuestSource.AZURE_MAPS)
                },
                onFailure = { error ->
                    fallback(if (error is MissingApiKeyException) FallbackReason.MISSING_API_KEY else FallbackReason.REQUEST_FAILED)
                },
            )
        return Result.success(catalog.copy(quests = catalog.quests + otherPlaces))
    }

    private fun fallback(reason: FallbackReason) =
        QuestCatalog(fallbackGyms, QuestSource.LOCAL_FALLBACK, reason)
}
