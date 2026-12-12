package com.example.wellness_phone.viewmodel

import com.example.wellness_phone.data.CompletionVerification
import com.example.wellness_phone.data.TaskCompletionEntity
import com.example.wellness_phone.data.TaskDao
import com.example.wellness_phone.data.TaskEntity
import com.example.wellness_phone.data.TasksRepository
import com.example.wellness_phone.data.model.FallbackReason
import com.example.wellness_phone.data.model.GeoPoint
import com.example.wellness_phone.data.model.Quest
import com.example.wellness_phone.data.model.QuestCatalog
import com.example.wellness_phone.data.model.QuestSource
import com.example.wellness_phone.data.repository.ClujGymsFallback
import com.example.wellness_phone.time.MovableClock
import com.example.wellness_phone.util.DwellMode
import com.example.wellness_phone.util.EARTH_RADIUS_METERS
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.io.IOException
import java.time.Clock
import java.time.Duration

@OptIn(ExperimentalCoroutinesApi::class)
class MapViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val degreesPerMeter = 180.0 / (Math.PI * EARTH_RADIUS_METERS)
    private val gheorgheni = ClujGymsFallback.gyms.first()
    private val atGheorgheni = GeoPoint(gheorgheni.latitude, gheorgheni.longitude)
    private val awayFromGyms = GeoPoint(46.7694, 23.5899) // Piata Unirii

    private lateinit var taskDao: FakeTaskDao
    private lateinit var locationProvider: FakeLocationProvider

    private fun TestScope.createViewModel(
        questRepo: FakeQuestRepository = FakeQuestRepository(),
        location: FakeLocationProvider = FakeLocationProvider(),
        clock: Clock = SchedulerClock(testScheduler),
        isDebugBuild: Boolean = false,
    ): MapViewModel {
        taskDao = FakeTaskDao()
        locationProvider = location
        val tasksRepo = TasksRepository(taskDao, clock)
        val vm = MapViewModel(tasksRepo, questRepo, location, clock, isDebugBuild = isDebugBuild)
        runCurrent()
        return vm
    }

    @Test
    fun `quests load on startup without requesting GPS`() = runTest {
        val vm = createViewModel()

        assertFalse(vm.uiState.value.isLoading)
        assertEquals(ClujGymsFallback.gyms.size, vm.uiState.value.quests.size)
        assertTrue(vm.uiState.value.userTasks.isEmpty())
        assertEquals(0, locationProvider.requestCount)
    }

    @Test
    fun `user can add, complete manually, and archive own tasks in Room`() = runTest {
        val vm = createViewModel()

        vm.addUserTask("Read 10 pages", 15)
        runCurrent()
        assertEquals(1, vm.uiState.value.userTasks.size)
        val taskId = vm.uiState.value.userTasks.first().id
        assertFalse(vm.uiState.value.userTasks.first().isCompleted)

        vm.completeUserTaskManually(taskId)
        runCurrent()
        assertTrue(vm.uiState.value.userTasks.first().isCompleted)
        assertEquals(CompletionVerification.MANUAL, taskDao.completions.value.first().verification)

        vm.archiveUserTask(taskId)
        runCurrent()
        assertTrue(vm.uiState.value.userTasks.isEmpty())
    }

    @Test
    fun `editing a task saves the trimmed title and duration in Room`() = runTest {
        val vm = createViewModel()
        vm.addPinAsTask(gheorgheni.id)
        runCurrent()
        val task = vm.uiState.value.userTasks.first()

        vm.editUserTask(task.id, "  Leg day  ", 1_000)
        runCurrent()

        val edited = vm.uiState.value.userTasks.single()
        assertEquals("Leg day", edited.title)
        assertEquals(240, edited.durationMinutes)
        assertEquals(task.place, edited.place)
        assertEquals("Saved \"Leg day\".", vm.uiState.value.message)
    }

    @Test
    fun `editing with a blank title or an unknown id changes nothing`() = runTest {
        val vm = createViewModel()
        vm.addUserTask("Read 10 pages", 15)
        runCurrent()
        val task = vm.uiState.value.userTasks.first()

        vm.editUserTask(task.id, "   ", 30)
        vm.editUserTask(task.id + 99, "Walk", 30)
        runCurrent()

        assertEquals("Read 10 pages", vm.uiState.value.userTasks.single().title)
        assertEquals(15, vm.uiState.value.userTasks.single().durationMinutes)
    }

    @Test
    fun `a task completed on an earlier day can be done again today`() = runTest {
        val movable = MovableClock(SchedulerClock(testScheduler))
        val vm = createViewModel(clock = movable)
        vm.addUserTask("Read 10 pages", 15)
        runCurrent()
        val taskId = vm.uiState.value.userTasks.first().id
        vm.completeUserTaskManually(taskId)
        runCurrent()
        assertTrue(vm.uiState.value.userTasks.first().isCompleted)

        movable.offset = Duration.ofDays(1)
        vm.addUserTask("Short walk", 20) // any change re-reads the tasks with the moved clock
        runCurrent()
        assertFalse(vm.uiState.value.userTasks.first { it.id == taskId }.isCompleted)

        vm.completeUserTaskManually(taskId)
        runCurrent()
        assertTrue(vm.uiState.value.userTasks.first { it.id == taskId }.isCompleted)
        assertEquals(2, taskDao.completions.value.count { it.taskId == taskId })
    }

    @Test
    fun `the usage day starts at 04 00, so a 03 00 completion still counts for the evening before`() = runTest {
        val movable = MovableClock(SchedulerClock(testScheduler))
        // Scheduler time 0 is 1970-01-01T00:00Z (UTC clock): move to 03:00, before the 04:00 day start.
        movable.offset = Duration.ofHours(3)
        val vm = createViewModel(clock = movable)
        vm.addUserTask("Read 10 pages", 15)
        runCurrent()
        val taskId = vm.uiState.value.userTasks.first().id
        vm.completeUserTaskManually(taskId)
        runCurrent()

        movable.offset = Duration.ofHours(3).plusMinutes(59)
        vm.addUserTask("Short walk", 20)
        runCurrent()
        assertTrue(vm.uiState.value.userTasks.first { it.id == taskId }.isCompleted)

        movable.offset = Duration.ofHours(4)
        vm.addUserTask("Stretch", 10)
        runCurrent()
        assertFalse(vm.uiState.value.userTasks.first { it.id == taskId }.isCompleted)
    }

    @Test
    fun `addPinAsTask turns a gym pin into a Room task with one tap`() = runTest {
        val vm = createViewModel()

        vm.addPinAsTask(gheorgheni.id)
        runCurrent()

        assertEquals(1, vm.uiState.value.userTasks.size)
        val added = vm.uiState.value.userTasks.first()
        assertEquals(gheorgheni.title, added.title)
        assertNotNull(added.place)
        assertEquals("$USER_TASK_PIN_PREFIX${added.id}", vm.uiState.value.selectedQuestId)
        assertTrue(vm.uiState.value.isSelectedUserTask)
    }

    @Test
    fun `granting permission or showing map never starts continuous GPS`() = runTest {
        val vm = createViewModel()
        vm.onLocationPermissionResult(true)
        vm.onMapVisibilityChanged(true)
        advanceTimeBy(30_000)

        assertEquals(0, locationProvider.requestCount)
    }

    @Test
    fun `load failure sets loadFailed and message`() = runTest {
        val repo = FakeQuestRepository().apply { getQuestsFailure = IOException("boom") }
        val vm = createViewModel(questRepo = repo)

        assertTrue(vm.uiState.value.loadFailed)
        assertNotNull(vm.uiState.value.message)
    }

    @Test
    fun `fallback catalog shows notice message`() = runTest {
        val repo = FakeQuestRepository(
            QuestCatalog(ClujGymsFallback.gyms, QuestSource.LOCAL_FALLBACK, FallbackReason.REQUEST_FAILED),
        )
        val vm = createViewModel(questRepo = repo)

        assertEquals(QuestSource.LOCAL_FALLBACK, vm.uiState.value.questSource)
        assertNotNull(vm.uiState.value.message)
    }

    @Test
    fun `invalid coordinates from repository are filtered out`() = runTest {
        val bad = Quest("bad", "Bad", "", 99.0, 23.0)
        val repo = FakeQuestRepository(QuestCatalog(listOf(gheorgheni, bad), QuestSource.AZURE_MAPS))
        val vm = createViewModel(questRepo = repo)

        assertEquals(listOf(gheorgheni), vm.uiState.value.quests)
    }

    @Test
    fun `Im here completes place task in Room with IM_HERE verification when within 150 m`() = runTest {
        val vm = createViewModel()
        vm.addPinAsTask(gheorgheni.id)
        runCurrent()
        val pinId = vm.uiState.value.selectedQuestId!!

        vm.onLocationPermissionResult(true)
        val near = GeoPoint(gheorgheni.latitude + 120.0 * degreesPerMeter, gheorgheni.longitude)
        locationProvider.setFix(point = near, accuracyMeters = 25f, ageMillis = 2_000L)

        vm.onImHereClicked(pinId)
        advanceUntilIdle()

        assertEquals(1, locationProvider.requestCount)
        assertTrue(vm.uiState.value.userTasks.first().isCompleted)
        assertEquals(CompletionVerification.IM_HERE, taskDao.completions.value.first().verification)
        assertTrue(vm.uiState.value.message!!.contains("completed"))
    }

    @Test
    fun `Im here still works when demo clock is shifted forward by hours`() = runTest {
        val movable = MovableClock(SchedulerClock(testScheduler))
        movable.offset = Duration.ofHours(10)
        val vm = createViewModel(clock = movable)
        vm.onLocationPermissionResult(true)
        locationProvider.setFix(point = atGheorgheni, accuracyMeters = 15f, ageMillis = 500L)

        vm.onImHereClicked(gheorgheni.id)
        advanceUntilIdle()

        assertTrue(vm.uiState.value.userTasks.first().isCompleted)
        assertEquals(CompletionVerification.IM_HERE, taskDao.completions.value.first().verification)
    }

    @Test
    fun `Im here rejects fix outside 150 m`() = runTest {
        val vm = createViewModel()
        vm.onLocationPermissionResult(true)
        locationProvider.setFix(point = awayFromGyms, accuracyMeters = 15f, ageMillis = 1_000L)

        vm.onImHereClicked(gheorgheni.id)
        advanceUntilIdle()

        assertTrue(taskDao.completions.value.isEmpty())
        assertTrue(vm.uiState.value.message!!.contains("150 m"))
    }

    @Test
    fun `Im here rejects stale fix older than 1 minute`() = runTest {
        val vm = createViewModel()
        vm.onLocationPermissionResult(true)
        locationProvider.setFix(point = atGheorgheni, accuracyMeters = 10f, ageMillis = 61_000L)

        vm.onImHereClicked(gheorgheni.id)
        advanceUntilIdle()

        assertTrue(taskDao.completions.value.isEmpty())
        assertTrue(vm.uiState.value.message!!.contains("too old"))
    }

    @Test
    fun `Im here rejects inaccurate fix worse than 100 m`() = runTest {
        val vm = createViewModel()
        vm.onLocationPermissionResult(true)
        locationProvider.setFix(point = atGheorgheni, accuracyMeters = 120f, ageMillis = 1_000L)

        vm.onImHereClicked(gheorgheni.id)
        advanceUntilIdle()

        assertTrue(taskDao.completions.value.isEmpty())
        assertTrue(vm.uiState.value.message!!.contains("120 m"))
    }

    @Test
    fun `Im here rejects missing accuracy without printing huge numbers`() = runTest {
        val vm = createViewModel()
        vm.onLocationPermissionResult(true)
        locationProvider.setFix(point = atGheorgheni, accuracyMeters = null, ageMillis = 1_000L)

        vm.onImHereClicked(gheorgheni.id)
        advanceUntilIdle()

        assertTrue(taskDao.completions.value.isEmpty())
        assertFalse(vm.uiState.value.message!!.contains("2147483647"))
    }

    @Test
    fun `Im here without permission does not call location provider`() = runTest {
        val vm = createViewModel()

        vm.onImHereClicked(gheorgheni.id)
        advanceUntilIdle()

        assertEquals(0, locationProvider.requestCount)
        assertNotNull(vm.uiState.value.message)
    }

    @Test
    fun `recenter reads one fix and focuses camera on user`() = runTest {
        val vm = createViewModel()
        vm.onLocationPermissionResult(true)
        locationProvider.setFix(point = awayFromGyms, accuracyMeters = 20f, ageMillis = 1_000L)

        vm.onRecenterClicked()
        advanceUntilIdle()

        assertEquals(1, locationProvider.requestCount)
        assertEquals(awayFromGyms, vm.uiState.value.userLocation)
        assertEquals(awayFromGyms, vm.uiState.value.cameraFocus?.target)
    }

    @Test
    fun `dwell mode toggle is ignored in release builds`() = runTest {
        val vm = createViewModel(isDebugBuild = false)

        vm.onDwellModeToggled()

        assertFalse(vm.uiState.value.isDebugBuild)
        assertEquals(DwellMode.REAL, vm.uiState.value.dwellMode)
    }

    @Test
    fun `debug dwell stops and clears immediately when map is hidden`() = runTest {
        val vm = createViewModel(isDebugBuild = true)
        vm.onLocationPermissionResult(true)
        vm.onMapVisibilityChanged(true)
        vm.onDwellModeToggled() // DEMO (10s)
        locationProvider.setFix(point = atGheorgheni, accuracyMeters = 10f, ageMillis = 1_000L)

        vm.onRecenterClicked()
        runCurrent()
        assertNotNull(vm.uiState.value.dwell)

        advanceTimeBy(5_000)
        runCurrent()
        vm.onMapVisibilityChanged(false)
        assertNull(vm.uiState.value.dwell)

        advanceTimeBy(20_000)
        runCurrent()
        assertTrue(taskDao.completions.value.isEmpty())
    }

    @Test
    fun `debug dwell completes after 10s when map stays visible`() = runTest {
        val vm = createViewModel(isDebugBuild = true)
        vm.onLocationPermissionResult(true)
        vm.onMapVisibilityChanged(true)
        vm.onDwellModeToggled() // DEMO (10s)
        locationProvider.setFix(point = atGheorgheni, accuracyMeters = 10f, ageMillis = 1_000L)

        vm.onRecenterClicked()
        runCurrent()
        advanceTimeBy(10_000)
        advanceUntilIdle()

        assertEquals(1, taskDao.completions.value.size)
        assertTrue(vm.uiState.value.userTasks.first().isCompleted)
    }

    @Test
    fun `focusOnTask selects place task pin and sets cameraFocus`() = runTest {
        val vm = createViewModel()
        vm.addPinAsTask(gheorgheni.id)
        runCurrent()
        val taskId = vm.uiState.value.userTasks.first().id

        vm.focusOnTask(taskId)

        assertEquals("$USER_TASK_PIN_PREFIX$taskId", vm.uiState.value.selectedQuestId)
        assertEquals(atGheorgheni, vm.uiState.value.cameraFocus?.target)

        vm.onCameraFocusHandled()
        assertNull(vm.uiState.value.cameraFocus)
    }

    private class FakeTaskDao : TaskDao {
        private var nextTaskId = 1L
        private var nextCompletionId = 1L
        private val tasks = MutableStateFlow<List<TaskEntity>>(emptyList())
        val completions = MutableStateFlow<List<TaskCompletionEntity>>(emptyList())

        override suspend fun insertTask(task: TaskEntity): Long {
            val id = nextTaskId++
            tasks.value = tasks.value + task.copy(id = id)
            return id
        }

        override fun observeActiveTasks(): Flow<List<TaskEntity>> =
            tasks.map { list -> list.filter { !it.archived } }

        override suspend fun archiveTask(taskId: Long) {
            tasks.value = tasks.value.map { if (it.id == taskId) it.copy(archived = true) else it }
        }

        override suspend fun updateTask(taskId: Long, title: String, durationMinutes: Int) {
            tasks.value = tasks.value.map {
                if (it.id == taskId) it.copy(title = title, durationMinutes = durationMinutes) else it
            }
        }

        override suspend fun insertCompletion(completion: TaskCompletionEntity): Long {
            val id = nextCompletionId++
            completions.value = completions.value + completion.copy(id = id)
            return id
        }

        override fun observeCompletionsSince(fromMillis: Long): Flow<List<TaskCompletionEntity>> =
            completions.map { list -> list.filter { it.completedAtMillis >= fromMillis } }

        override suspend fun deleteCompletions(ids: List<Long>) {
            completions.value = completions.value.filterNot { it.id in ids }
        }

        override suspend fun archiveTasks(ids: List<Long>) {
            tasks.value = tasks.value.map { if (it.id in ids) it.copy(archived = true) else it }
        }

        override suspend fun deleteTasksWithoutCompletions(ids: List<Long>) {
            val withCompletions = completions.value.map { it.taskId }.toSet()
            tasks.value = tasks.value.filterNot { it.id in ids && it.id !in withCompletions }
        }
    }
}
