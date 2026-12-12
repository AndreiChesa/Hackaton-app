package com.example.wellness_phone.viewmodel

import com.example.wellness_phone.data.model.QuestCatalog
import com.example.wellness_phone.data.model.QuestSource
import com.example.wellness_phone.data.repository.ClujGymsFallback
import com.example.wellness_phone.data.repository.QuestRepository

class FakeQuestRepository(
    var catalog: QuestCatalog = QuestCatalog(ClujGymsFallback.gyms, QuestSource.AZURE_MAPS),
) : QuestRepository {

    var getQuestsFailure: Throwable? = null

    override suspend fun getQuests(): Result<QuestCatalog> {
        getQuestsFailure?.let { return Result.failure(it) }
        return Result.success(catalog)
    }
}
