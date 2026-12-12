package com.example.wellness_phone.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.wellness_phone.data.model.DefaultPreferences
import com.example.wellness_phone.data.model.PreferenceItem
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import java.io.IOException

/** Un singur DataStore per proces pentru preferințe (cerință DataStore). */
val Context.userPreferencesDataStore: DataStore<Preferences> by preferencesDataStore(name = "user_preferences")

/** Salvează lista de [PreferenceItem] local, ca JSON, cu Jetpack DataStore. */
class DataStorePreferencesRepository(
    private val dataStore: DataStore<Preferences>,
) : PreferencesRepository {

    override fun observePreferences(): Flow<List<PreferenceItem>?> = dataStore.data
        // Un fișier corupt sau ilizibil nu trebuie să blocheze aplicația: pornim ca la prima rulare.
        .catch { error -> if (error is IOException) emit(emptyPreferences()) else throw error }
        .map { prefs ->
            if (prefs[Keys.ONBOARDING_DONE] != true) null else decodeItems(prefs[Keys.ITEMS])
        }

    override suspend fun savePreferences(items: List<PreferenceItem>): Result<Unit> =
        try {
            dataStore.edit { prefs ->
                prefs[Keys.ONBOARDING_DONE] = true
                prefs[Keys.ITEMS] = json.encodeToString(items)
                // Formatul vechi (chip-uri fixe + text liber) nu mai e folosit.
                prefs.remove(Keys.LEGACY_INTERESTS)
                prefs.remove(Keys.LEGACY_FREE_TEXT)
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }

    /**
     * Lipsă (onboarding făcut cu o versiune veche) sau JSON corupt → lista implicită.
     * O listă goală salvată intenționat rămâne goală.
     */
    private fun decodeItems(encoded: String?): List<PreferenceItem> {
        if (encoded == null) return DefaultPreferences.items
        return try {
            json.decodeFromString<List<PreferenceItem>>(encoded)
                .filter { it.id.isNotBlank() && it.name.isNotBlank() }
                .distinctBy { it.id }
        } catch (e: SerializationException) {
            DefaultPreferences.items
        } catch (e: IllegalArgumentException) {
            DefaultPreferences.items
        }
    }

    internal object Keys {
        val ONBOARDING_DONE = booleanPreferencesKey("onboarding_done")
        val ITEMS = stringPreferencesKey("preference_items")
        val LEGACY_INTERESTS = stringSetPreferencesKey("interests")
        val LEGACY_FREE_TEXT = stringPreferencesKey("free_text")
    }

    private companion object {
        val json = Json { ignoreUnknownKeys = true }
    }
}
