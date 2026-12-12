package com.example.wellness_phone.viewmodel

import com.example.wellness_phone.data.model.PreferenceItem
import com.example.wellness_phone.data.repository.PreferencesRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flow

class FakePreferencesRepository(
    initial: List<PreferenceItem> = emptyList(),
    private val readFailure: Throwable? = null,
    private val saveFailure: Throwable? = null,
) : PreferencesRepository {

    private val stored = MutableStateFlow(initial)
    val saved: List<PreferenceItem> get() = stored.value
    var saveCount = 0
        private set

    fun emitExternal(items: List<PreferenceItem>) {
        stored.value = items
    }

    override fun observePreferences(): Flow<List<PreferenceItem>> =
        if (readFailure != null) flow { throw readFailure } else stored

    override suspend fun savePreferences(items: List<PreferenceItem>): Result<Unit> {
        saveCount++
        saveFailure?.let { return Result.failure(it) }
        stored.value = items
        return Result.success(Unit)
    }
}
