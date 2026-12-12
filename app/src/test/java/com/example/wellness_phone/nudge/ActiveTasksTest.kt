package com.example.wellness_phone.nudge

import com.example.wellness_phone.data.AppDatabase
import com.example.wellness_phone.data.TEST_CLOCK
import com.example.wellness_phone.data.TasksRepository
import com.example.wellness_phone.data.inMemoryDatabase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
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
        assertEquals(PLACEHOLDER_TASKS, activeTasksOrPlaceholders(tasks))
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

        val expected = listOf(NudgeTask("Water the plants", 5), NudgeTask("Practice guitar", 15))
        assertEquals(expected, activeTasksOrPlaceholders(tasks))
    }

    @Test
    fun pauseScreensRotateThroughTheRealTasks() = runBlocking {
        tasks.addTask("Water the plants", durationMinutes = 5)
        tasks.addTask("Practice guitar", durationMinutes = 15)
        val offered = activeTasksOrPlaceholders(tasks)

        assertEquals(listOf("Water the plants", "Practice guitar", "Water the plants"), (0L..2L).map { pickTask(offered, it)?.title })
    }

    @Test
    fun offeringATaskDoesNotCompleteIt() = runBlocking {
        val id = tasks.addTask("Water the plants", durationMinutes = 5)

        pickTask(activeTasksOrPlaceholders(tasks), nudgeId = 0)

        assertEquals(listOf(id), tasks.observeActiveTasks().first().map { it.id })
        assertEquals(emptyList<Any>(), tasks.observeCompletionsSince(Instant.EPOCH).first())
    }
}
