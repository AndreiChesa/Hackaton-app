package com.example.wellness_phone.monitor

import android.content.Context
import androidx.room.Room
import com.example.wellness_phone.data.AppDatabase
import com.example.wellness_phone.data.LearnedRiskyWindows
import com.example.wellness_phone.data.NudgeRepository
import com.example.wellness_phone.data.SettingsRepository
import com.example.wellness_phone.data.UsageHistoryChanges
import com.example.wellness_phone.data.UsageRepository
import com.example.wellness_phone.demo.DemoMode
import com.example.wellness_phone.demo.DemoTaskSeeder
import com.example.wellness_phone.detection.FlagReason
import com.example.wellness_phone.detection.UNTAGGED
import com.example.wellness_phone.detection.UsageEvent
import com.example.wellness_phone.detection.UsageEventType
import com.example.wellness_phone.detection.UsageEventType.APP_BACKGROUND
import com.example.wellness_phone.detection.UsageEventType.APP_FOREGROUND
import com.example.wellness_phone.detection.ZONE
import com.example.wellness_phone.detection.at
import com.example.wellness_phone.nudge.AppOpenTracker
import com.example.wellness_phone.nudge.DefaultNudgeSettings
import com.example.wellness_phone.nudge.Nudge
import com.example.wellness_phone.nudge.NudgeDetector
import com.example.wellness_phone.nudge.riskyHourText
import com.example.wellness_phone.time.MovableClock
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

private const val YOUTUBE = "com.google.android.youtube"

@RunWith(RobolectricTestRunner::class)
class MonitorPollerTest {

    // Monday 14 December 2026, 10:00 real time; the seeded grid has a risky window from 21:00.
    private val today = LocalDate.of(2026, 12, 14)
    private val realTime = RealTime(at("10:00"))
    private val clock = MovableClock(realTime)
    private val systemEvents = mutableListOf<UsageEvent>()
    private val shownNudges = mutableListOf<Nudge>()
    private var reportedForeground: String? = null

    private lateinit var database: AppDatabase
    private lateinit var usage: UsageRepository
    private lateinit var demo: DemoMode
    private lateinit var poller: MonitorPoller

    @Before
    fun setUp() {
        val app = RuntimeEnvironment.getApplication()
        database = Room.inMemoryDatabaseBuilder(app, AppDatabase::class.java).allowMainThreadQueries().build()
        usage = UsageRepository(database.usageDao())
        val settings = SettingsRepository(database.settingsDao()) { "install-1" }
        val prefs = app.getSharedPreferences("monitor_poller_test", Context.MODE_PRIVATE)
        demo = DemoMode(
            prefs, usage, settings, LearnedRiskyWindows(usage, settings, clock), clock, DemoTaskSeeder(database, prefs, clock),
            UsageHistoryChanges(),
        )
        val detector = NudgeDetector(
            usage, UsageHistoryChanges(), NudgeRepository(database.nudgeDao()), DefaultNudgeSettings, AppOpenTracker(), { ZONE }, app.resources,
        ) { "YouTube" }
        poller = MonitorPoller(
            recorder = UsageRecorder(usage, { ZONE }, ::readSystemEvents),
            timeTravelForeground = TimeTravelForeground(::readSystemEvents),
            nudgeDetector = detector,
            clock = clock,
            isTimeTravelling = { demo.isTimeTravelling.value },
            reportForegroundPackage = { reportedForeground = it },
            showNudge = { shownNudges += it },
        )
    }

    @After
    fun tearDown() {
        database.close()
    }

    private fun readSystemEvents(from: Instant, to: Instant) = systemEvents.filter { it.at >= from && it.at < to }

    private fun systemEvent(type: UsageEventType, time: String, packageName: String) {
        systemEvents += UsageEvent(at(time), type, packageName)
    }

    private suspend fun storedEvents() = usage.eventsBetween(Instant.EPOCH, Instant.parse("2100-01-01T00:00:00Z"))

    private suspend fun storedHours() = usage.hourlyUsageBetween(today.minusDays(60), today.plusDays(60))

    @Test
    fun taggedAppOpenedInASeededRiskyHourWhileTimeTravellingShowsThePauseScreen() = runBlocking {
        demo.loadDemoData()
        assertTrue(demo.jumpIntoNextRiskyWindow())
        systemEvent(APP_FOREGROUND, "09:59:55", YOUTUBE)

        poller.poll()

        val nudge = shownNudges.single()
        assertEquals(YOUTUBE, nudge.packageName)
        assertEquals(FlagReason.RISKY_HOUR, nudge.reason)
        assertEquals(riskyHourText(RuntimeEnvironment.getApplication().resources, 21), nudge.reasonText)
        assertEquals(YOUTUBE, reportedForeground)
    }

    @Test
    fun nothingIsWrittenToTheUsageTablesWhileTimeTravelling() = runBlocking {
        demo.loadDemoData()
        val seededHours = storedHours()
        demo.jumpIntoNextRiskyWindow()
        systemEvent(APP_FOREGROUND, "09:59:55", YOUTUBE)

        poller.poll()
        realTime.now = at("10:05")
        systemEvent(APP_BACKGROUND, "10:04", YOUTUBE)
        poller.poll()
        poller.screenOff()

        assertEquals(emptyList<Any>(), storedEvents())
        assertEquals(seededHours, storedHours())
        assertNull(reportedForeground)
    }

    @Test
    fun backToRealTimeRecordsWhatHappenedDuringTimeTravelOnRealTime() = runBlocking {
        systemEvent(APP_FOREGROUND, "09:30", UNTAGGED)
        poller.poll()
        assertEquals(1, storedEvents().size)

        demo.moveClockBy(Duration.ofHours(11))
        systemEvent(APP_FOREGROUND, "10:01", YOUTUBE)
        systemEvent(APP_BACKGROUND, "10:06", YOUTUBE)
        realTime.now = at("10:03")
        poller.poll()
        realTime.now = at("10:10")
        poller.poll()
        assertEquals(1, storedEvents().size)

        demo.backToRealTime()
        poller.poll()

        assertEquals(systemEvents.map { it.at.toEpochMilli() }, storedEvents().map { it.atMillis })
        val youtubeHours = storedHours().filter { it.packageName == YOUTUBE }
        assertEquals(listOf(Triple(today.toString(), 10, 5.0)), youtubeHours.map { Triple(it.date, it.hour, it.minutes) })
    }

    @Test
    fun pauseScreenShowsAgainOnTheFirstOpenBackOnRealTime() = runBlocking {
        demo.loadDemoData()
        demo.jumpIntoNextRiskyWindow()
        systemEvent(APP_FOREGROUND, "09:59:55", YOUTUBE)
        poller.poll()
        systemEvent(APP_BACKGROUND, "09:59:58", YOUTUBE)
        demo.backToRealTime()
        realTime.now = at("10:02")
        poller.poll()

        systemEvent(APP_FOREGROUND, "10:02:30", YOUTUBE)
        realTime.now = at("10:03")
        poller.poll()

        assertEquals(listOf(FlagReason.RISKY_HOUR, FlagReason.OPENED), shownNudges.map { it.reason })
    }
}

// Real time that the test moves by hand, under the demo clock.
private class RealTime(var now: Instant, private val zone: ZoneId = ZONE) : Clock() {
    override fun getZone(): ZoneId = zone
    override fun withZone(zone: ZoneId): Clock = RealTime(now, zone)
    override fun instant(): Instant = now
}
