package com.example.wellness_phone.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.wellness_phone.appContainer
import com.example.wellness_phone.data.repository.PreferencesRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch

enum class StartDestination { ONBOARDING, MAIN }

/** Determines whether to show onboarding or the main tabbed screen, reacting live to Room updates. */
class AppViewModel(
    private val preferencesRepository: PreferencesRepository,
) : ViewModel() {

    private val _startDestination = MutableStateFlow<StartDestination?>(null)
    val startDestination: StateFlow<StartDestination?> = _startDestination.asStateFlow()

    init {
        viewModelScope.launch {
            preferencesRepository.observePreferences()
                .catch { emit(null) }
                .collect { preferences ->
                    _startDestination.value =
                        if (preferences == null) StartDestination.ONBOARDING else StartDestination.MAIN
                }
        }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                AppViewModel(checkNotNull(this[APPLICATION_KEY]).appContainer.preferencesRepository)
            }
        }
    }
}
