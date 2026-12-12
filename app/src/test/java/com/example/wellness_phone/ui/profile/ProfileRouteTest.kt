package com.example.wellness_phone.ui.profile

import com.example.wellness_phone.data.AppDatabase
import com.example.wellness_phone.data.SettingsRepository
import com.example.wellness_phone.data.WeeklyCheckInEntity
import com.example.wellness_phone.data.inMemoryDatabase
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
class ProfileRouteTest {

    private lateinit var database: AppDatabase
    private lateinit var settings: SettingsRepository

    private val monday = LocalDate.of(2026, 12, 7)

    @Before
    fun setUp() {
        database = inMemoryDatabase()
        settings = SettingsRepository(database.settingsDao())
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun aSwitchChangeReachesTheSettingsRow() = runBlocking {
        saveSwitch(settings, Feature.WIND_DOWN, on = false)

        val stored = settings.settings()
        assertFalse(stored.windDownEnabled)
        assertTrue(stored.nudgesEnabled)
    }

    @Test
    fun turningTheOptInHeadsUpOnIsStored() = runBlocking {
        saveSwitch(settings, Feature.HEADS_UP, on = true)

        assertTrue(settings.settings().headsUpEnabled)
    }

    @Test
    fun checkInIsDoneOnlyForItsOwnWeek() {
        val lastWeeks = listOf(checkIn(monday.minusWeeks(1)))

        assertFalse(isCheckInDone(lastWeeks, monday))
        assertTrue(isCheckInDone(lastWeeks + checkIn(monday), monday))
    }

    @Test
    fun noCheckInsMeanNotDone() {
        assertFalse(isCheckInDone(emptyList(), monday))
    }

    private fun checkIn(weekStart: LocalDate) = WeeklyCheckInEntity(
        weekStart = weekStart.toString(),
        feltControl = 3,
        focus = 3,
        nightsSleepDelayed = 1,
        weekMood = 4,
        offlineSatisfaction = 4,
        ifThenPlan = null,
        answeredAtMillis = 0,
    )
}
