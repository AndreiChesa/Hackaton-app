package com.example.wellness_phone.viewmodel

import com.example.wellness_phone.data.model.FallbackReason
import com.example.wellness_phone.data.model.GeoPoint
import com.example.wellness_phone.data.model.Quest
import com.example.wellness_phone.data.model.QuestCatalog
import com.example.wellness_phone.data.model.QuestSource
import com.example.wellness_phone.data.repository.ClujGymsFallback
import com.example.wellness_phone.util.DwellMode
import com.example.wellness_phone.util.EARTH_RADIUS_METERS
import kotlinx.coroutines.ExperimentalCoroutinesApi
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
import java.time.Instant
import java.time.ZoneOffset

@OptIn(ExperimentalCoroutinesApi::class)
class MapViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val locationProvider = FakeLocationProvider()
    private val repository = FakeQuestRepository()

    private val gheorgheni = ClujGymsFallback.gyms[0]
    private val dorobanti = ClujGymsFallback.gyms[1]
    private val realMillis = DwellMode.REAL.requiredMillis
    private val demoMillis = DwellMode.DEMO.requiredMillis

    private val degreesPerMeter = 180.0 / (Math.PI * EARTH_RADIUS_METERS)
    private fun Quest.metersNorth(meters: Double) = GeoPoint(latitude + meters * degreesPerMeter, longitude)

    /** Ceasul ViewModel-ului e timpul virtual al testului, ca `advanceTimeBy` să miște cronometrul. */
    private fun TestScope.createViewModel(repo: FakeQuestRepository = repository): MapViewModel =
        MapViewModel(repo, locationProvider, clock = SchedulerClock(testScheduler)).also { advanceUntilIdle() }

    private fun TestScope.startTracking(viewModel: MapViewModel) {
        viewModel.onScreenVisibilityChanged(true)
        viewModel.onLocationPermissionResult(granted = true)
        runCurrent()
    }

    private fun TestScope.moveTo(point: GeoPoint) {
        locationProvider.send(point)
        runCurrent()
    }

    /** Avansează timpul și rulează tick-ul care cade exact la final. */
    private fun TestScope.passTime(millis: Long) {
        advanceTimeBy(millis)
        runCurrent()
    }

    private fun MapViewModel.state() = uiState.value
    private fun MapViewModel.quest(id: String) = state().quests.first { it.id == id }

    // --- Încărcarea sălilor ---

    @Test
    fun `starts in loading state`() {
        assertTrue(MapViewModel(repository, locationProvider, Clock.systemUTC()).state().isLoading)
    }

    @Test
    fun `loads the 18 GYM gyms on start`() = runTest {
        val viewModel = createViewModel()

        with(viewModel.state()) {
            assertEquals(ClujGymsFallback.gyms.size, quests.size)
            assertEquals(QuestSource.AZURE_MAPS, questSource)
            assertFalse(isLoading)
            assertFalse(loadFailed)
            assertNull(message)
        }
    }

    @Test
    fun `local fallback is announced with a message`() = runTest {
        repository.catalog = QuestCatalog(ClujGymsFallback.gyms, QuestSource.LOCAL_FALLBACK, FallbackReason.REQUEST_FAILED)

        val viewModel = createViewModel()

        assertEquals(QuestSource.LOCAL_FALLBACK, viewModel.state().questSource)
        assertTrue(viewModel.state().message!!.contains("local"))
    }

    @Test
    fun `missing API key is explained to the user`() = runTest {
        repository.catalog = QuestCatalog(ClujGymsFallback.gyms, QuestSource.LOCAL_FALLBACK, FallbackReason.MISSING_API_KEY)

        val viewModel = createViewModel()

        assertTrue(viewModel.state().message!!.contains("AZURE_MAPS_KEY"))
        assertEquals(ClujGymsFallback.gyms.size, viewModel.state().quests.size)
    }

    @Test
    fun `repository failure sets loadFailed and an error message`() = runTest {
        repository.getQuestsFailure = IOException("offline")

        val viewModel = createViewModel()

        with(viewModel.state()) {
            assertTrue(quests.isEmpty())
            assertFalse(isLoading)
            assertTrue(loadFailed)
            assertNotNull(message)
        }
    }

    @Test
    fun `retry after a failure loads the gyms`() = runTest {
        repository.getQuestsFailure = IOException("offline")
        val viewModel = createViewModel()

        repository.getQuestsFailure = null
        viewModel.loadQuests()
        advanceUntilIdle()

        assertFalse(viewModel.state().loadFailed)
        assertEquals(ClujGymsFallback.gyms.size, viewModel.state().quests.size)
    }

    @Test
    fun `gyms with invalid coordinates are skipped`() = runTest {
        val broken = gheorgheni.copy(id = "broken", latitude = 120.0)
        repository.catalog = QuestCatalog(listOf(broken, dorobanti), QuestSource.AZURE_MAPS)

        val viewModel = createViewModel()

        assertEquals(listOf(dorobanti.id), viewModel.state().quests.map { it.id })
        assertNotNull(viewModel.state().message)
    }

    // --- Selecție și centrare ---

    @Test
    fun `selecting a pin exposes the selected gym`() = runTest {
        val viewModel = createViewModel()

        viewModel.onQuestSelected(dorobanti.id)

        assertEquals(dorobanti.id, viewModel.state().selectedQuest?.id)
    }

    @Test
    fun `selecting an unknown id clears the selection and shows a message`() = runTest {
        val viewModel = createViewModel()
        viewModel.onQuestSelected(dorobanti.id)

        viewModel.onQuestSelected("nu-exista")

        assertNull(viewModel.state().selectedQuestId)
        assertNotNull(viewModel.state().message)
    }

    @Test
    fun `dismissing the sheet clears the selection`() = runTest {
        val viewModel = createViewModel()
        viewModel.onQuestSelected(dorobanti.id)

        viewModel.onQuestDismissed()

        assertNull(viewModel.state().selectedQuest)
    }

    @Test
    fun `focusing a task selects it and asks the map to center on it`() = runTest {
        val viewModel = createViewModel()

        viewModel.focusOnQuest(dorobanti.id)

        assertEquals(dorobanti.id, viewModel.state().selectedQuestId)
        assertEquals(GeoPoint(dorobanti.latitude, dorobanti.longitude), viewModel.state().cameraFocus!!.target)
    }

    @Test
    fun `focusing the same task twice creates a new camera request`() = runTest {
        val viewModel = createViewModel()
        viewModel.focusOnQuest(dorobanti.id)
        val first = viewModel.state().cameraFocus!!
        viewModel.onCameraFocusHandled()

        viewModel.focusOnQuest(dorobanti.id)

        assertTrue(viewModel.state().cameraFocus!!.token != first.token)
    }

    @Test
    fun `onCameraFocusHandled clears the camera request but keeps the selection`() = runTest {
        val viewModel = createViewModel()
        viewModel.focusOnQuest(dorobanti.id)

        viewModel.onCameraFocusHandled()

        assertNull(viewModel.state().cameraFocus)
        assertEquals(dorobanti.id, viewModel.state().selectedQuestId)
    }

    @Test
    fun `focusing an unknown task shows a message and does not move the camera`() = runTest {
        val viewModel = createViewModel()

        viewModel.focusOnQuest("nu-exista")

        assertNull(viewModel.state().cameraFocus)
        assertNotNull(viewModel.state().message)
    }

    // --- Locație ---

    @Test
    fun `granted permission tracks the user location and computes the distance`() = runTest {
        val viewModel = createViewModel()
        startTracking(viewModel)
        viewModel.onQuestSelected(dorobanti.id)

        moveTo(dorobanti.metersNorth(300.0))

        assertEquals(300.0, viewModel.state().distanceToSelectedMeters!!, 1.0)
        assertFalse(viewModel.state().isUserAtSelectedQuest)
    }

    @Test
    fun `denied permission shows a message and never starts GPS`() = runTest {
        val viewModel = createViewModel()
        viewModel.onScreenVisibilityChanged(true)

        viewModel.onLocationPermissionResult(granted = false)
        advanceUntilIdle()

        assertEquals(LocationPermissionStatus.DENIED, viewModel.state().locationPermission)
        assertEquals(0, locationProvider.activeCollectors)
        assertNotNull(viewModel.state().message)
    }

    @Test
    fun `GPS stops when the screen is hidden and resumes when visible`() = runTest {
        val viewModel = createViewModel()
        startTracking(viewModel)
        assertEquals(1, locationProvider.activeCollectors)

        viewModel.onScreenVisibilityChanged(false)
        runCurrent()
        assertEquals(0, locationProvider.activeCollectors)

        viewModel.onScreenVisibilityChanged(true)
        runCurrent()
        assertEquals(1, locationProvider.activeCollectors)
    }

    @Test
    fun `GPS error shows a message instead of crashing`() = runTest {
        locationProvider.failWith = SecurityException("no permission")
        val viewModel = createViewModel()

        startTracking(viewModel)

        assertNull(viewModel.state().userLocation)
        assertNotNull(viewModel.state().message)
    }

    @Test
    fun `invalid GPS fixes are ignored`() = runTest {
        val viewModel = createViewModel()
        startTracking(viewModel)

        moveTo(GeoPoint(latitude = 200.0, longitude = 23.6))

        assertNull(viewModel.state().userLocation)
    }

    // --- Dwell timer: pornire, completare, resetare ---

    @Test
    fun `entering 100 m of a gym starts the timer`() = runTest {
        val viewModel = createViewModel()
        startTracking(viewModel)

        moveTo(gheorgheni.metersNorth(60.0))

        val dwell = viewModel.state().dwell!!
        assertEquals(gheorgheni.id, dwell.questId)
        assertEquals(0L, dwell.elapsedMillis)
        assertEquals(realMillis, dwell.requiredMillis)
        assertEquals(QuestStatus.IN_PROGRESS, viewModel.state().statusOf(gheorgheni))
    }

    @Test
    fun `timer counts while the user stays and is shown in the task list`() = runTest {
        val viewModel = createViewModel()
        startTracking(viewModel)
        moveTo(gheorgheni.metersNorth(20.0))

        passTime(65_000)

        assertEquals(65_000L, viewModel.state().dwell!!.elapsedMillis)
        assertEquals("01:05", viewModel.state().dwell!!.elapsedLabel)
        val task = viewModel.state().tasks.first()
        assertEquals(gheorgheni.id, task.quest.id)
        assertEquals(QuestStatus.IN_PROGRESS, task.status)
        assertEquals(65_000L, task.dwellElapsedMillis)
    }

    @Test
    fun `timer reads time only from the injected clock`() = runTest {
        val frozenClock = Clock.fixed(Instant.parse("2026-12-12T18:00:00Z"), ZoneOffset.UTC)
        val viewModel = MapViewModel(repository, locationProvider, frozenClock).also { advanceUntilIdle() }
        startTracking(viewModel)
        moveTo(gheorgheni.metersNorth(20.0))

        passTime(realMillis)

        assertEquals(0L, viewModel.state().dwell!!.elapsedMillis)
        assertFalse(viewModel.quest(gheorgheni.id).isCompleted)
        // Cu ceasul oprit sala nu se completează niciodată: plecăm, altfel runTest rulează la nesfârșit ticker-ul.
        moveTo(gheorgheni.metersNorth(500.0))
    }

    @Test
    fun `gym further than 100 m does not start the timer`() = runTest {
        val viewModel = createViewModel()
        startTracking(viewModel)

        moveTo(gheorgheni.metersNorth(150.0))

        assertNull(viewModel.state().dwell)
        assertEquals(QuestStatus.ACTIVE, viewModel.state().statusOf(gheorgheni))
    }

    @Test
    fun `staying 15 minutes completes the gym automatically`() = runTest {
        val viewModel = createViewModel()
        startTracking(viewModel)
        moveTo(gheorgheni.metersNorth(30.0))

        passTime(realMillis - 1_000)
        assertFalse(viewModel.quest(gheorgheni.id).isCompleted)

        passTime(1_000)

        assertTrue(viewModel.quest(gheorgheni.id).isCompleted)
        assertEquals(listOf(gheorgheni.id), repository.completedIds)
        assertNull(viewModel.state().dwell)
        assertEquals(1, viewModel.state().completedCount)
        assertEquals(QuestStatus.COMPLETED, viewModel.state().statusOf(viewModel.quest(gheorgheni.id)))
        assertTrue(viewModel.state().message!!.contains("completat"))
    }

    @Test
    fun `leaving before the end stops and resets the timer`() = runTest {
        val viewModel = createViewModel()
        startTracking(viewModel)
        moveTo(gheorgheni.metersNorth(30.0))
        passTime(10 * 60_000L)

        moveTo(gheorgheni.metersNorth(300.0))
        passTime(10 * 60_000L)

        assertNull(viewModel.state().dwell)
        assertFalse(viewModel.quest(gheorgheni.id).isCompleted)

        moveTo(gheorgheni.metersNorth(30.0))
        assertEquals(0L, viewModel.state().dwell!!.elapsedMillis) // pornește de la zero
    }

    @Test
    fun `a completed gym does not start the timer again`() = runTest {
        repository.completedIds += gheorgheni.id
        val viewModel = createViewModel()
        startTracking(viewModel)

        moveTo(gheorgheni.metersNorth(10.0))
        passTime(realMillis)

        assertNull(viewModel.state().dwell)
        assertEquals(listOf(gheorgheni.id), repository.completedIds)
    }

    @Test
    fun `after completing one gym, walking into another starts a new timer`() = runTest {
        val viewModel = createViewModel()
        startTracking(viewModel)
        viewModel.onDwellModeToggled() // Demo
        moveTo(gheorgheni.metersNorth(10.0))
        passTime(demoMillis)

        moveTo(dorobanti.metersNorth(10.0))

        assertEquals(dorobanti.id, viewModel.state().dwell!!.questId)
        assertEquals(0L, viewModel.state().dwell!!.elapsedMillis)
    }

    @Test
    fun `completion failure shows a message and the timer restarts on the next fix`() = runTest {
        repository.completeFailure = IOException("disk")
        val viewModel = createViewModel()
        startTracking(viewModel)
        viewModel.onDwellModeToggled()
        moveTo(gheorgheni.metersNorth(10.0))

        passTime(demoMillis)

        assertFalse(viewModel.quest(gheorgheni.id).isCompleted)
        assertNull(viewModel.state().dwell)
        assertNotNull(viewModel.state().message)

        repository.completeFailure = null
        moveTo(gheorgheni.metersNorth(12.0))
        assertEquals(0L, viewModel.state().dwell!!.elapsedMillis)
    }

    @Test
    fun `revoking the location permission stops the timer`() = runTest {
        val viewModel = createViewModel()
        startTracking(viewModel)
        moveTo(gheorgheni.metersNorth(10.0))

        viewModel.onLocationPermissionResult(granted = false)

        assertNull(viewModel.state().dwell)
        passTime(realMillis)
        assertFalse(viewModel.quest(gheorgheni.id).isCompleted)
    }

    // --- Demo Mode ---

    @Test
    fun `real mode is the default`() = runTest {
        assertEquals(DwellMode.REAL, createViewModel().state().dwellMode)
    }

    @Test
    fun `demo mode completes the gym after 10 seconds`() = runTest {
        val viewModel = createViewModel()
        startTracking(viewModel)
        viewModel.onDwellModeToggled()
        moveTo(gheorgheni.metersNorth(40.0))

        assertEquals(demoMillis, viewModel.state().dwell!!.requiredMillis)
        passTime(9_000)
        assertFalse(viewModel.quest(gheorgheni.id).isCompleted)

        passTime(1_000)

        assertTrue(viewModel.quest(gheorgheni.id).isCompleted)
        assertTrue(viewModel.state().message!!.contains("10 secunde"))
    }

    @Test
    fun `switching to demo mid-session completes at once if 10 seconds already passed`() = runTest {
        val viewModel = createViewModel()
        startTracking(viewModel)
        moveTo(gheorgheni.metersNorth(40.0))
        passTime(12_000)
        assertFalse(viewModel.quest(gheorgheni.id).isCompleted)

        viewModel.onDwellModeToggled()
        runCurrent()

        assertEquals(DwellMode.DEMO, viewModel.state().dwellMode)
        assertTrue(viewModel.quest(gheorgheni.id).isCompleted)
    }

    @Test
    fun `switching back to real mode keeps the elapsed time and raises the target`() = runTest {
        val viewModel = createViewModel()
        startTracking(viewModel)
        viewModel.onDwellModeToggled()
        moveTo(gheorgheni.metersNorth(40.0))
        passTime(3_000)

        viewModel.onDwellModeToggled()

        assertEquals(DwellMode.REAL, viewModel.state().dwellMode)
        assertEquals(3_000L, viewModel.state().dwell!!.elapsedMillis)
        assertEquals(realMillis, viewModel.state().dwell!!.requiredMillis)
    }

    // --- Lista de task-uri ---

    @Test
    fun `without location every open gym is active`() = runTest {
        val viewModel = createViewModel()

        assertTrue(viewModel.state().tasks.all { it.status == QuestStatus.ACTIVE && it.distanceMeters == null })
    }

    @Test
    fun `tasks are ordered in progress, then nearest active, then completed`() = runTest {
        repository.completedIds += dorobanti.id
        val viewModel = createViewModel()
        startTracking(viewModel)

        moveTo(gheorgheni.metersNorth(10.0))

        val tasks = viewModel.state().tasks
        assertEquals(gheorgheni.id, tasks.first().quest.id)
        assertEquals(QuestStatus.IN_PROGRESS, tasks.first().status)
        assertEquals(dorobanti.id, tasks.last().quest.id)
        assertEquals(QuestStatus.COMPLETED, tasks.last().status)
        val activeDistances = tasks.filter { it.status == QuestStatus.ACTIVE }.map { it.distanceMeters!! }
        assertEquals(activeDistances.sorted(), activeDistances)
        assertTrue(tasks.filter { it.status != QuestStatus.IN_PROGRESS }.all { it.dwellElapsedMillis == null })
    }

    @Test
    fun `onMessageShown clears the message`() = runTest {
        val viewModel = createViewModel()
        viewModel.onQuestSelected("nu-exista")

        viewModel.onMessageShown()

        assertNull(viewModel.state().message)
    }
}
