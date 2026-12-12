package com.example.wellness_phone.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

// A single row. installId is the anonymous id from issue #1, made once and never changed.
// windDownTime is "HH:mm"; it and the budget stay null until onboarding sets them.
@Entity(tableName = "settings")
data class SettingsEntity(
    @PrimaryKey val id: Int = SINGLE_ROW_ID,
    @ColumnInfo(name = "install_id") val installId: String,
    @ColumnInfo(name = "onboarding_done") val onboardingDone: Boolean = false,
    @ColumnInfo(name = "wind_down_time") val windDownTime: String? = null,
    @ColumnInfo(name = "daily_budget_minutes") val dailyBudgetMinutes: Int? = null,
    @ColumnInfo(name = "best_streak_weeks") val bestStreakWeeks: Int = 0,
    // Opt-in: the heads-up stays off until the user turns it on (#1, #8).
    @ColumnInfo(name = "heads_up_enabled") val headsUpEnabled: Boolean = false,
    @ColumnInfo(name = "nudges_enabled") val nudgesEnabled: Boolean = true,
    @ColumnInfo(name = "wind_down_enabled") val windDownEnabled: Boolean = true,
    @ColumnInfo(name = "risky_grayscale_enabled") val riskyGrayscaleEnabled: Boolean = true,
    @ColumnInfo(name = "budget_enabled") val budgetEnabled: Boolean = true,
    @ColumnInfo(name = "streak_enabled") val streakEnabled: Boolean = true,
    // Places on the map, and offered on the pause screen when there are no tasks (#38).
    @ColumnInfo(name = "places_enabled") val placesEnabled: Boolean = true,
) {
    companion object {
        const val SINGLE_ROW_ID = 1
    }
}
