package com.example.wellness_phone.viewmodel

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Tab-urile din bara de jos, în ordinea afișării (ordinea dă și direcția animației de slide). */
enum class MainTab { TASKS, MAP, PROFILE }

/** Ține tab-ul selectat în MainScreen. Supraviețuiește rotirii ecranului. */
class MainViewModel(initialTab: MainTab = MainTab.TASKS) : ViewModel() {

    private val _selectedTab = MutableStateFlow(initialTab)
    val selectedTab: StateFlow<MainTab> = _selectedTab.asStateFlow()

    /** „Back” e tratat de MainScreen doar pe tab-urile secundare: de acolo revine pe Task-uri (home). */
    val handlesBack: Boolean get() = _selectedTab.value != MainTab.TASKS

    fun onTabSelected(tab: MainTab) {
        _selectedTab.value = tab
    }

    /** Apăsare pe un task: trece pe hartă (centrarea o face MapViewModel.focusOnQuest). */
    fun onTaskOpened() {
        _selectedTab.value = MainTab.MAP
    }

    /** @return `true` dacă „Back” a fost consumat (am revenit pe Task-uri). */
    fun onBackPressed(): Boolean {
        if (!handlesBack) return false
        _selectedTab.value = MainTab.TASKS
        return true
    }
}
