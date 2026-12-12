package com.example.wellness_phone.viewmodel

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Bottom bar tabs in display order. */
enum class MainTab { TASKS, MAP, PROFILE }

class MainViewModel(initialTab: MainTab = MainTab.TASKS) : ViewModel() {

    private val _selectedTab = MutableStateFlow(initialTab)
    val selectedTab: StateFlow<MainTab> = _selectedTab.asStateFlow()

    private val _profileReselects = MutableStateFlow(0)

    /** Counts taps on Profile while it is already shown; Profile closes its sub-screen and scrolls up on each. */
    val profileReselects: StateFlow<Int> = _profileReselects.asStateFlow()

    private val _taskToFocus = MutableStateFlow<Long?>(null)

    /** A task the pause screen sent the user to; Tasks scrolls to it once, then calls [onTaskFocused]. */
    val taskToFocus: StateFlow<Long?> = _taskToFocus.asStateFlow()

    private val _tasksReselects = MutableStateFlow(0)

    /** Counts taps on Tasks while it is already shown; the task list scrolls up on each. */
    val tasksReselects: StateFlow<Int> = _tasksReselects.asStateFlow()

    /** Back is intercepted on secondary tabs to return to Tasks (home). */
    val handlesBack: Boolean get() = _selectedTab.value != MainTab.TASKS

    fun onTabSelected(tab: MainTab) {
        if (tab == _selectedTab.value) countReselect(tab)
        _selectedTab.value = tab
    }

    private fun countReselect(tab: MainTab) {
        when (tab) {
            MainTab.TASKS -> _tasksReselects.value++
            MainTab.PROFILE -> _profileReselects.value++
            MainTab.MAP -> Unit
        }
    }

    /** A notification, the pause screen or the Do Not Disturb settings asked for this tab. */
    fun showTabFromIntent(tab: MainTab) {
        _selectedTab.value = tab
    }

    fun focusTask(taskId: Long) {
        _taskToFocus.value = taskId
    }

    fun onTaskFocused() {
        _taskToFocus.value = null
    }

    /** The pager came to rest on [page] after a swipe (or a tap's slide); a swipe never counts as a reselect. */
    fun onPageSettled(page: Int) {
        _selectedTab.value = MainTab.entries.getOrNull(page) ?: return
    }

    fun onTaskOpened() {
        _selectedTab.value = MainTab.MAP
    }

    /** Returns `true` if Back was consumed by returning to Tasks. */
    fun onBackPressed(): Boolean {
        if (!handlesBack) return false
        _selectedTab.value = MainTab.TASKS
        return true
    }
}

/** A swipe would leave an open Profile sub-screen and lose its unsaved edits, so swiping waits until it is closed. */
fun isTabSwipeEnabled(selectedTab: MainTab, profileSubScreenOpen: Boolean): Boolean =
    !(selectedTab == MainTab.PROFILE && profileSubScreenOpen)
