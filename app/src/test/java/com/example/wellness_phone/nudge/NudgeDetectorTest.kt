package com.example.wellness_phone.nudge

import androidx.room.Room
import com.example.wellness_phone.data.AppDatabase
import com.example.wellness_phone.data.NudgeRepository
import com.example.wellness_phone.data.UsageRepository
import com.example.wellness_phone.detection.APP_A
import com.example.wellness_phone.detection.FlagReason
import com.example.wellness_phone.detection.UNTAGGED
import com.example.wellness_phone.detection.UsageEventType.APP_BACKGROUND
import com.example.wellness_phone.detection.UsageEventType.APP_FOREGROUND
import com.example.wellness_phone.detection.ZONE
import com.example.wellness_phone.detection.at
import com.example.wellness_phone.detection.event
import com.example.wellness_phone.monitor.toEntity
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import java.time.Duration
import java.time.LocalDate
import java.time.LocalTime

private const val OWN_APP = "com.example.wellness_phone"

@RunWith(RobolectricTestRunner::class)
class NudgeDetectorTest {

    private lateinit var database: AppDatabase
    private lateinit var usage: UsageRepository
    private lateinit var nudges: NudgeRepository
    private val snooze = NudgeSnooze()
    private val opens = AppOpenTracker()
    private var settings = NudgeSettings(
        enabled = true,
        taggedApps = setOf(APP_A),
        windDown = LocalTime.of(22, 30),
        dailyBudget = Duration.ofMinutes(60),
    )

    @Before
    fun setUp() {
        database = Room.inMemoryDatabaseBuilder(RuntimeEnvironment.getApplication(), AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        usage = UsageRepository(database.usageDao())
        nudges = NudgeRepository(database.nudgeDao())
    }

    @After
    fun tearDown() {
        database.close()
    }

    // A new detector per call, as after a service restart: long-session dedup must come from the database.
    // The open tracker lives in the app container, so it is shared like on the phone.
    private fun check(foreground: String?, time: String) = runBlocking {
        val settingsSource = object : NudgeSettingsSource {
            override suspend fun current() = settings
        }
        NudgeDetector(usage, nudges, settingsSource, snooze, opens, ZONE) { "TikTok" }.check(foreground, at(time))
    }

    private fun opened(packageName: String, time: String) = runBlocking {
        usage.insertEvents(listOf(event(APP_FOREGROUND, time, packageName).toEntity()))
    }

    private fun closed(packageName: String, time: String) = runBlocking {
        usage.insertEvents(listOf(event(APP_BACKGROUND, time, packageName).toEntity()))
    }

    @Test
    fun longSessionOnTaggedAppRaisesNudgeWithMinutes() {
        opened(APP_A, "12:00")

        val nudge = check(APP_A, "12:24")

        assertEquals("Ai petrecut 24 de minute pe TikTok fără pauză.", nudge?.reasonText)
        val logged = runBlocking { nudges.flagsSince(at("00:00")) }
        assertEquals(FlagReason.LONG_SESSION, logged.single().reason)
    }

    @Test
    fun sameWindowDoesNotNudgeTwiceEvenAfterRestart() {
        opened(APP_A, "12:00")
        check(APP_A, "12:24")

        assertNull(check(APP_A, "12:24:30"))
    }

    @Test
    fun plainOpenNudgesWithNeutralLine() {
        opened(APP_A, "12:00")

        val nudge = check(APP_A, "12:00:02")

        assertEquals(FlagReason.OPENED, nudge?.reason)
        assertEquals("Ai deschis TikTok. Ia o clipă să alegi ce vrei să faci.", nudge?.reasonText)
    }

    @Test
    fun stayingInAppWithoutReasonDoesNotNudgeAgain() {
        opened(APP_A, "12:00")
        check(APP_A, "12:00")

        assertNull(check(APP_A, "12:00:30"))
    }

    @Test
    fun everyOpenAfterAMinuteAwayNudges() {
        opened(APP_A, "12:00")
        check(APP_A, "12:00")
        closed(APP_A, "12:01")
        check(UNTAGGED, "12:01")
        opened(APP_A, "12:03")

        assertEquals(FlagReason.OPENED, check(APP_A, "12:03")?.reason)
    }

    @Test
    fun switchingAwayForUnderAMinuteIsNotANewOpen() {
        opened(APP_A, "12:00")
        check(APP_A, "12:00")
        check(UNTAGGED, "12:00:20")

        assertNull(check(APP_A, "12:00:50"))
    }

    @Test
    fun openAnywayDoesNotNudgeAgainUntilAMinuteAway() {
        opened(APP_A, "12:00")
        check(APP_A, "12:00")
        // The pause screen is our own package in front; the user waits over a minute, then taps "Deschide oricum".
        check(OWN_APP, "12:00:30")
        check(OWN_APP, "12:01:30")
        opens.markSeen(APP_A, at("12:01:40"))

        assertNull(check(APP_A, "12:01:42"))
        check(UNTAGGED, "12:02")
        assertEquals(FlagReason.OPENED, check(APP_A, "12:02:45")?.reason)
    }

    @Test
    fun untaggedAppDoesNotNudge() {
        opened(UNTAGGED, "12:00")

        assertNull(check(UNTAGGED, "12:30"))
    }

    @Test
    fun switchedOffFeatureDoesNotNudge() {
        settings = settings.copy(enabled = false)
        opened(APP_A, "12:00")

        assertNull(check(APP_A, "12:30"))
    }

    @Test
    fun breakSuppressesNudgeUntilItEnds() {
        opened(APP_A, "12:00")
        snooze.startBreak(at("12:20"))

        assertNull(check(APP_A, "12:25"))
        assertNull(check(APP_A, "12:25:50"))
        assertEquals(true, check(APP_A, "12:26:20")?.reasonText?.startsWith("Ai petrecut 26 de minute"))
    }

    @Test
    fun overBudgetWinsOverLongSession() {
        opened(APP_A, "08:00")
        closed(APP_A, "08:50")
        opened(APP_A, "12:00")

        val nudge = check(APP_A, "12:21")

        assertEquals(
            "Azi ai petrecut 71 de minute pe aplicațiile alese, peste limita ta de 60 de minute.",
            nudge?.reasonText,
        )
    }

    @Test
    fun afterWindDownNudgesWithTheTime() {
        opened(APP_A, "22:40")

        assertEquals("E trecut de 22:30, ora la care ți-ai propus să încetinești.", check(APP_A, "22:41")?.reasonText)
    }

    @Test
    fun riskyHourFromPastWeeksNudges() {
        // Last Monday, 12:00-13:00, 30 minutes on a tagged app.
        runBlocking { usage.addMinutes(LocalDate.of(2026, 12, 7), 12, APP_A, 30.0) }
        opened(APP_A, "12:05")

        assertEquals(
            "De obicei, pe la 12:00 timpul pe aplicațiile alese se lungește.",
            check(APP_A, "12:06")?.reasonText,
        )
    }
}
