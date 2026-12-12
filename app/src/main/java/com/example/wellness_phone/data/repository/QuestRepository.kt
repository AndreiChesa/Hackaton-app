package com.example.wellness_phone.data.repository

import com.example.wellness_phone.data.model.QuestCatalog

/** Read-only source of map place pins (e.g. gyms from Azure Maps with local fallback). */
interface QuestRepository {
    suspend fun getQuests(): Result<QuestCatalog>
}
