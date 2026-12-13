package com.example.wellness_phone.demo

import android.content.Context
import androidx.room.Room
import com.example.wellness_phone.data.AppDatabase
import com.example.wellness_phone.data.CompletionVerification
import com.example.wellness_phone.data.InterestEntity
import com.example.wellness_phone.data.TaskCompletionEntity
import com.example.wellness_phone.data.TaskEntity
import com.example.wellness_phone.data.WeeklyCheckInEntity
import com.example.wellness_phone.data.LearnedRiskyWindows
import com.example.wellness_phone.data.SettingsRepository
import com.example.wellness_phone.data.TaskSource
import com.example.wellness_phone.data.TasksRepository
import com.example.wellness_phone.data.UsageHistoryChanges
import com.example.wellness_phone.data.UsageRepository
import com.example.wellness_phone.nudge.activeTasksOrPlaceholders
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
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters

@RunWith(RobolectricTestRunner::class)
class DemoTaskSeederTest {

    private val zone = ZoneId.of("Europe/Bucharest")

    // Saturday 12 December 2026, 10:00; December has no DST change.
    private val today = LocalDate.of(2026, 12, 12)
    private val currentMonday = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))

    private lateinit var database: AppDatabase
    private lateinit var clock: MovableClock
    private lateinit var demo: DemoMode

    @Before
    fun setUp() {
        val app = RuntimeEnvironment.getApplication()
        database = Room.inMemoryDatabaseBuilder(app, AppDatabase::class.java).allowMainThreadQueries().build()
        clock = MovableClock(Clock.fixed(today.atTime(10, 0).atZone(zone).toInstant(), zone))
        val prefs = app.getSharedPreferences("demo_seeder_test", Context.MODE_PRIVATE)
        prefs.edit().clear().commit()
        val usage = UsageRepository(database.usageDao())
        val settings = SettingsRepository(database.settingsDao()) { "install-1" }
        demo = DemoMode(prefs, usage, settings, LearnedRiskyWindows(usage, settings, clock), clock, DemoTaskSeeder(database, prefs, clock), UsageHistoryChanges())
    }

    @After
    fun tearDown() {
        database.close()
    }

    private suspend fun completions() = database.taskDao().observeCompletionsSince(0).first()
    private suspend fun tasks() = database.taskDao().observeActiveTasks().first()

    // A day starts at 04:00 (PR #52).
    private fun activeDaysPerWeek(list: List<TaskCompletionEntity>): Map<LocalDate, Int> =
        list.map { java.time.Instant.ofEpochMilli(it.completedAtMillis).atZone(zone).minusHours(4).toLocalDate() }
            .distinct()
            .groupBy { it.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)) }
            .mapValues { it.value.size }

    @Test
    fun seedsFiveSuggestedTasksWithDurations() = runBlocking {
        demo.loadDemoData()

        val seeded = tasks()
        assertEquals(5, seeded.size)
        assertTrue(seeded.all { it.source == TaskSource.SUGGESTED })
        assertTrue(seeded.all { it.durationMinutes > 0 && it.title.isNotBlank() })
        assertTrue(seeded.any { it.title == "Read 10 pages" })
        // Plain to-do wording, like the backend suggestions: at most 5 words and 40 characters.
        assertTrue(seeded.all { it.title.length <= 40 && it.title.split(" ").size <= 5 })
    }

    @Test
    fun completionsTellTheStreakStory() = runBlocking {
        demo.loadDemoData()

        val perWeek = activeDaysPerWeek(completions())

        val expected = DEMO_PAST_WEEK_ACTIVE_DAYS.mapIndexed { i, days ->
            currentMonday.minusWeeks((DEMO_PAST_WEEK_ACTIVE_DAYS.size - i).toLong()) to days
        } + (currentMonday to DEMO_CURRENT_WEEK_ACTIVE_DAYS)
        assertEquals(listOf(5, 3, 6, 6, 3), expected.map { it.second })
        assertEquals(expected.toMap(), perWeek)
    }

    @Test
    fun nothingIsCompletedTodayOrInTheNightHours() = runBlocking {
        demo.loadDemoData()

        completions().forEach {
            val at = java.time.Instant.ofEpochMilli(it.completedAtMillis).atZone(zone)
            assertTrue(at.toLocalDate().isBefore(today))
            assertTrue(at.hour in 8..21)
        }
    }

    @Test
    fun seedingIsDeterministic() = runBlocking {
        demo.loadDemoData()
        val first = completions().map { it.completedAtMillis }
        demo.clearDemoData()
        demo.loadDemoData()

        assertEquals(first, completions().map { it.completedAtMillis })
    }

    @Test
    fun earlyInTheWeekTheCurrentWeekHasOnlyTheDaysThatPassed() = runBlocking {
        clock.offset = java.time.Duration.ofDays(-4) // Tuesday: only Monday has passed
        demo.loadDemoData()

        assertEquals(1, activeDaysPerWeek(completions())[currentMonday])
    }

    @Test
    fun loadingTwiceDoesNotDuplicate() = runBlocking {
        demo.loadDemoData()
        val completionCount = completions().size

        demo.loadDemoData()

        assertEquals(5, tasks().size)
        assertEquals(completionCount, completions().size)
        assertEquals(3, database.settingsDao().observeInterests().first().size)
    }

    @Test
    fun seedsInterestsAndLastWeeksCheckInWithAnIfThenPlan() = runBlocking {
        demo.loadDemoData()

        assertEquals(listOf("guitar", "reading", "walking"), database.settingsDao().observeInterests().first().map { it.name })
        val checkIn = database.streakDao().checkIn(currentMonday.minusWeeks(1).toString())
        assertEquals("If it's Thursday at 21:00, then I read 10 pages.", checkIn?.ifThenPlan)
    }

    @Test
    fun anInterestTheUserHasInAnyCaseIsNotSeededAgainNorCleared() = runBlocking {
        database.settingsDao().insertInterest(InterestEntity(name = "Reading"))

        demo.loadDemoData()
        assertEquals(listOf("Reading", "guitar", "walking"), database.settingsDao().observeInterests().first().map { it.name })

        demo.clearDemoData()
        assertEquals(listOf("Reading"), database.settingsDao().observeInterests().first().map { it.name })
    }

    @Test
    fun demoInterestsSkipThoseAlreadyThereWhateverTheCase() {
        assertEquals(listOf("walking", "guitar"), demoInterestsToAdd(listOf(" READING ", "chess")))
    }

    @Test
    fun clearRemovesEverythingSeeded() = runBlocking {
        demo.loadDemoData()

        demo.clearDemoData()

        assertTrue(tasks().isEmpty())
        assertTrue(completions().isEmpty())
        assertTrue(database.settingsDao().observeInterests().first().isEmpty())
        assertTrue(database.streakDao().observeCheckIns().first().isEmpty())
    }

    @Test
    fun clearKeepsWhatTheUserCreated() = runBlocking {
        val taskDao = database.taskDao()
        val userTask = taskDao.insertTask(TaskEntity(title = "My own task", durationMinutes = 5, place = null, createdAtMillis = 1))
        taskDao.insertCompletion(TaskCompletionEntity(taskId = userTask, completedAtMillis = 1_000, verification = CompletionVerification.MANUAL))
        database.settingsDao().insertInterest(InterestEntity(name = "reading"))
        database.settingsDao().insertInterest(InterestEntity(name = "chess"))
        val userCheckIn = WeeklyCheckInEntity(currentMonday.minusWeeks(1).toString(), 1, 2, 3, 4, 5, "my plan", 5)
        database.streakDao().upsertCheckIn(userCheckIn)
        demo.loadDemoData()
        assertEquals(6, tasks().size)

        demo.clearDemoData()

        assertEquals(listOf("My own task"), tasks().map { it.title })
        assertEquals(listOf(1_000L), completions().map { it.completedAtMillis })
        assertEquals(listOf("chess", "reading"), database.settingsDao().observeInterests().first().map { it.name })
        assertEquals(listOf(userCheckIn), database.streakDao().observeCheckIns().first())
    }

    @Test
    fun clearKeepsACompletionTheUserAddedToASeededTask() = runBlocking {
        demo.loadDemoData()
        val seededTask = tasks().first()
        database.taskDao().insertCompletion(
            TaskCompletionEntity(taskId = seededTask.id, completedAtMillis = 9_000, verification = CompletionVerification.MANUAL),
        )

        demo.clearDemoData()

        assertEquals(listOf(9_000L), completions().map { it.completedAtMillis })
        assertFalse(database.taskDao().observeActiveTasks().first().any { it.id == seededTask.id })
    }

    @Test
    fun thePresentersOwnTaskIsOfferedOverTheSeededOnes() = runBlocking {
        val tasks = TasksRepository(database.taskDao(), clock)
        tasks.addTask("Water the plants", durationMinutes = 5)

        demo.loadDemoData()

        assertEquals(listOf("Water the plants"), activeTasksOrPlaceholders(tasks, Instant.EPOCH).map { it.title })
    }
}
