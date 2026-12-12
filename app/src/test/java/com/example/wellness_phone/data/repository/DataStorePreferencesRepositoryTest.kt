package com.example.wellness_phone.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import com.example.wellness_phone.data.model.DefaultPreferences
import com.example.wellness_phone.data.model.PreferenceItem
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

/** Rulează pe JVM cu un fișier DataStore real într-un folder temporar. */
class DataStorePreferencesRepositoryTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private lateinit var scope: CoroutineScope
    private lateinit var dataStore: DataStore<Preferences>
    private lateinit var repository: DataStorePreferencesRepository

    private val items = listOf(
        PreferenceItem("sport", "Sport", isEnabled = true),
        PreferenceItem("natura", "Natură"),
        PreferenceItem("custom-1", "Înot în Someș", isEnabled = true),
    )

    @Before
    fun setUp() {
        scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
        dataStore = PreferenceDataStoreFactory.create(scope = scope) {
            File(tempFolder.root, "test.preferences_pb")
        }
        repository = DataStorePreferencesRepository(dataStore)
    }

    @After
    fun tearDown() {
        scope.cancel()
    }

    @Test
    fun `nothing saved means onboarding not done`() = runTest {
        assertNull(repository.observePreferences().first())
    }

    @Test
    fun `saved list is read back with names, flags and order`() = runTest {
        val result = repository.savePreferences(items)

        assertTrue(result.isSuccess)
        assertEquals(items, repository.observePreferences().first())
    }

    @Test
    fun `saving again replaces the old list`() = runTest {
        repository.savePreferences(items)

        repository.savePreferences(listOf(PreferenceItem("citit", "Citit", isEnabled = true)))

        assertEquals(listOf(PreferenceItem("citit", "Citit", isEnabled = true)), repository.observePreferences().first())
    }

    @Test
    fun `an intentionally empty list stays empty`() = runTest {
        repository.savePreferences(emptyList())

        assertEquals(emptyList<PreferenceItem>(), repository.observePreferences().first())
    }

    @Test
    fun `onboarding done with the old format (no list) gives the defaults`() = runTest {
        dataStore.edit {
            it[DataStorePreferencesRepository.Keys.ONBOARDING_DONE] = true
            it[DataStorePreferencesRepository.Keys.LEGACY_INTERESTS] = setOf("WALK", "NATURE")
            it[DataStorePreferencesRepository.Keys.LEGACY_FREE_TEXT] = "text vechi"
        }

        assertEquals(DefaultPreferences.items, repository.observePreferences().first())
    }

    @Test
    fun `corrupt JSON gives the defaults instead of crashing`() = runTest {
        dataStore.edit {
            it[DataStorePreferencesRepository.Keys.ONBOARDING_DONE] = true
            it[DataStorePreferencesRepository.Keys.ITEMS] = "{nu e o listă"
        }

        assertEquals(DefaultPreferences.items, repository.observePreferences().first())
    }

    @Test
    fun `saving removes the old format keys`() = runTest {
        dataStore.edit {
            it[DataStorePreferencesRepository.Keys.LEGACY_INTERESTS] = setOf("WALK")
            it[DataStorePreferencesRepository.Keys.LEGACY_FREE_TEXT] = "text vechi"
        }

        repository.savePreferences(items)

        val raw = dataStore.data.first()
        assertNull(raw[DataStorePreferencesRepository.Keys.LEGACY_INTERESTS])
        assertNull(raw[DataStorePreferencesRepository.Keys.LEGACY_FREE_TEXT])
    }

    @Test
    fun `blank names and duplicate ids in the stored list are dropped`() = runTest {
        dataStore.edit {
            it[DataStorePreferencesRepository.Keys.ONBOARDING_DONE] = true
            it[DataStorePreferencesRepository.Keys.ITEMS] =
                """[{"id":"a","name":"Box","isEnabled":true},{"id":"b","name":"  "},{"id":"a","name":"Box copie"}]"""
        }

        assertEquals(listOf(PreferenceItem("a", "Box", isEnabled = true)), repository.observePreferences().first())
    }
}
