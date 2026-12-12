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

    // A plain read once the row exists: the nudge detector calls this every few seconds.
    suspend fun settingsOrCreate(newInstallId: () -> String): SettingsEntity =
        settings() ?: createSettings(newInstallId())

    // Insert-or-ignore, so if two callers race the first install id wins and both read it back.
    @Transaction
    suspend fun createSettings(newInstallId: String): SettingsEntity {
        insertSettingsIfMissing(SettingsEntity(installId = newInstallId))
        return checkNotNull(settings())
    }

    // The install id never changes and the best streak never goes down (issue #1), whatever the change does.
    @Transaction
    suspend fun updateSettings(newInstallId: () -> String, change: (SettingsEntity) -> SettingsEntity) {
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

    @Query("DELETE FROM interests WHERE id = :id")
    suspend fun deleteInterest(id: Long)

    // Returns -1 if the name is already there.
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertInterest(interest: InterestEntity): Long

    @Query("DELETE FROM interests WHERE id IN (:ids)")
    suspend fun deleteInterests(ids: List<Long>)
}
