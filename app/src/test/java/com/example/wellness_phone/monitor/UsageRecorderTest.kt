package com.example.wellness_phone.monitor

import androidx.room.Room
import com.example.wellness_phone.data.AppDatabase
import com.example.wellness_phone.data.UsageRepository
import com.example.wellness_phone.detection.APP_A
import com.example.wellness_phone.detection.UsageEvent
import com.example.wellness_phone.detection.UsageEventType.APP_BACKGROUND
import com.example.wellness_phone.detection.UsageEventType.APP_FOREGROUND
import com.example.wellness_phone.detection.ZONE
import com.example.wellness_phone.detection.at
import com.example.wellness_phone.detection.event
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import java.time.Duration
import java.time.Instant
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
class UsageRecorderTest {

    private lateinit var database: AppDatabase
    private lateinit var repository: UsageRepository

    private val now = at("12:00", day = 14)

    // 20 minutes of APP_A at 10:00 on each of the 7 days the backfill covers (8th to 14th).
    private val systemEvents = (8..14).flatMap { day ->
        listOf(event(APP_FOREGROUND, "10:00", APP_A, day), event(APP_BACKGROUND, "10:20", APP_A, day))
    }
    private val requestedWindows = mutableListOf<PollWindow>()

    @Before
    fun setUp() {
        database = Room.inMemoryDatabaseBuilder(RuntimeEnvironment.getApplication(), AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = UsageRepository(database.usageDao())
    }

    @After
    fun tearDown() {
        database.close()
    }

    private fun readSystemEvents(from: Instant, to: Instant): List<UsageEvent> {
        requestedWindows += PollWindow(from, to)
        return systemEvents.filter { it.at >= from && it.at < to }
    }

    private fun recorder(readEvents: (Instant, Instant) -> List<UsageEvent> = ::readSystemEvents) =
        UsageRecorder(repository, { ZONE }, readEvents)

    private suspend fun minutesPerDate(): Map<String, Double> =
        repository.hourlyUsageBetween(LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 31))
            .groupBy { it.date }
            .mapValues { (_, hours) -> hours.sumOf { it.minutes } }

    @Test
    fun emptyDatabaseBackfillsSevenDaysOneDayAtATime() = runBlocking {
        recorder().catchUpTo(now)

        assertEquals(now.minus(Duration.ofDays(7)), requestedWindows.first().from)
        assertEquals(now, requestedWindows.last().to)
        assertTrue(requestedWindows.all { Duration.between(it.from, it.to) <= Duration.ofDays(1) })
        assertEquals(14, repository.eventsBetween(Instant.EPOCH, now).size)
        assertEquals((8..14).associate { "2026-12-%02d".format(it) to 20.0 }, minutesPerDate())
    }

    @Test
    fun appOpenAcrossAWindowBoundaryIsCountedOnce() = runBlocking {
        // Windows start at 12:00, so this session is split between two of them.
        val events = listOf(event(APP_FOREGROUND, "11:30", APP_A, day = 10), event(APP_BACKGROUND, "12:30", APP_A, day = 10))

        recorder { from, to -> events.filter { it.at >= from && it.at < to } }.catchUpTo(now)

        val hours = repository.hourlyUsageBetween(LocalDate.of(2026, 12, 10), LocalDate.of(2026, 12, 10))
        assertEquals(listOf(11 to 30.0, 12 to 30.0), hours.map { it.hour to it.minutes })
    }

    @Test
    fun restartHalfwayThroughTheBackfillDoesNotCountTwice() = runBlocking {
        var reads = 0
        val crashingRecorder = recorder { from, to ->
            if (++reads > 3) error("service killed")
            readSystemEvents(from, to)
        }
        runCatching { crashingRecorder.catchUpTo(now) }

        recorder().catchUpTo(now)
        recorder().catchUpTo(now.plusSeconds(60))

        assertEquals((8..14).associate { "2026-12-%02d".format(it) to 20.0 }, minutesPerDate())
        assertEquals(14, repository.eventsBetween(Instant.EPOCH, now).size)
    }

    @Test
    fun laterPollsResumeAfterTheNewestStoredEvent() = runBlocking {
        val recorder = recorder()
        recorder.catchUpTo(now)
        requestedWindows.clear()

        recorder.catchUpTo(now.plusSeconds(2))

        assertEquals(listOf(PollWindow(at("10:20", day = 14).plusMillis(1), now.plusSeconds(2))), requestedWindows)
    }

    @Test
    fun oldEventsAreDeletedOncePerUsageDayAndHourlyTotalsStay() = runBlocking {
        val recorder = recorder()
        recorder.catchUpTo(now)

        recorder.deleteOldEventsOncePerDay(at("09:00", day = 16))
        assertEquals(12, repository.eventsBetween(Instant.EPOCH, now).size)

        // Same usage day (it starts at 04:00): nothing more is deleted even though more events are now old.
        recorder.deleteOldEventsOncePerDay(at("03:00", day = 17))
        assertEquals(12, repository.eventsBetween(Instant.EPOCH, now).size)

        recorder.deleteOldEventsOncePerDay(at("11:00", day = 17))
        assertEquals(8, repository.eventsBetween(Instant.EPOCH, now).size)
        assertEquals(7, minutesPerDate().size)
    }
}
