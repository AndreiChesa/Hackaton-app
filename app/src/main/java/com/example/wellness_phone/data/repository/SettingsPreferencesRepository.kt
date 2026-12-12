package com.example.wellness_phone.data.repository

import com.example.wellness_phone.data.SettingsRepository
import com.example.wellness_phone.data.model.PreferenceItem
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first

/** Adapts #45's [SettingsRepository] (`interests` table + `settings.onboarding_done`) to [PreferencesRepository]. */
class SettingsPreferencesRepository(
    private val settingsRepository: SettingsRepository,
) : PreferencesRepository {

    override fun observePreferences(): Flow<List<PreferenceItem>?> =
        combine(
            settingsRepository.observeSettings(),
            settingsRepository.observeInterests(),
        ) { settings, interests ->
            if (!settings.onboardingDone) null
            else interests.map { PreferenceItem(id = it.id.toString(), name = it.name, isEnabled = it.enabled) }
        }

    override suspend fun savePreferences(items: List<PreferenceItem>): Result<Unit> =
        try {
            val existing = settingsRepository.observeInterests().first()
            val desiredNames = items.map { it.name }.toSet()

            for (entity in existing) {
                if (entity.name !in desiredNames) {
                    settingsRepository.deleteInterest(entity.id)
                }
            }
            for (item in items) {
                val id = settingsRepository.addInterest(item.name)
                settingsRepository.setInterestEnabled(id, item.isEnabled)
            }
            settingsRepository.updateSettings { it.copy(onboardingDone = true) }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
}
