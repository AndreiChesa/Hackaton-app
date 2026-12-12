package com.example.wellness_phone.viewmodel

import com.example.wellness_phone.data.TaskCompletionEntity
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

    private lateinit var repository: FakeQuestRepository
    private lateinit var locationProvider: FakeLocationProvider

    private fun TestScope.createViewModel(
        repo: FakeQuestRepository = FakeQuestRepository(),
        location: FakeLocationProvider = FakeLocationProvider(),
        clock: Clock = SchedulerClock(testScheduler),
        isDebugBuild: Boolean = false,
    ): MapViewModel {
        repository = repo
        locationProvider = location
        val vm = MapViewModel(repo, location, clock, isDebugBuild = isDebugBuild)
        runCurrent()
        return vm
    }

    @Test
    fun `quests load on startup without requesting GPS`() = runTest {
        val vm = createViewModel()

        assertFalse(vm.uiState.value.isLoading)
        assertEquals(ClujGymsFallback.gyms.size, vm.uiState.value.quests.size)
        assertEquals(0, locationProvider.requestCount)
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
        val vm = createViewModel(repo = repo)

        assertTrue(vm.uiState.value.loadFailed)
        assertNotNull(vm.uiState.value.message)
    }

    @Test
    fun `fallback catalog shows notice message`() = runTest {
        val repo = FakeQuestRepository(
            QuestCatalog(ClujGymsFallback.gyms, QuestSource.LOCAL_FALLBACK, FallbackReason.REQUEST_FAILED),
        )
        val vm = createViewModel(repo = repo)

        assertEquals(QuestSource.LOCAL_FALLBACK, vm.uiState.value.questSource)
        assertNotNull(vm.uiState.value.message)
    }

    @Test
    fun `invalid coordinates from repository are filtered out`() = runTest {
        val bad = Quest("bad", "Bad", "", 99.0, 23.0)
        val repo = FakeQuestRepository(QuestCatalog(listOf(gheorgheni, bad), QuestSource.AZURE_MAPS))
        val vm = createViewModel(repo = repo)

        assertEquals(listOf(gheorgheni), vm.uiState.value.quests)
    }

    @Test
    fun `Im here completes quest when fix is fresh, accurate, and within 150 m`() = runTest {
        val vm = createViewModel()
        vm.onLocationPermissionResult(true)
        val near = GeoPoint(gheorgheni.latitude + 120.0 * degreesPerMeter, gheorgheni.longitude)
        locationProvider.setFix(point = near, accuracyMeters = 25f, ageMillis = 2_000L)

        vm.onImHereClicked(gheorgheni.id)
        advanceUntilIdle()

        assertEquals(1, locationProvider.requestCount)
        assertTrue(vm.uiState.value.quests.first { it.id == gheorgheni.id }.isCompleted)
        assertEquals(TaskCompletionEntity.VERIFICATION_IM_HERE, repository.completedVerifications[gheorgheni.id])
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

        assertTrue(vm.uiState.value.quests.first { it.id == gheorgheni.id }.isCompleted)
    }

    @Test
    fun `Im here rejects fix outside 150 m`() = runTest {
        val vm = createViewModel()
        vm.onLocationPermissionResult(true)
        locationProvider.setFix(point = awayFromGyms, accuracyMeters = 15f, ageMillis = 1_000L)

        vm.onImHereClicked(gheorgheni.id)
        advanceUntilIdle()

        assertFalse(vm.uiState.value.quests.first { it.id == gheorgheni.id }.isCompleted)
        assertTrue(vm.uiState.value.message!!.contains("150 m"))
    }

    @Test
    fun `Im here rejects stale fix older than 1 minute`() = runTest {
        val vm = createViewModel()
        vm.onLocationPermissionResult(true)
        locationProvider.setFix(point = atGheorgheni, accuracyMeters = 10f, ageMillis = 61_000L)

        vm.onImHereClicked(gheorgheni.id)
        advanceUntilIdle()

        assertFalse(vm.uiState.value.quests.first { it.id == gheorgheni.id }.isCompleted)
        assertTrue(vm.uiState.value.message!!.contains("too old"))
    }

    @Test
    fun `Im here rejects inaccurate fix worse than 100 m`() = runTest {
        val vm = createViewModel()
        vm.onLocationPermissionResult(true)
        locationProvider.setFix(point = atGheorgheni, accuracyMeters = 120f, ageMillis = 1_000L)

        vm.onImHereClicked(gheorgheni.id)
        advanceUntilIdle()

        assertFalse(vm.uiState.value.quests.first { it.id == gheorgheni.id }.isCompleted)
        assertTrue(vm.uiState.value.message!!.contains("120 m"))
    }

    @Test
    fun `Im here rejects missing accuracy without printing huge numbers`() = runTest {
        val vm = createViewModel()
        vm.onLocationPermissionResult(true)
        locationProvider.setFix(point = atGheorgheni, accuracyMeters = null, ageMillis = 1_000L)

        vm.onImHereClicked(gheorgheni.id)
        advanceUntilIdle()

        assertFalse(vm.uiState.value.quests.first { it.id == gheorgheni.id }.isCompleted)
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

        // Advance 5 seconds, then hide map -> dwell must clear and NEVER complete after 10s
        advanceTimeBy(5_000)
        runCurrent()
        vm.onMapVisibilityChanged(false)
        assertNull(vm.uiState.value.dwell)

        advanceTimeBy(20_000)
        runCurrent()
        assertFalse(vm.uiState.value.quests.first { it.id == gheorgheni.id }.isCompleted)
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

        assertTrue(vm.uiState.value.quests.first { it.id == gheorgheni.id }.isCompleted)
        assertEquals(TaskCompletionEntity.VERIFICATION_DWELL_DEBUG, repository.completedVerifications[gheorgheni.id])
    }

    @Test
    fun `focusOnQuest selects quest and sets cameraFocus`() = runTest {
        val vm = createViewModel()

        vm.focusOnQuest(gheorgheni.id)

        assertEquals(gheorgheni.id, vm.uiState.value.selectedQuestId)
        assertEquals(atGheorgheni, vm.uiState.value.cameraFocus?.target)

        vm.onCameraFocusHandled()
        assertNull(vm.uiState.value.cameraFocus)
    }
}
