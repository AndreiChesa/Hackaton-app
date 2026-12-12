package com.example.wellness_phone.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flow
import java.time.Clock
import java.util.UUID

class SettingsRepository(
    private val dao: SettingsDao,
    private val clock: Clock,
    private val newInstallId: () -> String = { UUID.randomUUID().toString() },
) {

    // Creates the row first, so every emission carries the one persisted install id.
    fun observeSettings(): Flow<SettingsEntity> = flow {
        settings()
        emitAll(dao.observeSettings().filterNotNull())
    }

    suspend fun settings(): SettingsEntity = dao.settingsOrCreate(newInstallId())

    // Example: updateSettings { it.copy(windDownEnabled = false) }
    suspend fun updateSettings(change: (SettingsEntity) -> SettingsEntity) = dao.updateSettings(newInstallId(), change)

    // Only ever raises the best streak (issue #1); a lower value is ignored.
    suspend fun raiseBestStreakWeeks(weeks: Int) {
        settings()
        dao.raiseBestStreakWeeks(weeks)
    }

    fun observeTaggedApps(): Flow<List<TaggedAppEntity>> = dao.observeTaggedApps()

    suspend fun setTaggedApps(apps: List<TaggedAppEntity>) = dao.replaceTaggedApps(apps)

    fun observeInterests(): Flow<List<InterestEntity>> = dao.observeInterests()

    // Returns the id of the interest, the existing one if the name is already there.
    suspend fun addInterest(name: String): Long = dao.addInterest(name)

    suspend fun setInterestEnabled(id: Long, enabled: Boolean) = dao.setInterestEnabled(id, enabled)

    // Only records the proposal; the budget changes when the user accepts it.
    suspend fun proposeBudgetChange(proposedMinutes: Int): Long {
        val previousMinutes = settings().dailyBudgetMinutes
        return dao.insertBudgetChange(
            BudgetChangeEntity(
                previousMinutes = previousMinutes,
                proposedMinutes = proposedMinutes,
                proposedAtMillis = clock.millis(),
            ),
        )
    }

    suspend fun acceptBudgetChange(id: Long) {
        settings()
        dao.acceptBudgetChange(id, clock.millis())
    }

    suspend fun declineBudgetChange(id: Long) {
        dao.decideBudgetChange(id, BudgetChangeStatus.DECLINED, clock.millis())
    }

    fun observeLatestBudgetChange(): Flow<BudgetChangeEntity?> = dao.observeLatestBudgetChange()

    fun observePendingBudgetChange(): Flow<BudgetChangeEntity?> = dao.observePendingBudgetChange()
}
