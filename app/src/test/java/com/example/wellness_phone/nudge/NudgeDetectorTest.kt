package com.example.wellness_phone.nudge

import androidx.room.Room
import com.example.wellness_phone.data.AppDatabase
import com.example.wellness_phone.data.LearnedRiskyWindows
import com.example.wellness_phone.data.NudgeChoice
import com.example.wellness_phone.data.NudgeRepository
import com.example.wellness_phone.data.SettingsRepository
import com.example.wellness_phone.data.TaggedAppEntity
import com.example.wellness_phone.data.UsageHistoryChanges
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
import java.time.Clock
import java.time.LocalDate
import java.time.LocalTime

private const val OWN_APP = "com.example.wellness_phone"

@RunWith(RobolectricTestRunner::class)
class NudgeDetectorTest {

    private lateinit var database: AppDatabase
    private lateinit var usage: UsageRepository
    private lateinit var nudges: NudgeRepository
    private val opens = AppOpenTracker()
    private val historyChanges = UsageHistoryChanges()
    private var settings = NudgeSettings(
        enabled = true,
        taggedApps = setOf(APP_A),
        windDown = LocalTime.of(22, 30),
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
    private fun check(foreground: String?, time: String) = runBlocking { newDetector().check(foreground, at(time)) }

    private fun newDetector(): NudgeDetector {
        val settingsSource = object : NudgeSettingsSource {
            override suspend fun current() = settings
        }
        return NudgeDetector(usage, historyChanges, nudges, settingsSource, opens, { ZONE }, RuntimeEnvironment.getApplication().resources) { "TikTok" }
    }

    // The monitor polls every few seconds; a check every 30 s keeps the app seen, so staying in it is not a new open.
    private fun stayIn(packageName: String, from: String, until: String): List<Nudge> = runBlocking {
        val nudgesShown = mutableListOf<Nudge>()
        var time = at(from)
        while (time <= at(until)) {
            newDetector().check(packageName, time)?.let { nudgesShown += it }
            time = time.plusSeconds(30)
        }
        nudgesShown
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

        assertEquals("You've spent 24 minutes on TikTok without a break.", nudge?.reasonText)
        val logged = runBlocking { nudges.flagsSince(at("00:00")) }
        assertEquals(FlagReason.LONG_SESSION, logged.single().reason)
    }

    @Test
    fun longSessionComesFifteenMinutesAfterEachOpenAnyway() = runBlocking {
        opened(APP_A, "12:00")
        nudges.setChoice(checkNotNull(check(APP_A, "12:00")).id, NudgeChoice.OPEN_ANYWAY)

        val firstPause = stayIn(APP_A, from = "12:00:30", until = "12:15")
        nudges.setChoice(firstPause.single().id, NudgeChoice.OPEN_ANYWAY)
        val secondPause = stayIn(APP_A, from = "12:15:30", until = "12:30")

        assertEquals(FlagReason.LONG_SESSION, firstPause.single().reason)
        assertEquals(FlagReason.LONG_SESSION, secondPause.single().reason)
        assertEquals(listOf(at("12:00"), at("12:15"), at("12:30")), nudges.flagsSince(at("00:00")).map { it.at })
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
        assertEquals("You opened TikTok. Take a moment to choose what you want to do.", nudge?.reasonText)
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
        // The pause screen is our own package in front; the user waits over a minute, then taps "Open anyway".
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
    fun muchUseInADayIsNoReasonOnItsOwn() {
        // The daily budget was cut (issue #1): 71 minutes today only gives the long-session reason.
        opened(APP_A, "08:00")
        closed(APP_A, "08:50")
        opened(APP_A, "12:00")

        assertEquals(FlagReason.LONG_SESSION, check(APP_A, "12:21")?.reason)
    }

    @Test
    fun afterWindDownNudgesWithTheTime() {
        opened(APP_A, "22:40")

        assertEquals("It's past 22:30, the time you planned to start slowing down.", check(APP_A, "22:41")?.reasonText)
    }

    @Test
    fun riskyHourFromPastWeeksNudges() {
        // Last Monday, 12:00-13:00, 30 minutes on a tagged app.
        runBlocking { usage.addMinutes(LocalDate.of(2026, 12, 7), 12, APP_A, 30.0) }
        opened(APP_A, "12:05")

        assertEquals(
            "Around 12:00, time on your chosen apps usually stretches out.",
            check(APP_A, "12:06")?.reasonText,
        )
    }

    @Test
    fun windDownSwitchedOffGivesNoWindDownReason() {
        settings = settings.copy(windDownEnabled = false)
        opened(APP_A, "22:40")

        val nudge = check(APP_A, "22:41")

        assertEquals(FlagReason.OPENED, nudge?.reason)
    }

    @Test
    fun rewrittenHistoryReachesTheCachedGridAtOnce() {
        val detector = newDetector()
        opened(APP_A, "12:05")
        assertEquals(FlagReason.OPENED, runBlocking { detector.check(APP_A, at("12:06")) }?.reason)
        // Last Monday, 12:00-13:00, as demo data writes it.
        runBlocking { usage.addMinutes(LocalDate.of(2026, 12, 7), 12, APP_A, 30.0) }
        assertEquals(FlagReason.OPENED, runBlocking { detector.check(APP_A, at("12:08")) }?.reason)

        historyChanges.markChanged()

        assertEquals(FlagReason.RISKY_HOUR, runBlocking { detector.check(APP_A, at("12:10")) }?.reason)
    }

    @Test
    fun pauseScreenUsesTheSameWindowsAsTheRestOfTheApp() = runBlocking {
        // Another app was recorded weeks before the chosen app's first hour: those weeks must not dilute its Mondays.
        usage.addMinutes(LocalDate.of(2026, 11, 23), 9, UNTAGGED, 5.0)
        usage.addMinutes(LocalDate.of(2026, 12, 7), 12, APP_A, 20.0)
        val stored = SettingsRepository(database.settingsDao()) { "install-1" }
        stored.setTaggedApps(listOf(TaggedAppEntity(APP_A, "A")))
        val learned = LearnedRiskyWindows(usage, stored, Clock.fixed(at("12:06"), ZONE)).current()
        opened(APP_A, "12:05")

        val nudge = check(APP_A, "12:06")

        assertEquals(listOf(12), learned.map { it.startHour })
        assertEquals(FlagReason.RISKY_HOUR, nudge?.reason)
    }
}
