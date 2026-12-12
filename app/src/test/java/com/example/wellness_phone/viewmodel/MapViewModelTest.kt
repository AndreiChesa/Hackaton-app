package com.example.wellness_phone.viewmodel

import com.example.wellness_phone.data.CompletionVerification
import com.example.wellness_phone.data.TasksRepository
import com.example.wellness_phone.data.model.FallbackReason
import com.example.wellness_phone.data.model.GeoPoint
import com.example.wellness_phone.data.model.PlaceCategory
import com.example.wellness_phone.data.model.Quest
import com.example.wellness_phone.data.model.QuestCatalog
import com.example.wellness_phone.data.model.QuestSource
import com.example.wellness_phone.data.repository.ClujGymsFallback
import com.example.wellness_phone.detection.usageDayStart
import com.example.wellness_phone.time.MovableClock
import com.example.wellness_phone.util.DwellMode
import com.example.wellness_phone.util.EARTH_RADIUS_METERS
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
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
import java.time.Instant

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
    private lateinit var usageDay: MutableStateFlow<Instant>

    private fun TestScope.createViewModel(
        questRepo: FakeQuestRepository = FakeQuestRepository(),
        location: FakeLocationProvider = FakeLocationProvider(),
        clock: Clock = SchedulerClock(testScheduler),
        demoActive: Boolean = false,
        findPlaces: suspend (GeoPoint) -> List<Quest> = { emptyList() },
        placesEnabled: Boolean = true,
    ): MapViewModel {
        taskDao = FakeTaskDao()
        locationProvider = location
        usageDay = MutableStateFlow(usageDayStart(clock.instant(), clock.zone))
        val tasksRepo = TasksRepository(taskDao, clock)
        val vm = MapViewModel(
            tasksRepo,
            questRepo,
            location,
            clock,
            demoActive = flowOf(demoActive),
            usageDayTicks = usageDay,
            findPlaces = findPlaces,
            placesEnabled = flowOf(placesEnabled),
        )
        runCurrent()
        return vm
    }

    private val bianco = Quest("cafe-1", "Bianco Milano", "Piața Unirii 16, Cluj-Napoca", 46.770019, 23.588536, category = PlaceCategory.CAFE)
    private val centralPark = Quest("park-1", "Central Park", "Parcul Central, Cluj-Napoca", 46.771683, 23.583306, category = PlaceCategory.PARK)

    /** Counts the place searches and remembers the centres they were asked for. */
    private class FakePlaceSearch(private val places: List<Quest>) {
        val centers = mutableListOf<GeoPoint>()
        suspend fun find(center: GeoPoint): List<Quest> {
            centers += center
            return places
        }
    }

    @Test
    fun `places are searched only while the Map is on screen`() = runTest {
        val search = FakePlaceSearch(listOf(bianco, centralPark))
        val vm = createViewModel(findPlaces = search::find)

        vm.onMapCenterChanged(awayFromGyms)
        runCurrent()
        assertTrue(search.centers.isEmpty())

        vm.onMapVisibilityChanged(true)
        runCurrent()
        assertEquals(listOf(awayFromGyms), search.centers)
        assertTrue(vm.uiState.value.quests.any { it.id == bianco.id && it.category == PlaceCategory.CAFE })
        assertEquals(0, locationProvider.requestCount)
    }

    @Test
    fun `the same area is not searched twice, a new area is`() = runTest {
        val search = FakePlaceSearch(listOf(bianco))
        val vm = createViewModel(findPlaces = search::find)
        vm.onMapVisibilityChanged(true)

        vm.onMapCenterChanged(GeoPoint(46.7712, 23.5899))
        vm.onMapCenterChanged(GeoPoint(46.7698, 23.5874)) // rounds to the same 46.77, 23.59 area
        runCurrent()
        assertEquals(1, search.centers.size)

        vm.onMapCenterChanged(atGheorgheni)
        runCurrent()
        assertEquals(2, search.centers.size)
    }

    @Test
    fun `coming back to the Map searches again, so edited interests show`() = runTest {
        val search = FakePlaceSearch(listOf(bianco))
        val vm = createViewModel(findPlaces = search::find)
        vm.onMapCenterChanged(awayFromGyms)

        vm.onMapVisibilityChanged(true)
        runCurrent()
        vm.onMapVisibilityChanged(false)
        vm.onMapVisibilityChanged(true)
        runCurrent()

        assertEquals(2, search.centers.size)
    }

    @Test
    fun `a chip hides its kind of place and keeps the user's own tasks`() = runTest {
        val vm = createViewModel(findPlaces = FakePlaceSearch(listOf(bianco, centralPark))::find)
        vm.onMapVisibilityChanged(true)
        vm.onMapCenterChanged(awayFromGyms)
        vm.addTaskAtPoint("Sketch the square", 30, awayFromGyms)
        runCurrent()
        assertEquals(listOf(PlaceCategory.GYM, PlaceCategory.PARK, PlaceCategory.CAFE), vm.uiState.value.placeCategories)

        vm.onPlaceCategoryToggled(PlaceCategory.CAFE)
        vm.onPlaceCategoryToggled(PlaceCategory.GYM)
        runCurrent()

        val pins = vm.uiState.value.quests
        assertEquals(setOf(PlaceCategory.CAFE, PlaceCategory.GYM), vm.uiState.value.hiddenCategories)
        assertTrue(pins.none { it.category == PlaceCategory.CAFE || it.category == PlaceCategory.GYM })
        assertTrue(pins.any { it.id == centralPark.id })
        assertTrue(pins.any { it.title == "Sketch the square" && it.id.startsWith(USER_TASK_PIN_PREFIX) })

        vm.onPlaceCategoryToggled(PlaceCategory.CAFE)
        runCurrent()
        assertTrue(vm.uiState.value.quests.any { it.id == bianco.id })
    }

    @Test
    fun `with Places off in Profile only the user's own tasks are on the map`() = runTest {
        val vm = createViewModel(findPlaces = FakePlaceSearch(listOf(bianco))::find, placesEnabled = false)
        vm.onMapVisibilityChanged(true)
        vm.onMapCenterChanged(awayFromGyms)
        vm.addTaskAtPoint("Sketch the square", 30, awayFromGyms)
        runCurrent()

        assertEquals(listOf("Sketch the square"), vm.uiState.value.quests.map { it.title })
        assertTrue(vm.uiState.value.placeCategories.isEmpty())
    }

    @Test
    fun `a nearby place becomes a task in one tap`() = runTest {
        val vm = createViewModel(findPlaces = FakePlaceSearch(listOf(bianco))::find)
        vm.onMapVisibilityChanged(true)
        vm.onMapCenterChanged(awayFromGyms)
        runCurrent()

        vm.addPinAsTask(bianco.id)
        runCurrent()

        val task = vm.uiState.value.userTasks.single()
        assertEquals("Bianco Milano", task.title)
        assertEquals(bianco.latitude, task.place!!.latitude, 0.0)
        assertTrue(vm.uiState.value.quests.none { it.id == bianco.id })
        assertEquals("$USER_TASK_PIN_PREFIX${task.id}", vm.uiState.value.selectedQuestId)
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
    fun `undo after a delete brings the task back`() = runTest {
        val vm = createViewModel()
        vm.addPinAsTask(gheorgheni.id)
        runCurrent()
        val task = vm.uiState.value.userTasks.single()

        vm.archiveUserTask(task.id)
        runCurrent()
        assertTrue(vm.uiState.value.userTasks.isEmpty())
        assertEquals(MapMessage.TaskDeleted(task.id, task.title), vm.uiState.value.message)

        vm.restoreUserTask(task.id)
        runCurrent()
        assertEquals(listOf(task), vm.uiState.value.userTasks)
    }

    @Test
    fun `long-press adds a place task at that point, shows its pin and reads no location`() = runTest {
        val vm = createViewModel()
        val spot = GeoPoint(46.7712, 23.6236)

        vm.addTaskAtPoint("  Sketch the old church ", 30, spot)
        runCurrent()

        val task = vm.uiState.value.userTasks.single()
        assertEquals("Sketch the old church", task.title)
        assertEquals(30, task.durationMinutes)
        assertEquals(spot.latitude, task.place!!.latitude, 0.0)
        assertEquals(spot.longitude, task.place!!.longitude, 0.0)
        assertEquals("$USER_TASK_PIN_PREFIX${task.id}", vm.uiState.value.selectedQuestId)
        assertTrue(vm.uiState.value.quests.any { it.id == "$USER_TASK_PIN_PREFIX${task.id}" })
        assertEquals(0, locationProvider.requestCount)
    }

    @Test
    fun `pins get a pictogram category from their source or their name`() = runTest {
        val vm = createViewModel()
        val spot = GeoPoint(46.7712, 23.6236)

        vm.addTaskAtPoint("Sketch the old church", 30, spot)
        vm.addTaskAtPoint("Walk in the park", 30, GeoPoint(46.7600, 23.5800))
        runCurrent()

        val categories = vm.uiState.value.quests.associate { it.title to it.category }
        assertEquals(PlaceCategory.OWN_PIN, categories["Sketch the old church"])
        assertEquals(PlaceCategory.PARK, categories["Walk in the park"])
        assertEquals(PlaceCategory.GYM, categories[gheorgheni.title])
    }

    @Test
    fun `long-press with a blank title adds nothing`() = runTest {
        val vm = createViewModel()

        vm.addTaskAtPoint("   ", 30, GeoPoint(46.77, 23.62))
        runCurrent()

        assertTrue(vm.uiState.value.userTasks.isEmpty())
    }

    @Test
    fun `long-press at invalid coordinates adds nothing and explains why`() = runTest {
        val vm = createViewModel()

        vm.addTaskAtPoint("Walk", 30, GeoPoint(91.0, 23.62))
        vm.addTaskAtPoint("Walk", 30, GeoPoint(46.77, -181.0))
        runCurrent()

        assertTrue(vm.uiState.value.userTasks.isEmpty())
        assertEquals(MapMessage.SpotUnusable, vm.uiState.value.message)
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
        assertEquals(MapMessage.TaskSaved("Leg day"), vm.uiState.value.message)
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
        assertEquals(MapMessage.LoadFailed, vm.uiState.value.message)
        assertTrue(vm.uiState.value.message!!.mapOnly)
    }

    @Test
    fun `fallback catalog shows notice message`() = runTest {
        val repo = FakeQuestRepository(
            QuestCatalog(ClujGymsFallback.gyms, QuestSource.LOCAL_FALLBACK, FallbackReason.REQUEST_FAILED),
        )
        val vm = createViewModel(questRepo = repo)

        assertEquals(QuestSource.LOCAL_FALLBACK, vm.uiState.value.questSource)
        assertEquals(MapMessage.PlacesUnreachable, vm.uiState.value.message)
        assertTrue(vm.uiState.value.message!!.mapOnly)
    }

    @Test
    fun `without a map key the built-in places load silently`() = runTest {
        val repo = FakeQuestRepository(
            QuestCatalog(ClujGymsFallback.gyms, QuestSource.LOCAL_FALLBACK, FallbackReason.MISSING_API_KEY),
        )
        val vm = createViewModel(questRepo = repo)

        assertEquals(ClujGymsFallback.gyms.size, vm.uiState.value.quests.size)
        assertNull(vm.uiState.value.message)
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
        assertEquals(MapMessage.TaskCompleted(gheorgheni.title), vm.uiState.value.sheetStatus)
    }

    @Test
    fun `while the place sheet is open the outcome of Im here is shown in it, not as a snackbar`() = runTest {
        val vm = createViewModel()
        vm.onQuestSelected(gheorgheni.id)
        vm.onLocationPermissionResult(true)
        locationProvider.setFix(point = awayFromGyms, accuracyMeters = 15f, ageMillis = 1_000L)

        vm.onImHereClicked(gheorgheni.id)
        assertTrue(vm.uiState.value.isCheckingLocation)
        advanceUntilIdle()

        assertFalse(vm.uiState.value.isCheckingLocation)
        assertTrue(vm.uiState.value.sheetStatus is MapMessage.TooFar)
        assertNull(vm.uiState.value.message)
    }

    @Test
    fun `a refusal for good while the place sheet is open is shown in the sheet`() = runTest {
        val vm = createViewModel()
        vm.onQuestSelected(gheorgheni.id)

        vm.onLocationPermissionResult(granted = false, blocked = true)

        assertEquals(MapMessage.LocationBlocked, vm.uiState.value.sheetStatus)
        assertNull(vm.uiState.value.message)
    }

    @Test
    fun `allowing location later clears the location is off line in the sheet`() = runTest {
        val vm = createViewModel()
        vm.onQuestSelected(gheorgheni.id)
        vm.onLocationPermissionResult(granted = false, blocked = true)

        vm.onLocationPermissionResult(granted = true)

        assertNull(vm.uiState.value.sheetStatus)
    }

    @Test
    fun `a failed location read while the place sheet is open is shown in the sheet`() = runTest {
        val vm = createViewModel()
        vm.onQuestSelected(gheorgheni.id)
        vm.onLocationPermissionResult(true)
        locationProvider.setFailure(IOException("no fix"))

        vm.onImHereClicked(gheorgheni.id)
        advanceUntilIdle()

        assertEquals(MapMessage.LocationUnavailable, vm.uiState.value.sheetStatus)
        assertNull(vm.uiState.value.message)
    }

    @Test
    fun `the last check is cleared when the sheet opens for a place or the day rolls over`() = runTest {
        val movable = MovableClock(SchedulerClock(testScheduler))
        val vm = createViewModel(clock = movable)
        vm.onQuestSelected(gheorgheni.id)
        vm.onLocationPermissionResult(true)
        locationProvider.setFix(point = awayFromGyms, accuracyMeters = 15f, ageMillis = 1_000L)
        vm.onImHereClicked(gheorgheni.id)
        advanceUntilIdle()
        assertNotNull(vm.uiState.value.sheetStatus)

        vm.onQuestSelected(gheorgheni.id)
        assertNull(vm.uiState.value.sheetStatus)

        vm.onImHereClicked(gheorgheni.id)
        advanceUntilIdle()
        assertNotNull(vm.uiState.value.sheetStatus)
        movable.offset = Duration.ofDays(1)
        usageDay.value = usageDayStart(movable.instant(), movable.zone)
        runCurrent()
        assertNull(vm.uiState.value.sheetStatus)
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
        assertEquals(150, (vm.uiState.value.message as MapMessage.TooFar).radiusMeters)
    }

    @Test
    fun `Im here rejects stale fix older than 1 minute`() = runTest {
        val vm = createViewModel()
        vm.onLocationPermissionResult(true)
        locationProvider.setFix(point = atGheorgheni, accuracyMeters = 10f, ageMillis = 61_000L)

        vm.onImHereClicked(gheorgheni.id)
        advanceUntilIdle()

        assertTrue(taskDao.completions.value.isEmpty())
        assertEquals(MapMessage.FixTooOld, vm.uiState.value.message)
    }

    @Test
    fun `Im here rejects inaccurate fix worse than 100 m`() = runTest {
        val vm = createViewModel()
        vm.onLocationPermissionResult(true)
        locationProvider.setFix(point = atGheorgheni, accuracyMeters = 120f, ageMillis = 1_000L)

        vm.onImHereClicked(gheorgheni.id)
        advanceUntilIdle()

        assertTrue(taskDao.completions.value.isEmpty())
        assertEquals(MapMessage.AccuracyLow(120), vm.uiState.value.message)
    }

    @Test
    fun `Im here rejects missing accuracy without printing huge numbers`() = runTest {
        val vm = createViewModel()
        vm.onLocationPermissionResult(true)
        locationProvider.setFix(point = atGheorgheni, accuracyMeters = null, ageMillis = 1_000L)

        vm.onImHereClicked(gheorgheni.id)
        advanceUntilIdle()

        assertTrue(taskDao.completions.value.isEmpty())
        assertEquals(MapMessage.AccuracyUnknown, vm.uiState.value.message)
    }

    @Test
    fun `Im here without permission does not call location provider`() = runTest {
        val vm = createViewModel()

        vm.onImHereClicked(gheorgheni.id)
        advanceUntilIdle()

        assertEquals(0, locationProvider.requestCount)
        assertEquals(MapMessage.LocationNeeded, vm.uiState.value.message)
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
    fun `dwell tools stay hidden and the toggle is ignored outside demo mode`() = runTest {
        val vm = createViewModel(demoActive = false)

        vm.onDwellModeToggled()

        assertFalse(vm.uiState.value.showDwellTools)
        assertEquals(DwellMode.REAL, vm.uiState.value.dwellMode)
    }

    @Test
    fun `debug dwell stops and clears immediately when map is hidden`() = runTest {
        val vm = createViewModel(demoActive = true)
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
        val vm = createViewModel(demoActive = true)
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

    @Test
    fun `a refusal for good asks for Settings, a plain refusal does not`() = runTest {
        val vm = createViewModel()

        vm.onLocationPermissionResult(granted = false)
        assertEquals(MapMessage.LocationDenied, vm.uiState.value.message)
        assertFalse(vm.uiState.value.message!!.opensSettings)

        vm.onLocationPermissionResult(granted = false, blocked = true)
        assertEquals(MapMessage.LocationBlocked, vm.uiState.value.message)
        assertTrue(vm.uiState.value.message!!.opensSettings)
    }

    @Test
    fun `a double tap on mark done completes the task once`() = runTest {
        val vm = createViewModel()
        vm.addUserTask("Read 10 pages", 15)
        runCurrent()
        val taskId = vm.uiState.value.userTasks.single().id

        vm.completeUserTaskManually(taskId)
        vm.completeUserTaskManually(taskId)
        runCurrent()

        assertEquals(1, taskDao.completions.value.size)
    }

    @Test
    fun `a double tap on add as task adds the place once`() = runTest {
        val vm = createViewModel()

        vm.addPinAsTask(gheorgheni.id)
        vm.addPinAsTask(gheorgheni.id)
        runCurrent()

        assertEquals(1, vm.uiState.value.userTasks.size)
    }

    @Test
    fun `done today clears when the usage day rolls over without any other change`() = runTest {
        val movable = MovableClock(SchedulerClock(testScheduler))
        val vm = createViewModel(clock = movable)
        vm.addUserTask("Read 10 pages", 15)
        runCurrent()
        val taskId = vm.uiState.value.userTasks.single().id
        vm.completeUserTaskManually(taskId)
        runCurrent()
        assertTrue(vm.uiState.value.userTasks.single().isCompleted)

        movable.offset = Duration.ofDays(1)
        usageDay.value = usageDayStart(movable.instant(), movable.zone)
        runCurrent()

        assertFalse(vm.uiState.value.userTasks.single().isCompleted)
    }

    @Test
    fun `place-bound task cannot be completed manually from the tasks tab`() = runTest {
        val vm = createViewModel()
        vm.addPinAsTask(gheorgheni.id)
        runCurrent()
        val taskId = vm.uiState.value.userTasks.single().id

        vm.completeUserTaskManually(taskId)
        runCurrent()

        assertFalse(vm.uiState.value.userTasks.single().isCompleted)
        assertTrue(taskDao.completions.value.isEmpty())
    }
}
