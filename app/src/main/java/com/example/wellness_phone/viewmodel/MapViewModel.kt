package com.example.wellness_phone.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.wellness_phone.appContainer
import com.example.wellness_phone.data.CompletionVerification
import com.example.wellness_phone.data.PINNED_PLACE_NAME
import com.example.wellness_phone.data.TaskCompletionEntity
import com.example.wellness_phone.data.TaskEntity
import com.example.wellness_phone.data.TaskPlace
import com.example.wellness_phone.data.TasksRepository
import com.example.wellness_phone.data.location.LocationFix
import com.example.wellness_phone.data.location.LocationProvider
import com.example.wellness_phone.data.model.FallbackReason
import com.example.wellness_phone.data.model.GeoPoint
import com.example.wellness_phone.data.model.PlaceCategory
import com.example.wellness_phone.data.model.placeCategoryOf
import com.example.wellness_phone.data.model.Quest
import com.example.wellness_phone.data.model.QuestCatalog
import com.example.wellness_phone.data.repository.QuestRepository
import com.example.wellness_phone.data.repository.SearchablePlaceCategories
import com.example.wellness_phone.data.repository.roundToArea
import com.example.wellness_phone.detection.usageDayStart
import com.example.wellness_phone.util.DEFAULT_QUEST_RADIUS_METERS
import com.example.wellness_phone.util.DwellMode
import com.example.wellness_phone.util.DwellSession
import com.example.wellness_phone.util.MAX_FIX_ACCURACY_METERS
import com.example.wellness_phone.util.MAX_FIX_AGE_MILLIS
import com.example.wellness_phone.util.distanceInMeters
import com.example.wellness_phone.util.findQuestInRadius
import com.example.wellness_phone.util.isValidCoordinate
import com.example.wellness_phone.util.nextDwellSession
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.time.Clock
import java.time.Instant
import kotlin.math.roundToInt

/**
 * Shared state for the Tasks and Map tabs.
 *
 * Tasks and completions live in Room via [TasksRepository]. Place pins from [QuestRepository]
 * appear on the map and can be turned into a user task with one tap.
 * Location is read strictly on demand (single fix) using monotonic sensor age ([LocationFix.ageMillis]).
 */
class MapViewModel(
    private val tasksRepository: TasksRepository,
    private val questRepository: QuestRepository,
    private val locationProvider: LocationProvider,
    private val clock: Clock,
    // The dwell timer chip is a stage-demo tool: it shows only while demo mode is on.
    private val demoActive: Flow<Boolean> = flowOf(false),
    private val usageDayTicks: Flow<Instant> = usageDayStarts(clock),
    // Places near the map centre that match the user's interests (#38).
    private val findPlaces: suspend (center: GeoPoint) -> List<Quest> = { emptyList() },
    private val placesEnabled: Flow<Boolean> = flowOf(true),
) : ViewModel() {

    private val _uiState = MutableStateFlow(MapUiState())
    val uiState: StateFlow<MapUiState> = _uiState.asStateFlow()

    private val catalogPlaces = MutableStateFlow<List<Quest>>(emptyList())
    private val nearbyPlaces = MutableStateFlow<List<Quest>>(emptyList())
    private val hiddenCategories = MutableStateFlow<Set<PlaceCategory>>(emptySet())
    private var lastMapCenter: GeoPoint? = null
    private var searchedArea: GeoPoint? = null
    private var placesSearchJob: Job? = null

    private var isMapVisible = false
    private var focusToken = 0L
    private var locationRequestJob: Job? = null

    private var dwellSession: DwellSession? = null
    private var dwellTicker: Job? = null
    private val completingIds = mutableSetOf<String>()
    private val markingDoneIds = mutableSetOf<Long>()
    private val addingPlaceIds = mutableSetOf<String>()

    init {
        observeTasksAndPins()
        observePlaceCategories()
        observeDemoMode()
        clearCheckOnNewUsageDay()
        loadQuests()
    }

    // A task counts as done once per usage day (from 04:00), so it can be repeated and the streak can grow.
    // All completions are read and filtered here, so demo time travel works in both directions.
    private fun completedToday(completions: List<TaskCompletionEntity>): Set<Long> {
        val dayStartMillis = usageDayStart(clock.instant(), clock.zone).toEpochMilli()
        return completions.filter { it.completedAtMillis >= dayStartMillis }.map { it.taskId }.toSet()
    }

    private fun observeTasksAndPins() {
        viewModelScope.launch {
            combine(
                tasksRepository.observeActiveTasks(),
                tasksRepository.observeCompletionsSince(Instant.EPOCH),
                shownPlaces(),
                usageDayTicks,
            ) { tasks, completions, places, _ ->
                val completedTaskIds = completedToday(completions)
                val userTasks = tasks.map { task ->
                    UserTaskItem(
                        id = task.id,
                        title = task.title,
                        durationMinutes = task.durationMinutes,
                        place = task.place,
                        isCompleted = task.id in completedTaskIds,
                    )
                }
                userTasks to mergeMapPins(tasks, completedTaskIds, places)
            }.collect { (userTasks, mergedPins) ->
                _uiState.update { state ->
                    state.copy(
                        userTasks = userTasks,
                        quests = mergedPins,
                    )
                }
            }
        }
    }

    // The gyms from #37 and the places near the map area; none when Places is off in Profile.
    private fun allPlaces(): Flow<List<Quest>> =
        combine(catalogPlaces, nearbyPlaces, placesEnabled) { gyms, nearby, enabled ->
            if (enabled) (gyms + nearby).distinctBy { it.id } else emptyList()
        }

    // Minus the categories switched off with the chips.
    private fun shownPlaces(): Flow<List<Quest>> =
        combine(allPlaces(), hiddenCategories) { places, hidden -> places.filter { it.category !in hidden } }

    private fun observePlaceCategories() {
        viewModelScope.launch {
            combine(allPlaces(), hiddenCategories) { places, hidden ->
                places.map { it.category }.filter { it in SearchablePlaceCategories }.distinct().sorted() to hidden
            }.collect { (available, hidden) ->
                _uiState.update { it.copy(placeCategories = available, hiddenCategories = hidden) }
            }
        }
    }

    fun onPlaceCategoryToggled(category: PlaceCategory) {
        hiddenCategories.update { if (category in it) it - category else it + category }
    }

    /** The map settled on [center]: places are searched again only for a new ~1 km area. */
    fun onMapCenterChanged(center: GeoPoint) {
        lastMapCenter = center
        searchPlacesIfNewArea()
    }

    // Only while the Map is on screen, so no search runs from a hidden tab.
    private fun searchPlacesIfNewArea() {
        val center = lastMapCenter ?: return
        if (!isMapVisible) return
        val area = roundToArea(center)
        if (area == searchedArea) return
        searchedArea = area
        placesSearchJob?.cancel()
        placesSearchJob = viewModelScope.launch {
            nearbyPlaces.value = findPlaces(center)
        }
    }

    private fun mergeMapPins(
        tasks: List<TaskEntity>,
        completedTaskIds: Set<Long>,
        places: List<Quest>,
    ): List<Quest> {
        val taskPins = tasks.mapNotNull { task ->
            val place = task.place ?: return@mapNotNull null
            if (!isValidCoordinate(place.latitude, place.longitude)) return@mapNotNull null
            Quest(
                id = "$USER_TASK_PIN_PREFIX${task.id}",
                title = task.title,
                address = if (place.isPinned) "" else place.name,
                latitude = place.latitude,
                longitude = place.longitude,
                isCompleted = task.id in completedTaskIds,
                category = placeCategoryOf(task.title, isOwnTask = true),
            )
        }
        val taskTitles = taskPins.map { it.title.lowercase() }.toSet()
        val remainingPlaces = places
            .filter { it.title.lowercase() !in taskTitles }
            .map { it.copy(category = placeCategoryOf(it.title, it.category)) }
        return taskPins + remainingPlaces
    }

    private fun clearCheckOnNewUsageDay() {
        viewModelScope.launch {
            usageDayTicks.drop(1).collect { _uiState.update { it.copy(sheetStatus = null) } }
        }
    }

    private fun observeDemoMode() {
        viewModelScope.launch {
            demoActive.distinctUntilChanged().collect { active ->
                _uiState.update { it.copy(showDwellTools = active, dwellMode = DwellMode.REAL) }
                evaluateDebugDwell()
            }
        }
    }

    fun loadQuests() {
        _uiState.update { it.copy(isLoading = true, loadFailed = false) }
        viewModelScope.launch {
            questRepository.getQuests()
                .onSuccess(::applyCatalog)
                .onFailure {
                    _uiState.update {
                        it.copy(isLoading = false, loadFailed = true, message = MapMessage.LoadFailed)
                    }
                }
        }
    }

    fun addUserTask(title: String, durationMinutes: Int) {
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty()) return
        val clampedDuration = durationMinutes.coerceIn(1, MAX_TASK_DURATION_MINUTES)
        viewModelScope.launch {
            tasksRepository.addTask(title = cleanTitle, durationMinutes = clampedDuration)
            _uiState.update { it.copy(message = MapMessage.TaskAdded(cleanTitle)) }
        }
    }

    fun editUserTask(taskId: Long, title: String, durationMinutes: Int) {
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty()) return
        if (_uiState.value.userTasks.none { it.id == taskId }) return
        val clampedDuration = durationMinutes.coerceIn(1, MAX_TASK_DURATION_MINUTES)
        viewModelScope.launch {
            tasksRepository.updateTask(taskId, cleanTitle, clampedDuration)
            _uiState.update { it.copy(message = MapMessage.TaskSaved(cleanTitle)) }
        }
    }

    fun completeUserTaskManually(taskId: Long) {
        val task = _uiState.value.userTasks.firstOrNull { it.id == taskId } ?: return
        // Tasks with a place must be completed on the Map tab within the geofence ("I'm here").
        if (task.place != null || task.isCompleted || !markingDoneIds.add(taskId)) return
        viewModelScope.launch {
            try {
                tasksRepository.completeTask(taskId, CompletionVerification.MANUAL)
                _uiState.update { it.copy(message = MapMessage.TaskCompleted(task.title)) }
            } finally {
                markingDoneIds -= taskId
            }
        }
    }

    fun archiveUserTask(taskId: Long) {
        val task = _uiState.value.userTasks.firstOrNull { it.id == taskId } ?: return
        viewModelScope.launch {
            tasksRepository.archiveTask(taskId)
            _uiState.update { it.copy(message = MapMessage.TaskDeleted(taskId, task.title)) }
        }
    }

    fun restoreUserTask(taskId: Long) {
        viewModelScope.launch {
            tasksRepository.restoreTask(taskId)
        }
    }

    /** One-tap turns a map pin into a user task in Room. */
    fun addPinAsTask(questId: String) {
        val quest = _uiState.value.quests.firstOrNull { it.id == questId } ?: return
        if (questId.startsWith(USER_TASK_PIN_PREFIX) || !addingPlaceIds.add(questId)) return
        viewModelScope.launch {
            try {
                val newId = tasksRepository.addTask(
                    title = quest.title,
                    durationMinutes = DEFAULT_PLACE_TASK_MINUTES,
                    place = placeOf(quest),
                )
                _uiState.update {
                    it.copy(selectedQuestId = "$USER_TASK_PIN_PREFIX$newId", message = MapMessage.TaskAdded(quest.title))
                }
            } finally {
                addingPlaceIds -= questId
            }
        }
    }

    // A long-press on the map (#13). Only the map point is stored; no location is read and nothing leaves the phone.
    fun addTaskAtPoint(title: String, durationMinutes: Int, point: GeoPoint) {
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty()) return
        if (!isValidCoordinate(point.latitude, point.longitude)) {
            _uiState.update { it.copy(message = MapMessage.SpotUnusable) }
            return
        }
        val clampedDuration = durationMinutes.coerceIn(1, MAX_TASK_DURATION_MINUTES)
        viewModelScope.launch {
            val newId = tasksRepository.addTask(
                title = cleanTitle,
                durationMinutes = clampedDuration,
                place = TaskPlace(name = PINNED_PLACE_NAME, latitude = point.latitude, longitude = point.longitude),
            )
            _uiState.update {
                it.copy(selectedQuestId = "$USER_TASK_PIN_PREFIX$newId", message = MapMessage.TaskAdded(cleanTitle))
            }
        }
    }

    fun onQuestSelected(questId: String) {
        if (_uiState.value.quests.none { it.id == questId }) {
            _uiState.update { it.copy(selectedQuestId = null, sheetStatus = null, message = MapMessage.PlaceGone) }
            return
        }
        _uiState.update { it.copy(selectedQuestId = questId, sheetStatus = null) }
    }

    fun onQuestDismissed() {
        _uiState.update { it.copy(selectedQuestId = null, sheetStatus = null) }
    }

    fun focusOnTask(taskId: Long) {
        val task = _uiState.value.userTasks.firstOrNull { it.id == taskId }
        val place = task?.place ?: return
        focusToken++
        _uiState.update {
            it.copy(
                selectedQuestId = "$USER_TASK_PIN_PREFIX${task.id}",
                sheetStatus = null,
                cameraFocus = CameraFocus(GeoPoint(place.latitude, place.longitude), focusToken),
            )
        }
    }

    fun focusOnQuest(questId: String) {
        val quest = _uiState.value.quests.firstOrNull { it.id == questId }
        if (quest == null) {
            _uiState.update { it.copy(message = MapMessage.PlaceGone) }
            return
        }
        focusToken++
        _uiState.update {
            it.copy(
                selectedQuestId = quest.id,
                sheetStatus = null,
                cameraFocus = CameraFocus(GeoPoint(quest.latitude, quest.longitude), focusToken),
            )
        }
    }

    fun onCameraFocusHandled() {
        _uiState.update { it.copy(cameraFocus = null) }
    }

    /** Demo-only toggle between off ([DwellMode.REAL]) and 10s demo dwell ([DwellMode.DEMO]). */
    fun onDwellModeToggled() {
        if (!_uiState.value.showDwellTools) return
        val next = if (_uiState.value.dwellMode == DwellMode.REAL) DwellMode.DEMO else DwellMode.REAL
        _uiState.update { it.copy(dwellMode = next) }
        evaluateDebugDwell()
    }

    // blocked: Android will not ask again (refused for good), so only the app's settings can turn location on.
    fun onLocationPermissionResult(granted: Boolean, blocked: Boolean = false) {
        val deniedMessage = if (blocked) MapMessage.LocationBlocked else MapMessage.LocationDenied
        _uiState.update {
            val updated = it.copy(
                locationPermission = if (granted) LocationPermissionStatus.GRANTED else LocationPermissionStatus.DENIED,
                userLocation = if (granted) it.userLocation else null,
            )
            // Allowed later (back from Settings): a "location is off" line in the sheet is no longer true.
            if (granted) updated.copy(sheetStatus = updated.sheetStatus.takeUnless { it in PERMISSION_NOTICES })
            else updated.withCheckOutcome(deniedMessage)
        }
        if (!granted) {
            cancelLocationWork()
        }
    }

    /**
     * Called when the Map tab becomes visible or hidden (including app ON_START / ON_STOP).
     * Cancels any in-flight location check and stops/clears any debug dwell session when hidden.
     */
    fun onMapVisibilityChanged(visible: Boolean) {
        isMapVisible = visible
        if (!visible) {
            cancelLocationWork()
            return
        }
        // Searched again on every return to the Map (a day's searches are cached), so edited interests show at once.
        searchedArea = null
        searchPlacesIfNewArea()
    }

    /** Reads one location fix on demand and verifies the user is within 150 m of [questId]. */
    fun onImHereClicked(questId: String) {
        val quest = _uiState.value.quests.firstOrNull { it.id == questId }
        if (quest == null) {
            _uiState.update { it.copy(message = MapMessage.PlaceGone) }
            return
        }
        if (quest.isCompleted) return
        if (_uiState.value.locationPermission != LocationPermissionStatus.GRANTED) {
            _uiState.update { it.withCheckOutcome(MapMessage.LocationNeeded) }
            return
        }
        if (locationRequestJob?.isActive == true) return

        _uiState.update { it.copy(isCheckingLocation = true, sheetStatus = null) }
        locationRequestJob = viewModelScope.launch {
            val result = locationProvider.getCurrentLocation()
            _uiState.update { it.copy(isCheckingLocation = false) }
            result.fold(
                onSuccess = { fix -> handleImHereFix(questId, fix) },
                onFailure = {
                    _uiState.update { it.withCheckOutcome(MapMessage.LocationUnavailable) }
                },
            )
        }
    }

    /** Reads one location fix on demand and centers the map on the user. */
    fun onRecenterClicked() {
        if (_uiState.value.locationPermission != LocationPermissionStatus.GRANTED) {
            _uiState.update { it.copy(message = MapMessage.LocationNeeded) }
            return
        }
        if (locationRequestJob?.isActive == true) return

        _uiState.update { it.copy(isCheckingLocation = true) }
        locationRequestJob = viewModelScope.launch {
            val result = locationProvider.getCurrentLocation()
            _uiState.update { it.copy(isCheckingLocation = false) }
            result.fold(
                onSuccess = { fix ->
                    val error = validateFix(fix)
                    if (error != null) {
                        _uiState.update { it.copy(message = error) }
                        return@fold
                    }
                    focusToken++
                    _uiState.update {
                        it.copy(
                            userLocation = fix.point,
                            cameraFocus = CameraFocus(fix.point, focusToken),
                        )
                    }
                    evaluateDebugDwell()
                },
                onFailure = {
                    _uiState.update { it.copy(message = MapMessage.LocationUnavailable) }
                },
            )
        }
    }

    fun onMessageShown() {
        _uiState.update { it.copy(message = null) }
    }

    private fun handleImHereFix(questId: String, fix: LocationFix) {
        val error = validateFix(fix)
        if (error != null) {
            _uiState.update { it.withCheckOutcome(error) }
            return
        }

        val quest = _uiState.value.quests.firstOrNull { it.id == questId } ?: return
        val distance = distanceInMeters(fix.point.latitude, fix.point.longitude, quest.latitude, quest.longitude)
        _uiState.update { it.copy(userLocation = fix.point) }

        if (distance <= DEFAULT_QUEST_RADIUS_METERS) {
            completePinInRoom(
                quest = quest,
                successMessage = MapMessage::TaskCompleted,
            )
        } else {
            _uiState.update {
                it.withCheckOutcome(MapMessage.TooFar(distance, DEFAULT_QUEST_RADIUS_METERS.toInt()))
            }
        }
    }

    private fun validateFix(fix: LocationFix): MapMessage? {
        if (!isValidCoordinate(fix.point.latitude, fix.point.longitude)) {
            return MapMessage.FixInvalid
        }
        if (fix.ageMillis > MAX_FIX_AGE_MILLIS) {
            return MapMessage.FixTooOld
        }
        val accuracy = fix.accuracyMeters
        if (accuracy == null || accuracy.isNaN()) {
            return MapMessage.AccuracyUnknown
        }
        if (accuracy > MAX_FIX_ACCURACY_METERS) {
            return MapMessage.AccuracyLow(accuracy.roundToInt())
        }
        return null
    }

    private fun applyCatalog(catalog: QuestCatalog) {
        val valid = catalog.quests.filter { isValidCoordinate(it.latitude, it.longitude) }
        val skipped = catalog.quests.size - valid.size
        catalogPlaces.value = valid
        _uiState.update {
            it.copy(
                questSource = catalog.source,
                isLoading = false,
                message = catalog.fallbackReason?.let(::fallbackMessage)
                    ?: if (skipped > 0) MapMessage.PlacesSkipped(skipped) else it.message,
            )
        }
    }

    // Without a key the map uses key-less tiles and the built-in places: that is a normal setup, so nothing is said.
    private fun fallbackMessage(reason: FallbackReason): MapMessage? = when (reason) {
        FallbackReason.MISSING_API_KEY -> null
        FallbackReason.REQUEST_FAILED -> MapMessage.PlacesUnreachable
        FallbackReason.NO_RESULTS -> MapMessage.NoPlacesFound
    }

    private fun cancelLocationWork() {
        locationRequestJob?.cancel()
        locationRequestJob = null
        clearDwell()
        _uiState.update { it.copy(isCheckingLocation = false) }
    }

    private fun clearDwell() {
        dwellSession = null
        dwellTicker?.cancel()
        dwellTicker = null
        _uiState.update { it.copy(dwell = null) }
    }

    private fun evaluateDebugDwell() {
        if (!_uiState.value.showDwellTools || !isMapVisible) {
            clearDwell()
            return
        }
        val state = _uiState.value
        if (state.dwellMode != DwellMode.DEMO) {
            clearDwell()
            return
        }
        val now = clock.millis()
        val questInRadius = findQuestInRadius(state.userLocation, state.quests, excludedIds = completingIds)
        val session = nextDwellSession(dwellSession, questInRadius, now)
        dwellSession = session

        when {
            session == null -> clearDwell()
            session.isComplete(now, state.dwellMode) -> {
                clearDwell()
                val quest = state.quests.firstOrNull { it.id == session.questId } ?: return
                completePinInRoom(
                    quest = quest,
                    successMessage = { title -> MapMessage.TaskCompletedAfterDwell(title, state.dwellMode.requiredMillis) },
                )
            }
            else -> {
                _uiState.update {
                    it.copy(dwell = DwellProgress(session.questId, session.elapsedMillis(now), state.dwellMode.requiredMillis))
                }
                startDwellTicker()
            }
        }
    }

    private fun startDwellTicker() {
        if (dwellTicker?.isActive == true) return
        dwellTicker = viewModelScope.launch {
            while (isActive) {
                delay(DWELL_TICK_MS)
                evaluateDebugDwell()
            }
        }
    }

    private fun completePinInRoom(
        quest: Quest,
        successMessage: (title: String) -> MapMessage,
    ) {
        completingIds += quest.id
        viewModelScope.launch {
            try {
                val taskId = quest.id.removePrefix(USER_TASK_PIN_PREFIX).toLongOrNull()
                    ?.takeIf { quest.id.startsWith(USER_TASK_PIN_PREFIX) }
                    ?: tasksRepository.addTask(quest.title, DEFAULT_PLACE_TASK_MINUTES, place = placeOf(quest))
                tasksRepository.completeTask(taskId, CompletionVerification.IM_HERE)
                _uiState.update { state ->
                    state.copy(
                        selectedQuestId = if (state.selectedQuestId == quest.id) "$USER_TASK_PIN_PREFIX$taskId" else state.selectedQuestId,
                    ).withCheckOutcome(successMessage(quest.title))
                }
            } catch (_: Exception) {
                _uiState.update { it.withCheckOutcome(MapMessage.CompletionNotSaved) }
            } finally {
                completingIds -= quest.id
            }
        }
    }

    // The place sheet is a window above the snackbar, so while it is open the outcome is shown inside it.
    private fun MapUiState.withCheckOutcome(outcome: MapMessage): MapUiState =
        if (selectedQuest != null) copy(sheetStatus = outcome) else copy(message = outcome)

    private fun placeOf(quest: Quest) = TaskPlace(
        name = quest.address.ifBlank { quest.title },
        latitude = quest.latitude,
        longitude = quest.longitude,
    )

    companion object {
        private const val DWELL_TICK_MS = 1_000L
        private val PERMISSION_NOTICES = setOf(MapMessage.LocationDenied, MapMessage.LocationBlocked, MapMessage.LocationNeeded)
        private const val DEFAULT_PLACE_TASK_MINUTES = 45
        private const val MAX_TASK_DURATION_MINUTES = 240

        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val container = checkNotNull(this[APPLICATION_KEY]).appContainer
                MapViewModel(
                    tasksRepository = container.tasksRepository,
                    questRepository = container.questRepository,
                    locationProvider = container.locationProvider,
                    clock = container.clock,
                    demoActive = container.demoMode.isDemoDataLoaded,
                    findPlaces = container.placesRepository::placesAround,
                    placesEnabled = container.settingsRepository.observeSettings().map { it.placesEnabled },
                )
            }
        }
    }
}
