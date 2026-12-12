package com.example.wellness_phone.viewmodel

import com.example.wellness_phone.data.model.DefaultPreferences
import com.example.wellness_phone.data.model.PreferenceItem
import com.example.wellness_phone.data.repository.PreferencesRepository
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class AppViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun `start destination is unknown until preferences are read`() {
        val viewModel = AppViewModel(FakePreferencesRepository())

        assertNull(viewModel.startDestination.value)
    }

    @Test
    fun `first run starts with onboarding`() = runTest {
        val viewModel = AppViewModel(FakePreferencesRepository(initial = null))
        advanceUntilIdle()

        assertEquals(StartDestination.ONBOARDING, viewModel.startDestination.value)
    }

    @Test
    fun `saved preferences start on the main screen`() = runTest {
        val viewModel = AppViewModel(FakePreferencesRepository(listOf(PreferenceItem("sport", "Sport", isEnabled = true))))
        advanceUntilIdle()

        assertEquals(StartDestination.MAIN, viewModel.startDestination.value)
    }

    @Test
    fun `skipped onboarding (nothing enabled) also starts on the main screen`() = runTest {
        val viewModel = AppViewModel(FakePreferencesRepository(DefaultPreferences.items))
        advanceUntilIdle()

        assertEquals(StartDestination.MAIN, viewModel.startDestination.value)
    }

    @Test
    fun `an empty saved list still counts as onboarding done`() = runTest {
        val viewModel = AppViewModel(FakePreferencesRepository(emptyList()))
        advanceUntilIdle()

        assertEquals(StartDestination.MAIN, viewModel.startDestination.value)
    }

    @Test
    fun `read error falls back to onboarding instead of crashing`() = runTest {
        val repository = mockk<PreferencesRepository> {
            every { observePreferences() } returns flow { throw IOException("disk") }
        }
        val viewModel = AppViewModel(repository)
        advanceUntilIdle()

        assertEquals(StartDestination.ONBOARDING, viewModel.startDestination.value)
    }
}
