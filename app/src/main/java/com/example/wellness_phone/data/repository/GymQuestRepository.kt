package com.example.wellness_phone.data.repository

import com.example.wellness_phone.data.model.FallbackReason
import com.example.wellness_phone.data.model.GeoPoint
import com.example.wellness_phone.data.model.Quest
import com.example.wellness_phone.data.model.QuestCatalog
import com.example.wellness_phone.data.model.QuestSource
import com.example.wellness_phone.data.remote.AzureMapsSearchClient
import com.example.wellness_phone.data.remote.MissingApiKeyException
import com.example.wellness_phone.data.remote.toGymQuests
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** Parametrii căutării 18 GYM în Azure Maps: în jurul Clujului, pe o rază de 15 km. */
object GymSearch {
    const val QUERY = "18 gym"
    val CENTER = GeoPoint(46.7712, 23.6236)
    const val RADIUS_METERS = 15_000
    const val LIMIT = 20
    const val COUNTRY_SET = "RO"
}

/**
 * Sălile 18 GYM din Cluj, ca quest-uri.
 *
 * Le caută în Azure Maps; dacă cererea eșuează sau nu găsește nicio sală 18 GYM, folosește
 * [fallbackGyms]. Quest-urile completate sunt ținute în memorie și rămân completate la reîncărcare.
 */
class GymQuestRepository(
    private val searchClient: AzureMapsSearchClient,
    private val fallbackGyms: List<Quest> = ClujGymsFallback.gyms,
) : QuestRepository {

    private val mutex = Mutex()
    private var quests: List<Quest> = emptyList()
    private val completedIds = mutableSetOf<String>()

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

        return mutex.withLock {
            quests = catalog.quests.map { it.copy(isCompleted = it.id in completedIds) }
            Result.success(catalog.copy(quests = quests))
        }
    }

    override suspend fun completeQuest(questId: String): Result<Quest> = mutex.withLock {
        val quest = quests.firstOrNull { it.id == questId }
            ?: return@withLock Result.failure(NoSuchElementException("Quest inexistent: $questId"))

        completedIds += questId
        val completed = quest.copy(isCompleted = true)
        quests = quests.map { if (it.id == questId) completed else it }
        Result.success(completed)
    }

    private fun fallback(reason: FallbackReason) =
        QuestCatalog(fallbackGyms, QuestSource.LOCAL_FALLBACK, reason)
}
