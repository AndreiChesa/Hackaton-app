package com.example.wellness_phone.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.wellness_phone.BuildConfig
import com.example.wellness_phone.appContainer
import com.example.wellness_phone.data.CompletionVerification
import com.example.wellness_phone.data.TaskCompletionEntity
import com.example.wellness_phone.data.TaskEntity
import com.example.wellness_phone.data.TaskPlace
import com.example.wellness_phone.data.TasksRepository
import com.example.wellness_phone.data.location.LocationFix
import com.example.wellness_phone.data.location.LocationProvider
import com.example.wellness_phone.data.model.FallbackReason
import com.example.wellness_phone.data.model.GeoPoint
import com.example.wellness_phone.data.model.Quest
import com.example.wellness_phone.data.model.QuestCatalog
import com.example.wellness_phone.data.repository.QuestRepository
import com.example.wellness_phone.detection.usageDayStart
import com.example.wellness_phone.util.DEFAULT_QUEST_RADIUS_METERS
import com.example.wellness_phone.util.DwellMode
import com.example.wellness_phone.util.DwellSession
import com.example.wellness_phone.util.MAX_FIX_ACCURACY_METERS
import com.example.wellness_phone.util.MAX_FIX_AGE_MILLIS
import com.example.wellness_phone.util.distanceInMeters
import com.example.wellness_phone.util.findQuestInRadius
import com.example.wellness_phone.util.formatDistance
import com.example.wellness_phone.util.formatDurationWords
import com.example.wellness_phone.util.isValidCoordinate
import com.example.wellness_phone.util.nextDwellSession
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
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
    private val isDebugBuild: Boolean = BuildConfig.DEBUG,
) : ViewModel() {

    private val _uiState = MutableStateFlow(MapUiState(isDebugBuild = isDebugBuild))
    val uiState: StateFlow<MapUiState> = _uiState.asStateFlow()

    private val catalogPlaces = MutableStateFlow<List<Quest>>(emptyList())

    private var isMapVisible = false
    private var focusToken = 0L
    private var locationRequestJob: Job? = null

    private var dwellSession: DwellSession? = null
    private var dwellTicker: Job? = null
    private val completingIds = mutableSetOf<String>()

    init {
        observeTasksAndPins()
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
                catalogPlaces,
            ) { tasks, completions, places ->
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
                address = place.name,
                latitude = place.latitude,
                longitude = place.longitude,
                isCompleted = task.id in completedTaskIds,
            )
        }
        val taskTitles = taskPins.map { it.title.lowercase() }.toSet()
        val remainingPlaces = places.filter { it.title.lowercase() !in taskTitles }
        return taskPins + remainingPlaces
    }

    fun loadQuests() {
        _uiState.update { it.copy(isLoading = true, loadFailed = false) }
        viewModelScope.launch {
            questRepository.getQuests()
                .onSuccess(::applyCatalog)
                .onFailure {
                    _uiState.update {
                        it.copy(isLoading = false, loadFailed = true, message = "Could not load 18 GYM locations.")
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
            _uiState.update { it.copy(message = "Added \"$cleanTitle\" to Tasks.") }
        }
    }

    fun editUserTask(taskId: Long, title: String, durationMinutes: Int) {
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty()) return
        if (_uiState.value.userTasks.none { it.id == taskId }) return
        val clampedDuration = durationMinutes.coerceIn(1, MAX_TASK_DURATION_MINUTES)
        viewModelScope.launch {
            tasksRepository.updateTask(taskId, cleanTitle, clampedDuration)
            _uiState.update { it.copy(message = "Saved \"$cleanTitle\".") }
        }
    }

    fun completeUserTaskManually(taskId: Long) {
        val task = _uiState.value.userTasks.firstOrNull { it.id == taskId } ?: return
        if (task.isCompleted) return
        viewModelScope.launch {
            tasksRepository.completeTask(taskId, CompletionVerification.MANUAL)
            _uiState.update { it.copy(message = "\"${task.title}\" completed!") }
        }
    }

    fun archiveUserTask(taskId: Long) {
        viewModelScope.launch {
            tasksRepository.archiveTask(taskId)
        }
    }

    /** One-tap turns a map pin into a user task in Room. */
    fun addPinAsTask(questId: String) {
        val quest = _uiState.value.quests.firstOrNull { it.id == questId } ?: return
        if (questId.startsWith(USER_TASK_PIN_PREFIX)) return
        viewModelScope.launch {
            val newId = tasksRepository.addTask(
                title = quest.title,
                durationMinutes = DEFAULT_PLACE_TASK_MINUTES,
                place = TaskPlace(
                    name = quest.address.ifBlank { quest.title },
                    latitude = quest.latitude,
                    longitude = quest.longitude,
                ),
            )
            _uiState.update {
                it.copy(
                    selectedQuestId = "$USER_TASK_PIN_PREFIX$newId",
                    message = "Added \"${quest.title}\" to Tasks.",
                )
            }
        }
    }

    // A long-press on the map (#13). Only the map point is stored; no location is read and nothing leaves the phone.
    fun addTaskAtPoint(title: String, durationMinutes: Int, point: GeoPoint) {
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty()) return
        if (!isValidCoordinate(point.latitude, point.longitude)) {
            _uiState.update { it.copy(message = "That spot can't be used. Please try another one.") }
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
                it.copy(selectedQuestId = "$USER_TASK_PIN_PREFIX$newId", message = "Added \"$cleanTitle\" to Tasks.")
            }
        }
    }

    fun onQuestSelected(questId: String) {
        if (_uiState.value.quests.none { it.id == questId }) {
            _uiState.update { it.copy(selectedQuestId = null, message = "That place is no longer in the list.") }
            return
        }
        _uiState.update { it.copy(selectedQuestId = questId) }
    }

    fun onQuestDismissed() {
        _uiState.update { it.copy(selectedQuestId = null) }
    }

    fun focusOnTask(taskId: Long) {
        val task = _uiState.value.userTasks.firstOrNull { it.id == taskId }
        val place = task?.place ?: return
        focusToken++
        _uiState.update {
            it.copy(
                selectedQuestId = "$USER_TASK_PIN_PREFIX${task.id}",
                cameraFocus = CameraFocus(GeoPoint(place.latitude, place.longitude), focusToken),
            )
        }
    }

    fun focusOnQuest(questId: String) {
        val quest = _uiState.value.quests.firstOrNull { it.id == questId }
        if (quest == null) {
            _uiState.update { it.copy(message = "That place is no longer in the list.") }
            return
        }
        focusToken++
        _uiState.update {
            it.copy(
                selectedQuestId = quest.id,
                cameraFocus = CameraFocus(GeoPoint(quest.latitude, quest.longitude), focusToken),
            )
        }
    }

    fun onCameraFocusHandled() {
        _uiState.update { it.copy(cameraFocus = null) }
    }

    /** Debug-only toggle between off ([DwellMode.REAL]) and 10s demo dwell ([DwellMode.DEMO]). */
    fun onDwellModeToggled() {
        if (!isDebugBuild) return
        val next = if (_uiState.value.dwellMode == DwellMode.REAL) DwellMode.DEMO else DwellMode.REAL
        _uiState.update { it.copy(dwellMode = next) }
        evaluateDebugDwell()
    }

    fun onLocationPermissionResult(granted: Boolean) {
        _uiState.update {
            it.copy(
                locationPermission = if (granted) LocationPermissionStatus.GRANTED else LocationPermissionStatus.DENIED,
                userLocation = if (granted) it.userLocation else null,
                message = if (granted) it.message else "Location permission denied. Enable it to verify \"I'm here\".",
            )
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
        }
    }

    /** Reads one location fix on demand and verifies the user is within 150 m of [questId]. */
    fun onImHereClicked(questId: String) {
        val quest = _uiState.value.quests.firstOrNull { it.id == questId }
        if (quest == null) {
            _uiState.update { it.copy(message = "That place is no longer in the list.") }
            return
        }
        if (quest.isCompleted) return
        if (_uiState.value.locationPermission != LocationPermissionStatus.GRANTED) {
            _uiState.update { it.copy(message = "Location permission is required for \"I'm here\".") }
            return
        }
        if (locationRequestJob?.isActive == true) return

        _uiState.update { it.copy(isCheckingLocation = true) }
        locationRequestJob = viewModelScope.launch {
            val result = locationProvider.getCurrentLocation()
            _uiState.update { it.copy(isCheckingLocation = false) }
            result.fold(
                onSuccess = { fix -> handleImHereFix(questId, fix) },
                onFailure = {
                    _uiState.update { it.copy(message = "Could not get your location. Please try again.") }
                },
            )
        }
    }

    /** Reads one location fix on demand and centers the map on the user. */
    fun onRecenterClicked() {
        if (_uiState.value.locationPermission != LocationPermissionStatus.GRANTED) {
            _uiState.update { it.copy(message = "Location permission is required to show your location.") }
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
                    _uiState.update { it.copy(message = "Could not get your location. Please try again.") }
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
            _uiState.update { it.copy(message = error) }
            return
        }

        val quest = _uiState.value.quests.firstOrNull { it.id == questId } ?: return
        val distance = distanceInMeters(fix.point.latitude, fix.point.longitude, quest.latitude, quest.longitude)
        _uiState.update { it.copy(userLocation = fix.point) }

        if (distance <= DEFAULT_QUEST_RADIUS_METERS) {
            completePinInRoom(
                quest = quest,
                successMessage = { title -> "\"$title\" completed!" },
            )
        } else {
            _uiState.update {
                it.copy(
                    message = "You are ${formatDistance(distance)} away. Move within ${DEFAULT_QUEST_RADIUS_METERS.toInt()} m and try again.",
                )
            }
        }
    }

    private fun validateFix(fix: LocationFix): String? {
        if (!isValidCoordinate(fix.point.latitude, fix.point.longitude)) {
            return "Invalid location reading. Please try again."
        }
        if (fix.ageMillis > MAX_FIX_AGE_MILLIS) {
            return "Location fix is too old. Please try again."
        }
        val accuracy = fix.accuracyMeters
        if (accuracy == null || accuracy.isNaN()) {
            return "Location accuracy is unavailable. Please try again."
        }
        if (accuracy > MAX_FIX_ACCURACY_METERS) {
            return "Location accuracy is too low (${accuracy.roundToInt()} m). Please try again."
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
                    ?: if (skipped > 0) "$skipped places skipped: invalid coordinates." else it.message,
            )
        }
    }

    private fun fallbackMessage(reason: FallbackReason): String = when (reason) {
        FallbackReason.MISSING_API_KEY -> "Map is not configured: showing local 18 GYM list."
        FallbackReason.REQUEST_FAILED -> "Azure Maps is unreachable: showing local 18 GYM list."
        FallbackReason.NO_RESULTS -> "Azure Maps returned no 18 GYM results: showing local list."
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
        if (!isDebugBuild || !isMapVisible) {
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
                val duration = formatDurationWords(state.dwellMode.requiredMillis)
                completePinInRoom(
                    quest = quest,
                    successMessage = { title -> "\"$title\" completed after $duration (debug)." },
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
        successMessage: (title: String) -> String,
    ) {
        completingIds += quest.id
        viewModelScope.launch {
            try {
                val taskId = quest.id.removePrefix(USER_TASK_PIN_PREFIX).toLongOrNull()
                    ?.takeIf { quest.id.startsWith(USER_TASK_PIN_PREFIX) }
                    ?: tasksRepository.addTask(
                        title = quest.title,
                        durationMinutes = DEFAULT_PLACE_TASK_MINUTES,
                        place = TaskPlace(
                            name = quest.address.ifBlank { quest.title },
                            latitude = quest.latitude,
                            longitude = quest.longitude,
                        ),
                    )
                tasksRepository.completeTask(taskId, CompletionVerification.IM_HERE)
                _uiState.update { state ->
                    state.copy(
                        selectedQuestId = if (state.selectedQuestId == quest.id) "$USER_TASK_PIN_PREFIX$taskId" else state.selectedQuestId,
                        message = successMessage(quest.title),
                    )
                }
            } catch (_: Exception) {
                _uiState.update { it.copy(message = "Could not save completion. Please try again.") }
            } finally {
                completingIds -= quest.id
            }
        }
    }

    companion object {
        private const val DWELL_TICK_MS = 1_000L
        private const val DEFAULT_PLACE_TASK_MINUTES = 45
        private const val MAX_TASK_DURATION_MINUTES = 240
        private const val PINNED_PLACE_NAME = "Pinned on the map"

        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val container = checkNotNull(this[APPLICATION_KEY]).appContainer
                MapViewModel(
                    tasksRepository = container.tasksRepository,
                    questRepository = container.questRepository,
                    locationProvider = container.locationProvider,
                    clock = container.clock,
                    isDebugBuild = BuildConfig.DEBUG,
                )
            }
        }
    }
}
