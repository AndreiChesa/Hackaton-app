package com.example.wellness_phone.viewmodel

import com.example.wellness_phone.data.model.DefaultPreferences
import com.example.wellness_phone.data.model.PreferenceItem
import kotlinx.coroutines.ExperimentalCoroutinesApi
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
    fun `completing onboarding transitions live to main screen`() = runTest {
        val repository = FakePreferencesRepository(initial = null)
        val viewModel = AppViewModel(repository)
        advanceUntilIdle()
        assertEquals(StartDestination.ONBOARDING, viewModel.startDestination.value)

        repository.savePreferences(listOf(PreferenceItem("sport", "Sports", isEnabled = true)))
        advanceUntilIdle()

        assertEquals(StartDestination.MAIN, viewModel.startDestination.value)
    }

    @Test
    fun `saved preferences start on the main screen`() = runTest {
        val viewModel = AppViewModel(FakePreferencesRepository(listOf(PreferenceItem("sport", "Sports", isEnabled = true))))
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
        val repository = FakePreferencesRepository(readFailure = IOException("disk"))
        val viewModel = AppViewModel(repository)
        advanceUntilIdle()

        assertEquals(StartDestination.ONBOARDING, viewModel.startDestination.value)
    }
}
