package com.example.wellness_phone.data.repository

import com.example.wellness_phone.data.TaskCompletionEntity
import com.example.wellness_phone.data.model.Quest
import com.example.wellness_phone.data.model.QuestCatalog

/** Source of place quests and their persisted completion state. */
interface QuestRepository {
    suspend fun getQuests(): Result<QuestCatalog>

    suspend fun completeQuest(
        questId: String,
        verification: String = TaskCompletionEntity.VERIFICATION_IM_HERE,
    ): Result<Quest>
}
