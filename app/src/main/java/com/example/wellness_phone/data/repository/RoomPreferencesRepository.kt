package com.example.wellness_phone.data.repository

import com.example.wellness_phone.data.InterestDao
import com.example.wellness_phone.data.InterestEntity
import com.example.wellness_phone.data.model.PreferenceItem
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

/** Persists the user's interests in the Room `interests` table. */
class RoomPreferencesRepository(
    private val interestDao: InterestDao,
) : PreferencesRepository {

    override fun observePreferences(): Flow<List<PreferenceItem>?> =
        combine(
            interestDao.observeOnboardingCompleted(),
            interestDao.observeInterests(),
        ) { completed, entities ->
            if (completed != true) null
            else entities.map { PreferenceItem(id = it.id, name = it.name, isEnabled = it.enabled) }
        }

    override suspend fun savePreferences(items: List<PreferenceItem>): Result<Unit> =
        try {
            val entities = items.mapIndexed { index, item ->
                InterestEntity(
                    id = item.id,
                    name = item.name,
                    enabled = item.isEnabled,
                    sortOrder = index,
                )
            }
            interestDao.saveInterestsAndCompleteOnboarding(entities)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
}
