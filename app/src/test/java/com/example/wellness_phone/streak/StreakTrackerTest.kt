package com.example.wellness_phone.streak

import com.example.wellness_phone.data.AppDatabase
import com.example.wellness_phone.data.CompletionVerification
import com.example.wellness_phone.data.SettingsRepository
import com.example.wellness_phone.data.TaskCompletionEntity
import com.example.wellness_phone.data.TaskEntity
import com.example.wellness_phone.data.TasksRepository
import com.example.wellness_phone.data.inMemoryDatabase
import com.example.wellness_phone.detection.ZONE
import com.example.wellness_phone.time.MovableClock
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
class StreakTrackerTest {

    private lateinit var database: AppDatabase
    private lateinit var settings: SettingsRepository
    private lateinit var tracker: StreakTracker
    private var taskId = 0L

    // Wednesday 16 Dec 2026, 18:00 in Bucharest; last week ran from Monday 7 Dec.
    private val lastMonday = LocalDate.of(2026, 12, 7)
    private val thisMonday = LocalDate.of(2026, 12, 14)
    private val clock = Clock.fixed(thisMonday.plusDays(2).atTime(18, 0).atZone(ZONE).toInstant(), ZONE)

    @Before
    fun setUp() = runBlocking {
        database = inMemoryDatabase()
        settings = SettingsRepository(database.settingsDao())
        tracker = StreakTracker(TasksRepository(database.taskDao(), clock), settings, clock)
        taskId = database.taskDao().insertTask(
            TaskEntity(title = "20-minute walk", durationMinutes = 20, place = null, createdAtMillis = 0),
        )
    }

    @After
    fun tearDown() {
        database.close()
    }

    // Left open over the week's start: the new usage day alone moves "this week" on, with no new completion.
    @Test
    fun aNewWeekIsCountedWhenTheDayTicksOver() = runBlocking {
        val movable = MovableClock(clock)
        val dayStarts = MutableStateFlow(Instant.EPOCH)
        val ticking = StreakTracker(TasksRepository(database.taskDao(), movable), settings, movable, dayStarts)
        complete(thisMonday, hour = 10)
        complete(thisMonday.plusDays(1), hour = 10)
        val summaries = Channel<StreakSummary?>(Channel.UNLIMITED)
        val job = launch(Dispatchers.Default) { ticking.observe().collect { summaries.send(it) } }
        assertEquals(2, summaries.receive()?.thisWeekActiveDays)

        movable.offset = Duration.ofDays(7)
        dayStarts.value = Instant.ofEpochSecond(1)

        assertEquals(0, summaries.receive()?.thisWeekActiveDays)
        job.cancel()
    }

    @Test
    fun noCompletionsGiveAnEmptyStreak() = runBlocking {
        val summary = tracker.observe().first()

        assertEquals(0, summary?.currentWeeks)
        assertEquals(0, summary?.totalActiveDays)
    }

    @Test
    fun countsTheStoredCompletions() = runBlocking {
        (0L..4L).forEach { complete(lastMonday.plusDays(it), hour = 10) }
        complete(thisMonday, hour = 10)

        val summary = tracker.observe().first()

        assertEquals(1, summary?.currentWeeks)
        assertEquals(1, summary?.thisWeekActiveDays)
        assertEquals(6, summary?.totalActiveDays)
    }

    @Test
    fun usesTheClockZoneForTheDayBoundary() = runBlocking {
        // Monday 05:00 in Bucharest is 03:00 UTC, which would still be last week's Sunday in UTC.
        complete(thisMonday, hour = 5)

        assertEquals(1, tracker.observe().first()?.thisWeekActiveDays)
    }

    @Test
    fun switchedOffShowsNoStreak() = runBlocking {
        complete(thisMonday, hour = 10)
        settings.updateSettings { it.copy(streakEnabled = false) }

        assertNull(tracker.observe().first())
    }

    @Test
    fun switchingBackOnShowsTheStreakCountedFromTasks() = runBlocking {
        (0L..4L).forEach { complete(lastMonday.plusDays(it), hour = 10) }
        settings.updateSettings { it.copy(streakEnabled = false) }
        settings.updateSettings { it.copy(streakEnabled = true) }

        assertEquals(1, tracker.observe().first()?.currentWeeks)
    }

    private suspend fun complete(date: LocalDate, hour: Int) {
        val at = date.atTime(hour, 0).atZone(ZONE).toInstant().toEpochMilli()
        database.taskDao().insertCompletion(TaskCompletionEntity(taskId = taskId, completedAtMillis = at, verification = CompletionVerification.MANUAL))
    }
}
