package com.example.wellness_phone.demo

import android.content.Context
import androidx.room.Room
import com.example.wellness_phone.data.AppDatabase
import com.example.wellness_phone.data.HourlyUsageEntity
import com.example.wellness_phone.data.LearnedRiskyWindows
import com.example.wellness_phone.data.SettingsRepository
import com.example.wellness_phone.data.TaggedAppEntity
import com.example.wellness_phone.data.TaskSource
import com.example.wellness_phone.data.TasksRepository
import com.example.wellness_phone.data.UsageHistoryChanges
import com.example.wellness_phone.data.UsageRepository
import com.example.wellness_phone.detection.HourBucket
import com.example.wellness_phone.detection.buildRiskGrid
import com.example.wellness_phone.detection.topRiskyWindows
import com.example.wellness_phone.nudge.DEFAULT_TAGGED_APP_NAMES
import com.example.wellness_phone.time.MovableClock
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import java.time.Clock
import java.time.DayOfWeek
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

@RunWith(RobolectricTestRunner::class)
class DemoModeTest {

    private val zone = ZoneId.of("Europe/Bucharest")

    // Monday 14 December 2026, 10:00; December has no DST change.
    private val today = LocalDate.of(2026, 12, 14)
    private val realNow = today.atTime(10, 0).atZone(zone).toInstant()
    private val packages = DEFAULT_TAGGED_APP_NAMES.keys.toList()

    private lateinit var database: AppDatabase
    private lateinit var repository: UsageRepository
    private lateinit var settings: SettingsRepository
    private lateinit var clock: MovableClock
    private lateinit var demo: DemoMode
    private val historyChanges = UsageHistoryChanges()

    @Before
    fun setUp() {
        val app = RuntimeEnvironment.getApplication()
        database = Room.inMemoryDatabaseBuilder(app, AppDatabase::class.java).allowMainThreadQueries().build()
        repository = UsageRepository(database.usageDao())
        settings = SettingsRepository(database.settingsDao()) { "install-1" }
        clock = MovableClock(Clock.fixed(realNow, zone))
        demo = newDemoMode()
    }

    @After
    fun tearDown() {
        database.close()
    }

    private fun newDemoMode() = DemoMode(
        RuntimeEnvironment.getApplication().getSharedPreferences("demo_test", Context.MODE_PRIVATE),
        repository, settings, LearnedRiskyWindows(repository, settings, clock), clock,
        DemoTaskSeeder(database, RuntimeEnvironment.getApplication().getSharedPreferences("demo_test", Context.MODE_PRIVATE), clock),
        historyChanges,
    )

    private fun localNow(): LocalDateTime = LocalDateTime.now(clock)

    private suspend fun allRows() = repository.hourlyUsageBetween(today.minusDays(60), today.plusDays(1))

    @Test
    fun seederIsDeterministic() {
        assertEquals(demoHourlyUsage(today, packages), demoHourlyUsage(today, packages.reversed()))
    }

    @Test
    fun seededGridHasWeekdayEveningRiskyWindows() {
        val buckets = demoHourlyUsage(today, packages).map { HourBucket(LocalDate.parse(it.date), it.hour, it.minutes) }

        val windows = topRiskyWindows(buildRiskGrid(buckets, today.minusDays(DEMO_HISTORY_DAYS), today))

        val weekdays = DayOfWeek.values().take(5).toSet()
        assertTrue(windows.size >= 2)
        assertEquals(weekdays, windows.map { it.day }.toSet())
        windows.forEach {
            assertEquals(21, it.startHour)
            assertEquals(23, it.endHourExclusive)
        }
    }

    @Test
    fun loadSetsTheFlagAndANewInstanceSeesTheMarker() = runBlocking {
        assertFalse(demo.isDemoDataLoaded.value)

        demo.loadDemoData()

        assertTrue(demo.isDemoDataLoaded.value)
        assertTrue(newDemoMode().isDemoDataLoaded.value)
        assertEquals(demoHourlyUsage(today, packages).size, allRows().size)
    }

    @Test
    fun loadSeedsTheAppsFromTheTaggedTable() = runBlocking {
        val stored = listOf("com.example.tagged.a", "com.example.tagged.b")
        settings.setTaggedApps(stored.map { TaggedAppEntity(it, it) })

        demo.loadDemoData()

        assertEquals(stored.toSet(), allRows().map { it.packageName }.toSet())
        assertTrue(demo.jumpBeforeNextRiskyWindow())
    }

    @Test
    fun clearRemovesOnlySeededMinutesAndKeepsRealRows() = runBlocking {
        val seededHour = demoHourlyUsage(today, packages).first()
        val seededDate = LocalDate.parse(seededHour.date)
        repository.addMinutes(seededDate, seededHour.hour, seededHour.packageName, 3.5)
        repository.addMinutes(today, 9, "com.example.real", 7.25)
        demo.loadDemoData()
        clock.offset = Duration.ofDays(2)

        demo.clearDemoData()

        val expected = listOf(
            HourlyUsageEntity(seededHour.date, seededHour.hour, seededHour.packageName, 3.5),
            HourlyUsageEntity(today.toString(), 9, "com.example.real", 7.25),
        )
        assertEquals(expected, allRows())
        assertFalse(demo.isDemoDataLoaded.value)
        assertFalse(newDemoMode().isDemoDataLoaded.value)
    }

    // The setup from onboarding is the user's: demo data is added next to it and taken away without touching it.
    @Test
    fun loadingAndClearingLeaveTheUsersOwnSetupAsItWas() = runBlocking {
        val tasks = TasksRepository(database.taskDao(), clock)
        settings.setTaggedApps(listOf(TaggedAppEntity("com.example.tagged.a", "App A")))
        settings.addInterest("guitar")
        settings.addInterest("Cooking")
        settings.updateSettings { it.copy(windDownTime = "22:30", onboardingDone = true) }
        tasks.addTask("Water the plants", 10, source = TaskSource.OWN)
        tasks.addTask("Practice guitar", 20, source = TaskSource.OWN)
        val before = userSetup(tasks)

        demo.loadDemoData()
        demo.clearDemoData()

        assertEquals(before, userSetup(tasks))
    }

    private suspend fun userSetup(tasks: TasksRepository): List<Any?> = listOf(
        settings.observeTaggedApps().first(),
        settings.observeInterests().first().map { it.name },
        settings.settings().windDownTime,
        settings.settings().onboardingDone,
        tasks.observeActiveTasks().first().map { it.title to it.durationMinutes },
    )

    @Test
    fun jumpBeforeNextRiskyWindowLandsTenMinutesBefore() = runBlocking {
        demo.loadDemoData()

        assertTrue(demo.jumpBeforeNextRiskyWindow())

        assertEquals(today.atTime(20, 50), localNow())
    }

    @Test
    fun jumpIntoNextRiskyWindowLandsJustInside() = runBlocking {
        demo.loadDemoData()

        assertTrue(demo.jumpIntoNextRiskyWindow())

        assertEquals(today.atTime(21, 1), localNow())
    }

    @Test
    fun jumpFromInsideAWindowGoesToTheNextDay() = runBlocking {
        demo.loadDemoData()
        demo.jumpIntoNextRiskyWindow()

        demo.jumpIntoNextRiskyWindow()

        assertEquals(today.plusDays(1).atTime(21, 1), localNow())
    }

    @Test
    fun jumpWithoutHistoryStaysPut() = runBlocking {
        assertFalse(demo.jumpIntoNextRiskyWindow())

        assertEquals(Duration.ZERO, clock.offset)
        assertFalse(demo.isTimeTravelling.value)
    }

    @Test
    fun moveClockAddsUpAndPausesTheMonitor() {
        demo.moveClockBy(Duration.ofHours(1))
        demo.moveClockBy(Duration.ofDays(1))

        assertEquals(today.plusDays(1).atTime(11, 0), localNow())
        assertTrue(demo.isTimeTravelling.value)
    }

    @Test
    fun setClockToMovesToThatDayAndTimeAndPausesTheMonitor() {
        val target = today.minusDays(9).atTime(21, 30)

        demo.setClockTo(target)

        assertEquals(target, localNow())
        assertTrue(demo.isTimeTravelling.value)
    }

    @Test
    fun setClockToReplacesAnEarlierMoveInsteadOfAddingToIt() {
        demo.moveClockBy(Duration.ofDays(3))

        demo.setClockTo(today.atTime(23, 0))

        assertEquals(today.atTime(23, 0), localNow())
    }

    @Test
    fun backToRealTimeResetsTheClockAndResumesTheMonitor() = runBlocking {
        demo.loadDemoData()
        demo.jumpIntoNextRiskyWindow()
        assertTrue(demo.isTimeTravelling.value)

        demo.backToRealTime()

        assertEquals(realNow, clock.instant())
        assertFalse(demo.isTimeTravelling.value)
    }

    @Test
    fun afterAllDataIsDeletedTheClockIsRealAndNoDemoStateIsLeft() = runBlocking {
        demo.loadDemoData()
        demo.jumpIntoNextRiskyWindow()

        demo.forgetAfterDataDeleted()

        assertEquals(realNow, clock.instant())
        assertFalse(demo.isTimeTravelling.value)
        assertFalse(demo.isDemoDataLoaded.value)
    }

    @Test
    fun loadingAndClearingTellTheRiskGridCachesToRebuild() = runBlocking {
        demo.loadDemoData()
        assertEquals(1, historyChanges.versions.value)

        demo.clearDemoData()

        assertEquals(2, historyChanges.versions.value)
    }
}
