package com.example.wellness_phone.data.repository

import androidx.room.Room
import com.example.wellness_phone.data.AppDatabase
import com.example.wellness_phone.data.model.PreferenceItem
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class RoomPreferencesRepositoryTest {

    private lateinit var db: AppDatabase
    private lateinit var repository: RoomPreferencesRepository

    @Before
    fun setUp() {
        db = Room.inMemoryDatabaseBuilder(
            RuntimeEnvironment.getApplication(),
            AppDatabase::class.java,
        ).allowMainThreadQueries().build()
        repository = RoomPreferencesRepository(db.interestDao())
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun `first launch emits null before onboarding is saved`() = runTest {
        assertNull(repository.observePreferences().first())
    }

    @Test
    fun `saved interests preserve order and enabled state`() = runTest {
        val items = listOf(
            PreferenceItem("sport", "Sports", isEnabled = true),
            PreferenceItem("custom-1", "Boxing", isEnabled = true),
            PreferenceItem("reading", "Reading", isEnabled = false),
        )

        assertTrue(repository.savePreferences(items).isSuccess)

        assertEquals(items, repository.observePreferences().first())
    }

    @Test
    fun `saving an empty list still marks onboarding completed`() = runTest {
        assertTrue(repository.savePreferences(emptyList()).isSuccess)

        assertEquals(emptyList<PreferenceItem>(), repository.observePreferences().first())
    }

    @Test
    fun `saving replaces previously stored interests`() = runTest {
        repository.savePreferences(
            listOf(
                PreferenceItem("sport", "Sports", isEnabled = true),
                PreferenceItem("nature", "Nature", isEnabled = false),
            ),
        )

        val updated = listOf(PreferenceItem("custom-yoga", "Yoga", isEnabled = true))
        repository.savePreferences(updated)

        assertEquals(updated, repository.observePreferences().first())
    }
}
