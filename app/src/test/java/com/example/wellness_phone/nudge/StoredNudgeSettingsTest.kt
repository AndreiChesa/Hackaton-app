package com.example.wellness_phone.nudge

import com.example.wellness_phone.data.AppDatabase
import com.example.wellness_phone.data.SettingsRepository
import com.example.wellness_phone.data.TaggedAppEntity
import com.example.wellness_phone.data.inMemoryDatabase
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.Duration
import java.time.LocalTime

@RunWith(RobolectricTestRunner::class)
class StoredNudgeSettingsTest {

    private lateinit var database: AppDatabase
    private lateinit var repository: SettingsRepository
    private lateinit var source: StoredNudgeSettings

    @Before
    fun setUp() {
        database = inMemoryDatabase()
        repository = SettingsRepository(database.settingsDao()) { "install-1" }
        source = StoredNudgeSettings(repository)
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun emptySettingsFallBackToDefaults() = runBlocking {
        assertEquals(DefaultNudgeSettings.current(), source.current())
    }

    @Test
    fun storedValuesReplaceDefaults() = runBlocking {
        repository.setTaggedApps(listOf(TaggedAppEntity("app.a", "A")))
        repository.updateSettings {
            it.copy(windDownTime = "23:15", dailyBudgetMinutes = 45, nudgesEnabled = false)
        }

        val expected = NudgeSettings(
            enabled = false,
            taggedApps = setOf("app.a"),
            windDown = LocalTime.of(23, 15),
            dailyBudget = Duration.ofMinutes(45),
        )
        assertEquals(expected, source.current())
    }

    @Test
    fun malformedWindDownTimeFallsBackToTheDefault() = runBlocking {
        repository.updateSettings { it.copy(windDownTime = "not a time") }

        assertEquals(DefaultNudgeSettings.current().windDown, source.current().windDown)
    }
}
