package com.example.wellness_phone.data

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.Instant

@RunWith(RobolectricTestRunner::class)
class TasksRepositoryTest {

    private lateinit var database: AppDatabase
    private lateinit var repository: TasksRepository

    @Before
    fun setUp() {
        database = inMemoryDatabase()
        repository = TasksRepository(database.taskDao(), TEST_CLOCK)
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun addTaskStoresPlaceDurationSourceAndClockTime() = runBlocking {
        val place = TaskPlace("Parc", 44.43, 26.10)
        repository.addTask("Plimbare scurtă", durationMinutes = 20, place = place, source = TaskSource.SUGGESTED)

        val task = repository.observeActiveTasks().first().single()

        assertEquals(place, task.place)
        assertEquals(20, task.durationMinutes)
        assertEquals(TaskSource.SUGGESTED, task.source)
        assertEquals(TEST_NOW.toEpochMilli(), task.createdAtMillis)
    }

    @Test
    fun updateTaskChangesTitleAndDurationButKeepsPlaceAndCompletions() = runBlocking {
        val place = TaskPlace("Parc", 44.43, 26.10)
        val id = repository.addTask("Short walk", durationMinutes = 20, place = place)
        repository.completeTask(id, CompletionVerification.MANUAL)

        repository.updateTask(id, "Long walk", 45)

        val task = repository.observeActiveTasks().first().single()
        assertEquals("Long walk", task.title)
        assertEquals(45, task.durationMinutes)
        assertEquals(place, task.place)
        assertEquals(id, repository.observeCompletionsSince(Instant.EPOCH).first().single().taskId)
    }

    @Test
    fun taskWithoutPlaceIsOwnAndReadsBackNullPlace() = runBlocking {
        repository.addTask("Citește zece pagini", durationMinutes = 15)

        val task = repository.observeActiveTasks().first().single()

        assertNull(task.place)
        assertEquals(TaskSource.OWN, task.source)
    }

    @Test
    fun archivedTasksLeaveTheActiveList() = runBlocking {
        val kept = repository.addTask("Sună un prieten", durationMinutes = 10)
        val archived = repository.addTask("Udă florile", durationMinutes = 5)

        repository.archiveTask(archived)

        assertEquals(listOf(kept), repository.observeActiveTasks().first().map { it.id })
    }

    @Test
    fun aRestoredTaskComesBackWithItsPlace() = runBlocking {
        val place = TaskPlace("Parc", 46.77, 23.59)
        val taskId = repository.addTask("Plimbare", durationMinutes = 20, place = place)
        repository.archiveTask(taskId)

        repository.restoreTask(taskId)

        val task = repository.observeActiveTasks().first().single()
        assertEquals(taskId, task.id)
        assertEquals(place, task.place)
    }

    @Test
    fun completionStoresVerificationAndClockTime() = runBlocking {
        val taskId = repository.addTask("Sală", durationMinutes = 60)

        val completionId = repository.completeTask(taskId, CompletionVerification.IM_HERE)

        val completion = repository.observeCompletionsSince(TEST_NOW).first().single()
        assertEquals(completionId, completion.id)
        assertEquals(CompletionVerification.IM_HERE, completion.verification)
        assertEquals(TEST_NOW.toEpochMilli(), completion.completedAtMillis)
    }

    @Test
    fun completionsSinceFiltersByTime() = runBlocking {
        val taskId = repository.addTask("Întinderi", durationMinutes = 10)
        repository.completeTask(taskId, CompletionVerification.MANUAL)

        assertEquals(1, repository.observeCompletionsSince(TEST_NOW).first().size)
        assertEquals(0, repository.observeCompletionsSince(TEST_NOW.plusSeconds(1)).first().size)
    }

    @Test
    fun addUnlessListedReusesATaskWithTheSameTitleInAnyCase() = runBlocking {
        val walk = repository.addTask("Go for a walk", durationMinutes = 20)

        val id = repository.addUnlessListed("  go for a WALK", durationMinutes = 10, source = TaskSource.SUGGESTED)

        assertEquals(walk, id)
        assertEquals(listOf("Go for a walk"), repository.observeActiveTasks().first().map { it.title })
    }

    @Test
    fun addUnlessListedAddsANewTitle() = runBlocking {
        repository.addTask("Go for a walk", durationMinutes = 20)

        repository.addUnlessListed("Stretch", durationMinutes = 10, source = TaskSource.SUGGESTED)

        assertEquals(listOf("Go for a walk", "Stretch"), repository.observeActiveTasks().first().map { it.title })
    }
}
