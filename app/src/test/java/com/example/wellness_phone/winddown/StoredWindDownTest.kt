package com.example.wellness_phone.winddown

import com.example.wellness_phone.data.AppDatabase
import com.example.wellness_phone.data.LearnedRiskyWindows
import com.example.wellness_phone.data.SettingsRepository
import com.example.wellness_phone.data.TaggedAppEntity
import com.example.wellness_phone.data.UsageRepository
import com.example.wellness_phone.data.inMemoryDatabase
import com.example.wellness_phone.detection.APP_A
import com.example.wellness_phone.detection.APP_B
import com.example.wellness_phone.detection.ZONE
import com.example.wellness_phone.detection.at
import com.example.wellness_phone.nudge.DefaultNudgeSettings
import com.example.wellness_phone.time.MovableClock
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.Clock
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
class StoredWindDownTest {

    private lateinit var database: AppDatabase
    private lateinit var settings: SettingsRepository
    private val clock = MovableClock(Clock.fixed(at("19:30"), ZONE))

    @Before
    fun setUp(): Unit = runBlocking {
        database = inMemoryDatabase()
        settings = SettingsRepository(database.settingsDao()) { "install-1" }
        // Last Monday, 19:00: a risky hour for APP_A only.
        UsageRepository(database.usageDao()).addMinutes(LocalDate.of(2026, 12, 7), 19, APP_A, 30.0)
    }

    @After
    fun tearDown() {
        database.close()
    }

    private fun controller() = WindDownController(
        clock,
        DefaultNudgeSettings,
        StoredWindDownSettings(settings),
        LearnedRiskyWindows(UsageRepository(database.usageDao()), settings, clock)::current,
        FakeMemory(),
        FakeGrayscale(USER_OFF),
        FakeDnd(),
    ) {}

    private fun stateAt(time: String): DisplayState = runBlocking {
        clock.setTo(at(time))
        val controller = controller()
        controller.update()
        controller.state.value
    }

    @Test
    fun newSettingsRowTurnsBothOn() = runBlocking {
        assertEquals(WindDownSettings(windDownEnabled = true, riskyGrayscaleEnabled = true), StoredWindDownSettings(settings).current())
    }

    @Test
    fun storedSwitchesAreRead() = runBlocking {
        settings.updateSettings { it.copy(windDownEnabled = false, riskyGrayscaleEnabled = false) }

        assertEquals(WindDownSettings(windDownEnabled = false, riskyGrayscaleEnabled = false), StoredWindDownSettings(settings).current())
    }

    @Test
    fun taggedAppFromTheTableTurnsItsRiskyHourGray() {
        settings.setTaggedAppsBlocking(TaggedAppEntity(APP_A, "A"))

        assertEquals(DisplayState.RISKY_HOUR, stateAt("19:30"))
    }

    @Test
    fun appMissingFromTheTableIsIgnored() {
        settings.setTaggedAppsBlocking(TaggedAppEntity(APP_B, "B"))

        assertEquals(DisplayState.NONE, stateAt("19:30"))
    }

    @Test
    fun riskyGrayscaleSwitchOffKeepsColor() = runBlocking {
        settings.setTaggedAppsBlocking(TaggedAppEntity(APP_A, "A"))
        settings.updateSettings { it.copy(riskyGrayscaleEnabled = false) }

        assertEquals(DisplayState.NONE, stateAt("19:30"))
    }

    @Test
    fun windDownSwitchOffKeepsTheEveningInColor() = runBlocking {
        settings.updateSettings { it.copy(windDownEnabled = false) }

        assertEquals(DisplayState.NONE, stateAt("22:45"))
    }

    @Test
    fun windDownSwitchOnTurnsTheEveningGray() {
        assertEquals(DisplayState.WIND_DOWN, stateAt("22:45"))
    }

    private fun SettingsRepository.setTaggedAppsBlocking(vararg apps: TaggedAppEntity) = runBlocking {
        setTaggedApps(apps.toList())
    }
}
