package com.example.wellness_phone.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface InterestDao {
    @Query("SELECT * FROM interests ORDER BY sortOrder ASC")
    fun observeInterests(): Flow<List<InterestEntity>>

    @Query("SELECT completed FROM onboarding_state WHERE id = ${OnboardingStateEntity.SINGLETON_ID}")
    fun observeOnboardingCompleted(): Flow<Boolean?>

    @Query("DELETE FROM interests")
    suspend fun clearInterests()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertInterests(items: List<InterestEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertOnboardingState(state: OnboardingStateEntity)

    @Transaction
    suspend fun saveInterestsAndCompleteOnboarding(items: List<InterestEntity>) {
        clearInterests()
        if (items.isNotEmpty()) {
            insertInterests(items)
        }
        upsertOnboardingState(OnboardingStateEntity(completed = true))
    }
}
