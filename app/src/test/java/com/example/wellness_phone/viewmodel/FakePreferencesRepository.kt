package com.example.wellness_phone.viewmodel

import com.example.wellness_phone.data.model.PreferenceItem
import com.example.wellness_phone.data.repository.PreferencesRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

/** PreferencesRepository în memorie, pentru teste. */
class FakePreferencesRepository(initial: List<PreferenceItem>? = null) : PreferencesRepository {

    private val stored = MutableStateFlow(initial)
    val saved: List<PreferenceItem>? get() = stored.value
    var saveCount = 0
        private set

    override fun observePreferences(): Flow<List<PreferenceItem>?> = stored

    override suspend fun savePreferences(items: List<PreferenceItem>): Result<Unit> {
        saveCount++
        stored.value = items
        return Result.success(Unit)
    }
}
