package com.example.wellness_phone.data.repository

import com.example.wellness_phone.data.TaskCompletionDao
import com.example.wellness_phone.data.TaskCompletionEntity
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
import java.time.Clock

/** Search parameters for 18 GYM locations around Cluj-Napoca (15 km radius). */
object GymSearch {
    const val QUERY = "18 gym"
    val CENTER = GeoPoint(46.7712, 23.6236)
    const val RADIUS_METERS = 15_000
    const val LIMIT = 20
    const val COUNTRY_SET = "RO"
}

/**
 * Loads 18 GYM pins from Azure Maps (falling back to [fallbackGyms]) and persists completions
 * in Room's `task_completions` table so they survive restarts.
 */
class GymQuestRepository(
    private val searchClient: AzureMapsSearchClient,
    private val completionDao: TaskCompletionDao,
    private val clock: Clock,
    private val fallbackGyms: List<Quest> = ClujGymsFallback.gyms,
) : QuestRepository {

    private val mutex = Mutex()
    private var quests: List<Quest> = emptyList()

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

        val completedIds = completionDao.getCompletedTaskIds().toSet()
        return mutex.withLock {
            quests = catalog.quests.map { it.copy(isCompleted = it.id in completedIds) }
            Result.success(catalog.copy(quests = quests))
        }
    }

    override suspend fun completeQuest(questId: String, verification: String): Result<Quest> = mutex.withLock {
        val quest = quests.firstOrNull { it.id == questId }
            ?: return@withLock Result.failure(NoSuchElementException("Unknown quest: $questId"))

        if (!quest.isCompleted) {
            completionDao.insert(
                TaskCompletionEntity(
                    taskId = questId,
                    completedAtMillis = clock.millis(),
                    verification = verification,
                ),
            )
        }
        val completed = quest.copy(isCompleted = true)
        quests = quests.map { if (it.id == questId) completed else it }
        Result.success(completed)
    }

    private fun fallback(reason: FallbackReason) =
        QuestCatalog(fallbackGyms, QuestSource.LOCAL_FALLBACK, reason)
}
