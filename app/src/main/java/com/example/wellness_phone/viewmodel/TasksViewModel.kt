package com.example.wellness_phone.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.wellness_phone.appContainer
import com.example.wellness_phone.backend.BackendResult
import com.example.wellness_phone.backend.Suggestion
import com.example.wellness_phone.backend.SuggestionsRequest
import com.example.wellness_phone.backend.SuggestionsResponse
import com.example.wellness_phone.data.TaskSource
import com.example.wellness_phone.data.TasksRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Suggestions already among the active tasks are left out. */
data class TasksUiState(
    val suggestions: List<Suggestion> = emptyList(),
)

/** Suggested activities on the Tasks tab (#12). The task list lives in [MapViewModel], the streak in `StreakRoute`. */
@OptIn(ExperimentalCoroutinesApi::class)
class TasksViewModel(
    private val tasksRepository: TasksRepository,
    private val buildSuggestionsRequest: suspend () -> SuggestionsRequest?,
    private val fetchSuggestions: suspend (SuggestionsRequest) -> BackendResult<SuggestionsResponse>,
    private val enabledInterests: Flow<List<String>> = flowOf(emptyList()),
) : ViewModel() {

    private val loadedSuggestions = MutableStateFlow<List<Suggestion>>(emptyList())
    private val _uiState = MutableStateFlow(TasksUiState())
    val uiState: StateFlow<TasksUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            combine(loadedSuggestions, tasksRepository.observeActiveTasks()) { suggestions, tasks ->
                val activeTitles = tasks.map { it.title.trim().lowercase() }.toSet()
                TasksUiState(suggestions.filterNot { it.title.trim().lowercase() in activeTitles })
            }.collect { _uiState.value = it }
        }
        viewModelScope.launch {
            enabledInterests.distinctUntilChanged().collectLatest {
                loadedSuggestions.value = loadSuggestions()
            }
        }
    }

    fun addSuggestion(suggestion: Suggestion) {
        if (suggestion !in loadedSuggestions.value) return
        // Taken off the card at once, so a double tap cannot add it twice.
        loadedSuggestions.update { it - suggestion }
        viewModelScope.launch {
            try {
                tasksRepository.addTask(suggestion.title, suggestion.durationMinutes, source = TaskSource.SUGGESTED)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                loadedSuggestions.update { it + suggestion }
            }
        }
    }

    // Empty when no interest is enabled or the backend and its cache have nothing: the card is then hidden.
    private suspend fun loadSuggestions(): List<Suggestion> =
        try {
            val request = buildSuggestionsRequest() ?: return emptyList()
            when (val result = fetchSuggestions(request)) {
                is BackendResult.Fresh -> result.value.suggestions
                is BackendResult.Cached -> result.value.suggestions
                BackendResult.Unavailable -> emptyList()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            emptyList()
        }

    companion object {
        // What the user can usually fit in when a nudge offers a task instead.
        private const val SUGGESTION_AVAILABLE_MINUTES = 30

        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val container = checkNotNull(this[APPLICATION_KEY]).appContainer
                TasksViewModel(
                    tasksRepository = container.tasksRepository,
                    buildSuggestionsRequest = { container.backendRequests.suggestions(SUGGESTION_AVAILABLE_MINUTES) },
                    fetchSuggestions = container.backendClient::suggestions,
                    enabledInterests = container.settingsRepository.observeInterests()
                        .map { list -> list.filter { it.enabled }.map { it.name }.sorted() },
                )
            }
        }
    }
}
