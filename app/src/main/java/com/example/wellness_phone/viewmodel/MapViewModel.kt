package com.example.wellness_phone.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.wellness_phone.BuildConfig
import com.example.wellness_phone.appContainer
import com.example.wellness_phone.data.TaskCompletionEntity
import com.example.wellness_phone.data.location.LocationFix
import com.example.wellness_phone.data.location.LocationProvider
import com.example.wellness_phone.data.model.FallbackReason
import com.example.wellness_phone.data.model.GeoPoint
import com.example.wellness_phone.data.model.QuestCatalog
import com.example.wellness_phone.data.repository.QuestRepository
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
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.time.Clock
import kotlin.math.roundToInt

/**
 * Shared state for the Map and Tasks tabs.
 *
 * Location is read strictly on demand (single fix via "I'm here" or "My location") with no
 * background or continuous GPS tracking. Fix age comes from the monotonic sensor clock
 * ([LocationFix.ageMillis]) so demo time travel never invalidates fresh GPS readings.
 */
class MapViewModel(
    private val questRepository: QuestRepository,
    private val locationProvider: LocationProvider,
    private val clock: Clock,
    private val isDebugBuild: Boolean = BuildConfig.DEBUG,
) : ViewModel() {

    private val _uiState = MutableStateFlow(MapUiState(isDebugBuild = isDebugBuild))
    val uiState: StateFlow<MapUiState> = _uiState.asStateFlow()

    private var isMapVisible = false
    private var focusToken = 0L
    private var locationRequestJob: Job? = null

    private var dwellSession: DwellSession? = null
    private var dwellTicker: Job? = null
    private val completingIds = mutableSetOf<String>()

    init {
        loadQuests()
    }

    fun loadQuests() {
        _uiState.update { it.copy(isLoading = true, loadFailed = false) }
        viewModelScope.launch {
            questRepository.getQuests()
                .onSuccess(::applyCatalog)
                .onFailure {
                    _uiState.update {
                        it.copy(isLoading = false, loadFailed = true, message = "Nu am putut încărca sălile 18 GYM.")
                    }
                }
        }
    }

    fun onQuestSelected(questId: String) {
        if (_uiState.value.quests.none { it.id == questId }) {
            _uiState.update { it.copy(selectedQuestId = null, message = "Locul nu mai există în listă.") }
            return
        }
        _uiState.update { it.copy(selectedQuestId = questId) }
    }

    fun onQuestDismissed() {
        _uiState.update { it.copy(selectedQuestId = null) }
    }

    fun focusOnQuest(questId: String) {
        val quest = _uiState.value.quests.firstOrNull { it.id == questId }
        if (quest == null) {
            _uiState.update { it.copy(message = "Locul nu mai există în listă.") }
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
                message = if (granted) it.message else "Fără acces la locație: activează-l ca să poți folosi „Sunt aici”.",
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
            _uiState.update { it.copy(message = "Locul nu mai există în listă.") }
            return
        }
        if (quest.isCompleted) return
        if (_uiState.value.locationPermission != LocationPermissionStatus.GRANTED) {
            _uiState.update { it.copy(message = "Este necesară permisiunea de locație pentru „Sunt aici”.") }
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
                    _uiState.update { it.copy(message = "Nu am putut obține locația. Încearcă din nou.") }
                },
            )
        }
    }

    /** Reads one location fix on demand and centers the map on the user. */
    fun onRecenterClicked() {
        if (_uiState.value.locationPermission != LocationPermissionStatus.GRANTED) {
            _uiState.update { it.copy(message = "Este necesară permisiunea de locație ca să vezi unde te afli.") }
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
                    _uiState.update { it.copy(message = "Nu am putut obține locația. Încearcă din nou.") }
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
            completeQuest(
                questId = questId,
                verification = TaskCompletionEntity.VERIFICATION_IM_HERE,
                successMessage = { title -> "„$title” completat!" },
            )
        } else {
            _uiState.update {
                it.copy(
                    message = "Ești la ${formatDistance(distance)} distanță. Apropie-te la ${DEFAULT_QUEST_RADIUS_METERS.toInt()} m și încearcă din nou.",
                )
            }
        }
    }

    private fun validateFix(fix: LocationFix): String? {
        if (!isValidCoordinate(fix.point.latitude, fix.point.longitude)) {
            return "Poziție GPS invalidă. Încearcă din nou."
        }
        if (fix.ageMillis > MAX_FIX_AGE_MILLIS) {
            return "Poziția GPS este prea veche. Încearcă din nou."
        }
        val accuracy = fix.accuracyMeters
        if (accuracy == null || accuracy.isNaN()) {
            return "Acuratețea locației nu este disponibilă. Încearcă din nou."
        }
        if (accuracy > MAX_FIX_ACCURACY_METERS) {
            return "Acuratețea locației e prea slabă (${accuracy.roundToInt()} m). Încearcă din nou."
        }
        return null
    }

    private fun applyCatalog(catalog: QuestCatalog) {
        val valid = catalog.quests.filter { isValidCoordinate(it.latitude, it.longitude) }
        val skipped = catalog.quests.size - valid.size
        _uiState.update {
            it.copy(
                quests = valid,
                questSource = catalog.source,
                isLoading = false,
                message = catalog.fallbackReason?.let(::fallbackMessage)
                    ?: if (skipped > 0) "$skipped locuri ignorate: coordonate invalide." else it.message,
            )
        }
    }

    private fun fallbackMessage(reason: FallbackReason): String = when (reason) {
        FallbackReason.MISSING_API_KEY -> "Harta nu e configurată: afișăm sălile 18 GYM salvate local."
        FallbackReason.REQUEST_FAILED -> "Azure Maps nu răspunde: afișăm sălile 18 GYM salvate local."
        FallbackReason.NO_RESULTS -> "Nu s-au găsit săli 18 GYM: afișăm lista locală."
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

    /**
     * Debug-only dwell evaluation. Never runs in release builds or when the Map tab is hidden.
     */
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
                val duration = formatDurationWords(state.dwellMode.requiredMillis)
                completeQuest(
                    questId = session.questId,
                    verification = TaskCompletionEntity.VERIFICATION_DWELL_DEBUG,
                    successMessage = { title -> "„$title” completat după $duration (debug)." },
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

    private fun completeQuest(
        questId: String,
        verification: String,
        successMessage: (title: String) -> String,
    ) {
        completingIds += questId
        viewModelScope.launch {
            questRepository.completeQuest(questId, verification)
                .onSuccess { completed ->
                    _uiState.update { state ->
                        state.copy(
                            quests = state.quests.map { if (it.id == completed.id) completed else it },
                            message = successMessage(completed.title),
                        )
                    }
                }
                .onFailure {
                    _uiState.update { it.copy(message = "Nu am putut salva completarea. Încearcă din nou.") }
                }
            completingIds -= questId
        }
    }

    companion object {
        private const val DWELL_TICK_MS = 1_000L

        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val container = checkNotNull(this[APPLICATION_KEY]).appContainer
                MapViewModel(
                    questRepository = container.questRepository,
                    locationProvider = container.locationProvider,
                    clock = container.clock,
                    isDebugBuild = BuildConfig.DEBUG,
                )
            }
        }
    }
}
