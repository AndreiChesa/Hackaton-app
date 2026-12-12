package com.example.wellness_phone.data.repository

import androidx.room.Room
import com.example.wellness_phone.data.AppDatabase
import com.example.wellness_phone.data.SettingsRepository
import com.example.wellness_phone.data.model.PreferenceItem
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class SettingsPreferencesRepositoryTest {

    private lateinit var db: AppDatabase
    private lateinit var repository: SettingsPreferencesRepository

    @Before
    fun setUp() {
        db = Room.inMemoryDatabaseBuilder(
            RuntimeEnvironment.getApplication(),
            AppDatabase::class.java,
        ).allowMainThreadQueries().build()
        repository = SettingsPreferencesRepository(SettingsRepository(db.settingsDao()))
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun `first launch emits an empty list`() = runTest {
        assertEquals(emptyList<PreferenceItem>(), repository.observePreferences().first())
    }

    @Test
    fun `saved interests persist in Room`() = runTest {
        val items = listOf(
            PreferenceItem("1", "Boxing", isEnabled = true),
            PreferenceItem("2", "Reading", isEnabled = false),
            PreferenceItem("3", "Sports", isEnabled = true),
        )

        assertTrue(repository.savePreferences(items).isSuccess)

        val stored = repository.observePreferences().first()
        assertEquals(listOf("Boxing" to true, "Reading" to false, "Sports" to true), stored.map { it.name to it.isEnabled })
    }

    @Test
    fun `saving an empty list succeeds`() = runTest {
        assertTrue(repository.savePreferences(emptyList()).isSuccess)

        assertEquals(emptyList<PreferenceItem>(), repository.observePreferences().first())
    }

    // Onboarding (#51) owns onboarding_done; editing interests in Profile must not change it.
    @Test
    fun `saving interests leaves onboarding_done untouched`() = runTest {
        repository.savePreferences(listOf(PreferenceItem("1", "Boxing", isEnabled = true)))

        assertFalse(SettingsRepository(db.settingsDao()).observeSettings().first().onboardingDone)
    }

    @Test
    fun `saving after the database is closed returns a failure`() = runTest {
        db.close()

        assertTrue(repository.savePreferences(listOf(PreferenceItem("1", "Boxing"))).isFailure)
    }

    @Test
    fun `saving removes deleted interests and updates enabled state`() = runTest {
        repository.savePreferences(
            listOf(
                PreferenceItem("1", "Sports", isEnabled = true),
                PreferenceItem("2", "Nature", isEnabled = false),
            ),
        )

        repository.savePreferences(listOf(PreferenceItem("3", "Yoga", isEnabled = true)))

        val stored = repository.observePreferences().first()
        assertEquals(listOf("Yoga" to true), stored.map { it.name to it.isEnabled })
    }
}
