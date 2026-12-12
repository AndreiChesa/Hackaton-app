package com.example.wellness_phone.data.repository

import com.example.wellness_phone.data.model.PreferenceItem
import kotlinx.coroutines.flow.Flow

/** Local store for the user's interests (onboarding and Profile). */
interface PreferencesRepository {

    /** Saved interests, or `null` if the user has not completed onboarding yet. */
    fun observePreferences(): Flow<List<PreferenceItem>?>

    /** Saves the list (even if empty) and marks onboarding as completed. */
    suspend fun savePreferences(items: List<PreferenceItem>): Result<Unit>
}
