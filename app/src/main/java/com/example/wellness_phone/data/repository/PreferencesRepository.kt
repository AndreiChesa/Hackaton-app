package com.example.wellness_phone.data.repository

import com.example.wellness_phone.data.model.PreferenceItem
import kotlinx.coroutines.flow.Flow

/**
 * Preferințele utilizatorului: o listă dinamică de [PreferenceItem].
 *
 * Acum sunt salvate local ([DataStorePreferencesRepository]). Pentru backend-ul FastAPI se poate
 * adăuga o implementare care trimite preferințele și la server (ex: pentru recomandări de quest-uri),
 * fără schimbări în ViewModel-uri sau UI.
 */
interface PreferencesRepository {

    /** Lista salvată, sau `null` dacă utilizatorul n-a trecut încă prin onboarding. */
    fun observePreferences(): Flow<List<PreferenceItem>?>

    /** Salvează lista (chiar și goală) și marchează onboarding-ul ca terminat. */
    suspend fun savePreferences(items: List<PreferenceItem>): Result<Unit>
}
