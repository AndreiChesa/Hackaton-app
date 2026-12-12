package com.example.wellness_phone.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.wellness_phone.appContainer
import com.example.wellness_phone.data.location.LocationProvider
import com.example.wellness_phone.data.model.FallbackReason
import com.example.wellness_phone.data.model.GeoPoint
import com.example.wellness_phone.data.model.QuestCatalog
import com.example.wellness_phone.data.repository.QuestRepository
import com.example.wellness_phone.util.DwellMode
import com.example.wellness_phone.util.DwellSession
import com.example.wellness_phone.util.findQuestInRadius
import com.example.wellness_phone.util.formatDurationWords
import com.example.wellness_phone.util.isValidCoordinate
import com.example.wellness_phone.util.nextDwellSession
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.time.Clock

/**
 * Starea comună pentru tab-urile Hartă și Task-uri: sălile 18 GYM, locația și cronometrul de prezență.
 *
 * Cronometrul: când GPS-ul intră în raza (100 m) unei săli necompletate pornește automat; dacă
 * utilizatorul rămâne în rază până la pragul [DwellMode] ales, sala se completează singură; dacă iese
 * mai devreme, cronometrul se resetează. Timpul se citește doar din [clock], injectat (issue #1).
 */
class MapViewModel(
    private val questRepository: QuestRepository,
    private val locationProvider: LocationProvider,
    private val clock: Clock,
) : ViewModel() {

    private val _uiState = MutableStateFlow(MapUiState())
    val uiState: StateFlow<MapUiState> = _uiState.asStateFlow()

    private var locationJob: Job? = null
    private var isScreenVisible = false
    private var focusToken = 0L

    private var dwellSession: DwellSession? = null
    private var dwellTicker: Job? = null
    /** Săli pentru care salvarea completării e în curs: nu pornesc alt cronometru între timp. */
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
            _uiState.update { it.copy(selectedQuestId = null, message = "Sala nu mai există în listă.") }
            return
        }
        _uiState.update { it.copy(selectedQuestId = questId) }
    }

    fun onQuestDismissed() {
        _uiState.update { it.copy(selectedQuestId = null) }
    }

    /** Apăsare pe un task din listă: selectează sala și cere hărții să se centreze pe ea. */
    fun focusOnQuest(questId: String) {
        val quest = _uiState.value.quests.firstOrNull { it.id == questId }
        if (quest == null) {
            _uiState.update { it.copy(message = "Sala nu mai există în listă.") }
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

    /** Chip-ul „Demo: 10s / Real: 15m”. Cronometrul pornit continuă, doar pragul se schimbă. */
    fun onDwellModeToggled() {
        val next = if (_uiState.value.dwellMode == DwellMode.REAL) DwellMode.DEMO else DwellMode.REAL
        _uiState.update { it.copy(dwellMode = next) }
        evaluateDwell()
    }

    fun onLocationPermissionResult(granted: Boolean) {
        _uiState.update {
            it.copy(
                locationPermission = if (granted) LocationPermissionStatus.GRANTED else LocationPermissionStatus.DENIED,
                userLocation = if (granted) it.userLocation else null,
                message = if (granted) it.message else "Fără acces la locație: sălile nu se pot completa automat.",
            )
        }
        refreshLocationTracking()
        evaluateDwell()
    }

    /** Apelat de UI la ON_START / ON_STOP, ca GPS-ul să nu ruleze cu aplicația în fundal. */
    fun onScreenVisibilityChanged(visible: Boolean) {
        isScreenVisible = visible
        refreshLocationTracking()
    }

    fun onMessageShown() {
        _uiState.update { it.copy(message = null) }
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
                    ?: if (skipped > 0) "$skipped săli ignorate: coordonate invalide" else it.message,
            )
        }
        evaluateDwell()
    }

    private fun fallbackMessage(reason: FallbackReason): String = when (reason) {
        FallbackReason.MISSING_API_KEY -> "Lipsește AZURE_MAPS_KEY: afișăm sălile 18 GYM salvate local."
        FallbackReason.REQUEST_FAILED -> "Azure Maps nu răspunde: afișăm sălile 18 GYM salvate local."
        FallbackReason.NO_RESULTS -> "Azure Maps n-a găsit săli 18 GYM: afișăm lista locală."
    }

    private fun refreshLocationTracking() {
        val shouldTrack = isScreenVisible &&
            _uiState.value.locationPermission == LocationPermissionStatus.GRANTED

        if (!shouldTrack) {
            locationJob?.cancel()
            locationJob = null
            return
        }
        if (locationJob?.isActive == true) return

        locationJob = viewModelScope.launch {
            locationProvider.locationUpdates()
                .filter { isValidCoordinate(it.latitude, it.longitude) }
                .catch { _uiState.update { it.copy(message = "Nu am putut obține locația GPS.") } }
                .collect { point ->
                    _uiState.update { it.copy(userLocation = point) }
                    evaluateDwell()
                }
        }
    }

    /**
     * Recalculează cronometrul după orice schimbare (locație, listă, mod, tick de 1 s).
     * Fără GPS (aplicația în fundal), folosește ultima poziție cunoscută.
     */
    private fun evaluateDwell() {
        val state = _uiState.value
        val now = clock.millis()
        val questInRadius = findQuestInRadius(state.userLocation, state.quests, excludedIds = completingIds)
        val session = nextDwellSession(dwellSession, questInRadius, now)
        dwellSession = session

        when {
            session == null -> {
                stopDwellTicker()
                _uiState.update { it.copy(dwell = null) }
            }
            session.isComplete(now, state.dwellMode) -> {
                dwellSession = null
                stopDwellTicker()
                _uiState.update { it.copy(dwell = null) }
                completeAfterDwell(session.questId)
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
                evaluateDwell()
            }
        }
    }

    private fun stopDwellTicker() {
        dwellTicker?.cancel()
        dwellTicker = null
    }

    private fun completeAfterDwell(questId: String) {
        completingIds += questId
        val duration = formatDurationWords(_uiState.value.dwellMode.requiredMillis)
        viewModelScope.launch {
            questRepository.completeQuest(questId)
                .onSuccess { completed ->
                    _uiState.update { state ->
                        state.copy(
                            quests = state.quests.map { if (it.id == completed.id) completed else it },
                            message = "„${completed.title}” completat! Ai stat $duration în sală.",
                        )
                    }
                }
                .onFailure {
                    _uiState.update { it.copy(message = "Nu am putut marca sala ca vizitată. Încearcă din nou.") }
                }
            // La eșec, cronometrul repornește de la zero la următoarea poziție GPS din rază.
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
                )
            }
        }
    }
}
