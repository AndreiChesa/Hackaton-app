package com.example.wellness_phone.data.repository

import com.example.wellness_phone.data.model.Quest
import com.example.wellness_phone.data.model.QuestCatalog

/**
 * Sursa de quest-uri pentru aplicație.
 *
 * Acum e implementată de [GymQuestRepository] (săli 18 GYM din Azure Maps, cu fallback local).
 * Când backend-ul FastAPI e gata, se adaugă o implementare nouă și se schimbă doar wiring-ul din
 * `MapViewModel.Factory`. ViewModel-ul și UI-ul rămân neschimbate.
 *
 * Erorile (rețea, ID inexistent) se întorc ca [Result.failure], nu ca excepții aruncate.
 */
interface QuestRepository {
    suspend fun getQuests(): Result<QuestCatalog>

    /** Marchează quest-ul ca rezolvat și întoarce versiunea actualizată. */
    suspend fun completeQuest(questId: String): Result<Quest>
}
