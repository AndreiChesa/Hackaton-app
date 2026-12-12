package com.example.wellness_phone.nudge

import com.example.wellness_phone.data.AppDatabase
import com.example.wellness_phone.data.CompletionVerification
import com.example.wellness_phone.data.TEST_CLOCK
import com.example.wellness_phone.data.TaskSource
import com.example.wellness_phone.data.TasksRepository
import com.example.wellness_phone.data.inMemoryDatabase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.Instant

@RunWith(RobolectricTestRunner::class)
class ActiveTasksTest {

    private lateinit var database: AppDatabase
    private lateinit var tasks: TasksRepository

    @Before
    fun setUp() {
        database = inMemoryDatabase()
        tasks = TasksRepository(database.taskDao(), TEST_CLOCK)
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun noTasksGivesThePlaceholders() = runBlocking {
        assertEquals(PLACEHOLDER_TASKS, activeTasksOrPlaceholders(tasks, Instant.EPOCH))
    }

    @Test
    fun noTasksOffersThePlacesFromTheLastMapVisit() = runBlocking {
        val offered = activeTasksOrPlaceholders(tasks, Instant.EPOCH) { listOf("Bianco Milano", "Central Park") }

        assertEquals(
            listOf("Go to Bianco Milano" to PLACE_VISIT_MINUTES, "Go to Central Park" to PLACE_VISIT_MINUTES),
            offered.map { it.title to it.minutes },
        )
        assertTrue(offered.all { it.taskId == null })
    }

    @Test
    fun theUsersOwnTasksComeBeforeAnyPlace() = runBlocking {
        tasks.addTask("Water the plants", durationMinutes = 5)

        val offered = activeTasksOrPlaceholders(tasks, Instant.EPOCH) { listOf("Bianco Milano") }

        assertEquals(listOf("Water the plants"), offered.map { it.title })
    }

    @Test
    fun placeholdersArePlainToDoTitles() {
        assertEquals(listOf("Go for a walk", "Read 10 pages", "Call a friend"), PLACEHOLDER_TASKS.map { it.title })
    }

    @Test
    fun activeTasksReplaceThePlaceholdersAndArchivedOnesAreLeftOut() = runBlocking {
        tasks.addTask("Water the plants", durationMinutes = 5)
        val archived = tasks.addTask("Old task", durationMinutes = 30)
        tasks.addTask("Practice guitar", durationMinutes = 15)
        tasks.archiveTask(archived)

        assertEquals(
            listOf("Water the plants" to 5, "Practice guitar" to 15),
            activeTasksOrPlaceholders(tasks, Instant.EPOCH).map { it.title to it.minutes },
        )
    }

    @Test
    fun pauseScreensRotateThroughTheRealTasks() = runBlocking {
        tasks.addTask("Water the plants", durationMinutes = 5)
        tasks.addTask("Practice guitar", durationMinutes = 15)
        val offered = activeTasksOrPlaceholders(tasks, Instant.EPOCH)

        assertEquals(listOf("Water the plants", "Practice guitar", "Water the plants"), (0L..2L).map { pickTask(offered, it)?.title })
    }

    @Test
    fun offeringATaskDoesNotCompleteIt() = runBlocking {
        val id = tasks.addTask("Water the plants", durationMinutes = 5)

        pickTask(activeTasksOrPlaceholders(tasks, Instant.EPOCH), nudgeId = 0)

        assertEquals(listOf(id), tasks.observeActiveTasks().first().map { it.id })
        assertEquals(emptyList<Any>(), tasks.observeCompletionsSince(Instant.EPOCH).first())
    }

    @Test
    fun aTaskDoneTodayIsNotOfferedAgain() = runBlocking {
        val walk = tasks.addTask("Water the plants", durationMinutes = 5)
        val guitar = tasks.addTask("Practice guitar", durationMinutes = 15)
        tasks.completeTask(walk, CompletionVerification.MANUAL)

        val offered = activeTasksOrPlaceholders(tasks, doneSince = TEST_CLOCK.instant().minusSeconds(60))

        assertEquals(listOf(NudgeTask("Practice guitar", 15, guitar)), offered)
    }

    @Test
    fun taskDoneOnAnEarlierDayIsOfferedAgain() = runBlocking {
        val walk = tasks.addTask("Water the plants", durationMinutes = 5)
        tasks.completeTask(walk, CompletionVerification.MANUAL)

        val offered = activeTasksOrPlaceholders(tasks, doneSince = TEST_CLOCK.instant().plusSeconds(60))

        assertEquals(listOf(walk), offered.map { it.taskId })
    }

    @Test
    fun allTasksDoneTodayOffersNothingInsteadOfPlaceholders() = runBlocking {
        val walk = tasks.addTask("Water the plants", durationMinutes = 5)
        tasks.completeTask(walk, CompletionVerification.MANUAL)

        assertEquals(emptyList<NudgeTask>(), activeTasksOrPlaceholders(tasks, Instant.EPOCH))
    }

    @Test
    fun placeholdersHaveNoTaskIdSoTheyAreAddedWhenChosen() {
        assertTrue(PLACEHOLDER_TASKS.all { it.taskId == null })
    }

    @Test
    fun ownTasksAreOfferedBeforeSuggestedOnesAndRotate() = runBlocking {
        tasks.addTask("Stretch", durationMinutes = 10, source = TaskSource.SUGGESTED)
        tasks.addTask("Water the plants", durationMinutes = 5)
        tasks.addTask("Practice guitar", durationMinutes = 15)
        val offered = activeTasksOrPlaceholders(tasks, Instant.EPOCH)

        assertEquals(listOf("Water the plants", "Practice guitar"), (0L..1L).map { pickTask(offered, it)?.title })
    }

    @Test
    fun suggestedTasksAreOfferedWhenNoOwnTaskIsOpen() = runBlocking {
        val own = tasks.addTask("Water the plants", durationMinutes = 5)
        tasks.addTask("Stretch", durationMinutes = 10, source = TaskSource.SUGGESTED)
        tasks.completeTask(own, CompletionVerification.MANUAL)

        assertEquals(listOf("Stretch"), activeTasksOrPlaceholders(tasks, Instant.EPOCH).map { it.title })
    }
}
