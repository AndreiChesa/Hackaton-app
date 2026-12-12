package com.example.wellness_phone.viewmodel

import com.example.wellness_phone.data.model.Quest
import com.example.wellness_phone.data.model.QuestCatalog
import com.example.wellness_phone.data.model.QuestSource
import com.example.wellness_phone.data.repository.ClujGymsFallback
import com.example.wellness_phone.data.repository.QuestRepository

class FakeQuestRepository(
    var catalog: QuestCatalog = QuestCatalog(ClujGymsFallback.gyms, QuestSource.AZURE_MAPS),
) : QuestRepository {

    var getQuestsFailure: Throwable? = null
    var completeFailure: Throwable? = null
    val completedIds = mutableListOf<String>()
    val completedVerifications = mutableMapOf<String, String>()

    override suspend fun getQuests(): Result<QuestCatalog> {
        getQuestsFailure?.let { return Result.failure(it) }
        return Result.success(catalog.copy(quests = catalog.quests.map { it.copy(isCompleted = it.id in completedIds) }))
    }

    override suspend fun completeQuest(questId: String, verification: String): Result<Quest> {
        completeFailure?.let { return Result.failure(it) }
        val quest = catalog.quests.firstOrNull { it.id == questId }
            ?: return Result.failure(NoSuchElementException(questId))
        completedIds += questId
        completedVerifications[questId] = verification
        return Result.success(quest.copy(isCompleted = true))
    }
}
