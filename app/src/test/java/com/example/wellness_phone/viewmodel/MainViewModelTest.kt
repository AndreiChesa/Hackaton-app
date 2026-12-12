package com.example.wellness_phone.viewmodel

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MainViewModelTest {

    private val viewModel = MainViewModel()

    @Test
    fun `tasks is the initial (home) tab`() {
        assertEquals(MainTab.TASKS, viewModel.selectedTab.value)
    }

    @Test
    fun `tabs keep the order Tasks, Map, Profile used for the slide direction`() {
        assertEquals(listOf(MainTab.TASKS, MainTab.MAP, MainTab.PROFILE), MainTab.entries)
    }

    @Test
    fun `selecting each tab updates the selected tab`() {
        MainTab.entries.forEach { tab ->
            viewModel.onTabSelected(tab)
            assertEquals(tab, viewModel.selectedTab.value)
        }
    }

    @Test
    fun `selecting the current tab again keeps it`() {
        viewModel.onTabSelected(MainTab.PROFILE)

        viewModel.onTabSelected(MainTab.PROFILE)

        assertEquals(MainTab.PROFILE, viewModel.selectedTab.value)
    }

    @Test
    fun `tapping Profile while it is shown counts a reselect`() {
        viewModel.onTabSelected(MainTab.PROFILE)
        assertEquals(0, viewModel.profileReselects.value)

        viewModel.onTabSelected(MainTab.PROFILE)

        assertEquals(1, viewModel.profileReselects.value)
    }

    @Test
    fun `switching to Profile from another tab is not a reselect`() {
        viewModel.onTabSelected(MainTab.MAP)
        viewModel.onTabSelected(MainTab.PROFILE)
        viewModel.onTabSelected(MainTab.TASKS)
        viewModel.onTabSelected(MainTab.TASKS)

        assertEquals(0, viewModel.profileReselects.value)
    }

    @Test
    fun `tapping Tasks while it is shown counts a reselect for Tasks only`() {
        viewModel.onTabSelected(MainTab.TASKS)

        assertEquals(1, viewModel.tasksReselects.value)
        assertEquals(0, viewModel.profileReselects.value)
    }

    @Test
    fun `opening a task switches to the map`() {
        viewModel.onTabSelected(MainTab.TASKS)

        viewModel.onTaskOpened()

        assertEquals(MainTab.MAP, viewModel.selectedTab.value)
    }

    @Test
    fun `back from Map or Profile returns to Tasks`() {
        listOf(MainTab.MAP, MainTab.PROFILE).forEach { tab ->
            viewModel.onTabSelected(tab)
            assertTrue(viewModel.handlesBack)

            assertTrue(viewModel.onBackPressed())
            assertEquals(MainTab.TASKS, viewModel.selectedTab.value)
        }
    }

    @Test
    fun `back on Tasks is not consumed so the app can close`() {
        assertFalse(viewModel.handlesBack)
        assertFalse(viewModel.onBackPressed())
        assertEquals(MainTab.TASKS, viewModel.selectedTab.value)
    }

    @Test
    fun `a different initial tab can be set`() {
        assertEquals(MainTab.PROFILE, MainViewModel(initialTab = MainTab.PROFILE).selectedTab.value)
    }

    @Test
    fun `a tab asked for by an intent is shown`() {
        viewModel.onTabSelected(MainTab.MAP)

        viewModel.showTabFromIntent(MainTab.TASKS)

        assertEquals(MainTab.TASKS, viewModel.selectedTab.value)
    }

    @Test
    fun `a swipe that settles on a page selects that tab`() {
        viewModel.onPageSettled(MainTab.MAP.ordinal)

        assertEquals(MainTab.MAP, viewModel.selectedTab.value)
    }

    @Test
    fun `swiping onto Profile does not count as a reselect`() {
        viewModel.onTabSelected(MainTab.PROFILE)

        viewModel.onPageSettled(MainTab.PROFILE.ordinal)

        assertEquals(0, viewModel.profileReselects.value)
    }

    @Test
    fun `after a swipe away from Tasks, Back returns to Tasks`() {
        viewModel.onPageSettled(MainTab.PROFILE.ordinal)

        assertTrue(viewModel.onBackPressed())
        assertEquals(MainTab.TASKS, viewModel.selectedTab.value)
    }

    @Test
    fun `a page outside the tabs is ignored`() {
        viewModel.onPageSettled(MainTab.entries.size)

        assertEquals(MainTab.TASKS, viewModel.selectedTab.value)
    }

    @Test
    fun `swiping is off only while a Profile sub-screen is shown`() {
        assertFalse(isTabSwipeEnabled(MainTab.PROFILE, profileSubScreenOpen = true))
        assertTrue(isTabSwipeEnabled(MainTab.PROFILE, profileSubScreenOpen = false))
        assertTrue(isTabSwipeEnabled(MainTab.TASKS, profileSubScreenOpen = true))
        assertTrue(isTabSwipeEnabled(MainTab.MAP, profileSubScreenOpen = false))
    }

    @Test
    fun `a task sent from the pause screen is focused once`() {
        viewModel.focusTask(7L)
        assertEquals(7L, viewModel.taskToFocus.value)

        viewModel.onTaskFocused()

        assertEquals(null, viewModel.taskToFocus.value)
    }
}
