package com.example.wellness_phone.data.repository

import com.example.wellness_phone.data.model.PreferenceItem
import kotlinx.coroutines.flow.Flow

/** Local store for the user's interests, edited in Profile. Onboarding (#51) owns `settings.onboarding_done`. */
interface PreferencesRepository {

    fun observePreferences(): Flow<List<PreferenceItem>>

    /** Replaces the saved list with [items], even when it is empty. */
    suspend fun savePreferences(items: List<PreferenceItem>): Result<Unit>
}
