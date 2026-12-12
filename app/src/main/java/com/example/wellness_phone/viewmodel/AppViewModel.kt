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
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

enum class StartDestination { ONBOARDING, MAIN }

/** Decide primul ecran: onboarding dacă utilizatorul nu are încă preferințe, altfel ecranul principal cu tab-uri. */
class AppViewModel(
    private val preferencesRepository: PreferencesRepository,
) : ViewModel() {

    private val _startDestination = MutableStateFlow<StartDestination?>(null)

    /** `null` cât timp citim preferințele (durează câteva milisecunde). */
    val startDestination: StateFlow<StartDestination?> = _startDestination.asStateFlow()

    init {
        viewModelScope.launch {
            val preferences = preferencesRepository.observePreferences().catch { emit(null) }.first()
            _startDestination.value =
                if (preferences == null) StartDestination.ONBOARDING else StartDestination.MAIN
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
