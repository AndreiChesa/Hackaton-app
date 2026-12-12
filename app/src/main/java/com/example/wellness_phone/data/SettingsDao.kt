package com.example.wellness_phone.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface SettingsDao {
    @Query("SELECT * FROM settings WHERE id = ${SettingsEntity.SINGLE_ROW_ID}")
    fun observeSettings(): Flow<SettingsEntity?>

    @Query("SELECT * FROM settings WHERE id = ${SettingsEntity.SINGLE_ROW_ID}")
    suspend fun settings(): SettingsEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertSettingsIfMissing(settings: SettingsEntity)

    @Update
    suspend fun saveSettings(settings: SettingsEntity)

    // newInstallId is only used when the row does not exist yet.
    @Transaction
    suspend fun settingsOrCreate(newInstallId: String): SettingsEntity {
        insertSettingsIfMissing(SettingsEntity(installId = newInstallId))
        return checkNotNull(settings())
    }

    // The install id never changes and the best streak never goes down (issue #1), whatever the change does.
    @Transaction
    suspend fun updateSettings(newInstallId: String, change: (SettingsEntity) -> SettingsEntity) {
        val current = settingsOrCreate(newInstallId)
        val changed = change(current)
        saveSettings(
            changed.copy(
                id = SettingsEntity.SINGLE_ROW_ID,
                installId = current.installId,
                bestStreakWeeks = maxOf(current.bestStreakWeeks, changed.bestStreakWeeks),
            ),
        )
    }

    @Query("UPDATE settings SET best_streak_weeks = MAX(best_streak_weeks, :weeks) WHERE id = ${SettingsEntity.SINGLE_ROW_ID}")
    suspend fun raiseBestStreakWeeks(weeks: Int)

    @Query("UPDATE settings SET daily_budget_minutes = :minutes WHERE id = ${SettingsEntity.SINGLE_ROW_ID}")
    suspend fun setDailyBudgetMinutes(minutes: Int)

    @Query("SELECT * FROM tagged_apps ORDER BY label")
    fun observeTaggedApps(): Flow<List<TaggedAppEntity>>

    @Insert
    suspend fun insertTaggedApps(apps: List<TaggedAppEntity>)

    @Query("DELETE FROM tagged_apps")
    suspend fun deleteTaggedApps()

    @Transaction
    suspend fun replaceTaggedApps(apps: List<TaggedAppEntity>) {
        deleteTaggedApps()
        insertTaggedApps(apps)
    }

    @Query("SELECT * FROM interests ORDER BY name")
    fun observeInterests(): Flow<List<InterestEntity>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertInterestIfMissing(interest: InterestEntity)

    @Query("SELECT id FROM interests WHERE name = :name")
    suspend fun interestId(name: String): Long?

    @Transaction
    suspend fun addInterest(name: String): Long {
        insertInterestIfMissing(InterestEntity(name = name))
        return checkNotNull(interestId(name))
    }

    @Query("UPDATE interests SET enabled = :enabled WHERE id = :id")
    suspend fun setInterestEnabled(id: Long, enabled: Boolean)

    @Insert
    suspend fun insertBudgetChange(change: BudgetChangeEntity): Long

    @Query("SELECT * FROM budget_changes WHERE id = :id")
    suspend fun budgetChange(id: Long): BudgetChangeEntity?

    // Only a PROPOSED change can be decided; returns 0 when it was already decided.
    @Query("UPDATE budget_changes SET status = :status, decided_at_millis = :decidedAtMillis WHERE id = :id AND status = 'PROPOSED'")
    suspend fun decideBudgetChange(id: Long, status: BudgetChangeStatus, decidedAtMillis: Long): Int

    @Transaction
    suspend fun acceptBudgetChange(id: Long, decidedAtMillis: Long) {
        val change = budgetChange(id) ?: return
        if (decideBudgetChange(id, BudgetChangeStatus.ACCEPTED, decidedAtMillis) == 0) return
        setDailyBudgetMinutes(change.proposedMinutes)
    }

    @Query("SELECT * FROM budget_changes ORDER BY proposed_at_millis DESC, id DESC LIMIT 1")
    fun observeLatestBudgetChange(): Flow<BudgetChangeEntity?>

    @Query("SELECT * FROM budget_changes WHERE status = 'PROPOSED' ORDER BY proposed_at_millis DESC, id DESC LIMIT 1")
    fun observePendingBudgetChange(): Flow<BudgetChangeEntity?>
}
