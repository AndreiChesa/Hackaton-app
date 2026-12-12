package com.example.wellness_phone.data

import com.example.wellness_phone.detection.APP_A
import com.example.wellness_phone.detection.APP_B
import com.example.wellness_phone.detection.DetectionThresholds
import com.example.wellness_phone.detection.HourBucket
import com.example.wellness_phone.detection.RiskyWindow
import com.example.wellness_phone.detection.UNTAGGED
import com.example.wellness_phone.detection.ZONE
import com.example.wellness_phone.detection.at
import com.example.wellness_phone.detection.buildRiskGrid
import com.example.wellness_phone.detection.topRiskyWindows
import com.example.wellness_phone.nudge.DEFAULT_TAGGED_APP_NAMES
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.Clock
import java.time.DayOfWeek
import java.time.LocalDate

private const val INSTAGRAM = "com.instagram.android"

@RunWith(RobolectricTestRunner::class)
class LearnedRiskyWindowsTest {

    // Monday 14 December 2026.
    private val clock = Clock.fixed(at("10:00"), ZONE)
    private val today = LocalDate.of(2026, 12, 14)

    private lateinit var database: AppDatabase
    private lateinit var usage: UsageRepository
    private lateinit var settings: SettingsRepository
    private lateinit var windows: LearnedRiskyWindows

    @Before
    fun setUp(): Unit = runBlocking {
        database = inMemoryDatabase()
        usage = UsageRepository(database.usageDao())
        settings = SettingsRepository(database.settingsDao()) { "install-1" }
        windows = LearnedRiskyWindows(usage, settings, clock)
        addHistory()
    }

    @After
    fun tearDown() {
        database.close()
    }

    // Tagged and untagged apps, today (excluded), inside the 28 days and just outside them.
    private suspend fun addHistory() {
        for (weeksAgo in 1L..5L) {
            val monday = today.minusWeeks(weeksAgo)
            usage.addMinutes(monday, 21, APP_A, 20.0 + weeksAgo)
            usage.addMinutes(monday, 22, APP_B, 18.0)
            usage.addMinutes(monday.plusDays(2), 13, UNTAGGED, 40.0)
            usage.addMinutes(monday.plusDays(4), 8, INSTAGRAM, 25.0)
        }
        usage.addMinutes(today.minusDays(GRID_DAYS), 7, APP_A, 50.0)
        usage.addMinutes(today, 10, APP_A, 60.0)
    }

    // The code HeadsUpScheduler, DemoMode and the wind-down each had before this class.
    private suspend fun oldCopy(tagged: Set<String>): List<RiskyWindow> {
        val buckets = usage.hourlyUsageBetween(today.minusDays(GRID_DAYS), today.minusDays(1))
            .filter { it.packageName in tagged }
            .map { HourBucket(LocalDate.parse(it.date), it.hour, it.minutes) }
        val observedFrom = buckets.minOfOrNull { it.date } ?: today
        return topRiskyWindows(buildRiskGrid(buckets, observedFrom, today))
    }

    @Test
    fun givesWhatTheOldCopiesGaveForTheStoredTaggedApps() = runBlocking {
        settings.setTaggedApps(listOf(TaggedAppEntity(APP_A, "A"), TaggedAppEntity(APP_B, "B")))

        val result = windows.current()

        assertEquals(oldCopy(setOf(APP_A, APP_B)), result)
        assertEquals(listOf(RiskyWindow(DayOfWeek.MONDAY, 21, 23, result.first().peakMinutes)), result)
    }

    @Test
    fun emptyTableFallsBackToTheDefaultApps() = runBlocking {
        val result = windows.current()

        assertEquals(oldCopy(DEFAULT_TAGGED_APP_NAMES.keys), result)
        assertEquals(listOf(DayOfWeek.FRIDAY), result.map { it.day })
        assertEquals(8, result.single().startHour)
    }

    @Test
    fun noUsageOfTheTaggedAppsMeansNoWindows() = runBlocking {
        settings.setTaggedApps(listOf(TaggedAppEntity("com.example.never.used", "Never")))

        assertTrue(windows.current().isEmpty())
    }

    @Test
    fun gridIsTheOneTheWindowsComeFrom() = runBlocking {
        settings.setTaggedApps(listOf(TaggedAppEntity(APP_A, "A"), TaggedAppEntity(APP_B, "B")))

        val grid = windows.grid()

        assertEquals(windows.current(), topRiskyWindows(grid))
        assertTrue(grid.minutesAt(DayOfWeek.MONDAY, 21) > 0.0)
        assertEquals(0.0, grid.minutesAt(DayOfWeek.WEDNESDAY, 13), 0.0)
    }

    private companion object {
        const val GRID_DAYS = DetectionThresholds.GRID_WEEKS * 7L
    }
}
