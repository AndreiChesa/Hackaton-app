package com.example.wellness_phone.viewmodel

import com.example.wellness_phone.data.model.DefaultPreferences
import com.example.wellness_phone.data.model.PreferenceItem
import com.example.wellness_phone.data.repository.PreferencesRepository
import com.example.wellness_phone.util.MAX_PREFERENCE_NAME_LENGTH
import com.example.wellness_phone.util.PreferenceNameError
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class PreferencesViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val saved = listOf(
        PreferenceItem("sport", "Sports", isEnabled = true),
        PreferenceItem("reading", "Reading"),
        PreferenceItem("custom-yoga", "Yoga", isEnabled = true),
    )

    private var idCounter = 0
    private val newId: () -> String = { "custom-${++idCounter}" }

    private fun TestScope.onboarding(
        repository: PreferencesRepository = FakePreferencesRepository(),
    ): PreferencesViewModel =
        PreferencesViewModel(repository, PreferencesMode.ONBOARDING, newId).also { advanceUntilIdle() }

    private fun TestScope.profile(
        repository: PreferencesRepository = FakePreferencesRepository(saved),
    ): PreferencesViewModel =
        PreferencesViewModel(repository, PreferencesMode.PROFILE, newId).also { advanceUntilIdle() }

    private fun failingRepository(initial: List<PreferenceItem>? = null) =
        FakePreferencesRepository(initial = initial, saveFailure = IOException("disk full"))

    private fun PreferencesViewModel.state() = uiState.value
    private fun PreferencesViewModel.item(name: String) = state().items.first { it.name == name }

    private fun PreferencesViewModel.add(name: String) {
        onAddPreferenceClicked()
        onNewPreferenceNameChanged(name)
        onAddPreferenceConfirmed()
    }

    // ---------- Stare inițială ----------

    @Test
    fun `onboarding starts with the default preferences, all disabled`() = runTest {
        val viewModel = onboarding()

        with(viewModel.state()) {
            assertEquals(PreferencesMode.ONBOARDING, mode)
            assertFalse(isLoading)
            assertEquals(listOf("Sports", "Reading", "Nature", "Walking", "Relaxation"), items.map { it.name })
            assertEquals(0, enabledCount)
            assertFalse(canContinue)
        }
    }

    @Test
    fun `buttons are disabled while preferences are loading`() {
        val viewModel = PreferencesViewModel(FakePreferencesRepository(), PreferencesMode.ONBOARDING)

        viewModel.onPreferenceToggled("sport")
        viewModel.onAddPreferenceClicked()

        with(viewModel.state()) {
            assertTrue(isLoading)
            assertFalse(canContinue)
            assertFalse(canSave)
            assertNull(addDialog)
        }
    }

    @Test
    fun `read error is treated as nothing saved`() = runTest {
        val repository = FakePreferencesRepository(readFailure = IOException("disk"))

        val viewModel = onboarding(repository)

        assertNull(viewModel.state().savedItems)
        assertEquals(DefaultPreferences.items, viewModel.state().items)
    }

    // ---------- Activare / dezactivare ----------

    @Test
    fun `tapping a preference enables it and allows continue`() = runTest {
        val viewModel = onboarding()

        viewModel.onPreferenceToggled("sport")

        assertTrue(viewModel.item("Sports").isEnabled)
        assertTrue(viewModel.state().canContinue)
    }

    @Test
    fun `tapping it again disables it`() = runTest {
        val viewModel = onboarding()
        viewModel.onPreferenceToggled("sport")

        viewModel.onPreferenceToggled("sport")

        assertFalse(viewModel.item("Sports").isEnabled)
        assertFalse(viewModel.state().canContinue)
    }

    @Test
    fun `toggling an unknown id changes nothing`() = runTest {
        val viewModel = onboarding()

        viewModel.onPreferenceToggled("nu-exista")

        assertEquals(DefaultPreferences.items, viewModel.state().items)
    }

    // ---------- Adăugare ----------

    @Test
    fun `add opens an empty dialog with the add button disabled`() = runTest {
        val viewModel = onboarding()

        viewModel.onAddPreferenceClicked()

        assertEquals("", viewModel.state().addDialog!!.name)
        assertFalse(viewModel.state().addDialog!!.canConfirm)
    }

    @Test
    fun `new preference is added at the end, already enabled`() = runTest {
        val viewModel = onboarding()

        viewModel.add("Box")

        val added = viewModel.state().items.last()
        assertEquals(PreferenceItem("custom-1", "Box", isEnabled = true), added)
        assertNull(viewModel.state().addDialog)
        assertTrue(viewModel.state().canContinue)
    }

    @Test
    fun `new preference name is trimmed and spaces are collapsed`() = runTest {
        val viewModel = onboarding()

        viewModel.add("   Box    tailandez  ")

        assertEquals("Box tailandez", viewModel.state().items.last().name)
    }

    @Test
    fun `empty name is not added and the dialog stays open`() = runTest {
        val viewModel = onboarding()

        viewModel.add("   ")

        assertEquals(DefaultPreferences.items.size, viewModel.state().items.size)
        assertEquals(PreferenceNameError.EMPTY, viewModel.state().addDialog?.error)
    }

    @Test
    fun `duplicate name is rejected regardless of case`() = runTest {
        val viewModel = onboarding()

        viewModel.add("sPoRtS")

        assertEquals(DefaultPreferences.items.size, viewModel.state().items.size)
        assertEquals(PreferenceNameError.DUPLICATE, viewModel.state().addDialog?.error)
    }

    @Test
    fun `duplicate name is rejected without diacritics`() = runTest {
        val viewModel = onboarding()
        viewModel.add("Café")

        viewModel.add("cafe")

        assertEquals(1, viewModel.state().items.count { it.name.equals("Café", ignoreCase = true) })
        assertEquals(PreferenceNameError.DUPLICATE, viewModel.state().addDialog?.error)
    }

    @Test
    fun `adding the same custom name twice keeps only one`() = runTest {
        val viewModel = onboarding()
        viewModel.add("Box")

        viewModel.add("box")

        assertEquals(1, viewModel.state().items.count { it.name.equals("Box", ignoreCase = true) })
    }

    @Test
    fun `typing shows duplicate errors live and clears them for a new name`() = runTest {
        val viewModel = onboarding()
        viewModel.onAddPreferenceClicked()

        viewModel.onNewPreferenceNameChanged("Reading")
        assertEquals(PreferenceNameError.DUPLICATE, viewModel.state().addDialog?.error)

        viewModel.onNewPreferenceNameChanged("Reading SF")
        assertNull(viewModel.state().addDialog?.error)
        assertTrue(viewModel.state().addDialog!!.canConfirm)
    }

    @Test
    fun `typed name is cut at the maximum length`() = runTest {
        val viewModel = onboarding()
        viewModel.onAddPreferenceClicked()

        viewModel.onNewPreferenceNameChanged("a".repeat(MAX_PREFERENCE_NAME_LENGTH + 10))

        assertEquals(MAX_PREFERENCE_NAME_LENGTH, viewModel.state().addDialog!!.name.length)
    }

    @Test
    fun `dismissing the dialog adds nothing`() = runTest {
        val viewModel = onboarding()
        viewModel.onAddPreferenceClicked()
        viewModel.onNewPreferenceNameChanged("Box")

        viewModel.onAddPreferenceDismissed()

        assertNull(viewModel.state().addDialog)
        assertEquals(DefaultPreferences.items, viewModel.state().items)
    }

    // ---------- Ștergere ----------

    @Test
    fun `deleting removes a default preference`() = runTest {
        val viewModel = onboarding()

        viewModel.onPreferenceDeleted("reading")

        assertTrue(viewModel.state().items.none { it.id == "reading" })
        assertEquals(DefaultPreferences.items.size - 1, viewModel.state().items.size)
    }

    @Test
    fun `deleting the only enabled preference disables continue`() = runTest {
        val viewModel = onboarding()
        viewModel.add("Box")

        viewModel.onPreferenceDeleted("custom-1")

        assertFalse(viewModel.state().canContinue)
    }

    @Test
    fun `a deleted name can be added again`() = runTest {
        val viewModel = onboarding()
        viewModel.onPreferenceDeleted("sport")

        viewModel.add("Sports")

        assertTrue(viewModel.state().items.last().let { it.name == "Sports" && it.isEnabled })
    }

    // ---------- Onboarding: save ----------

    @Test
    fun `continue saves the exact list and signals done`() = runTest {
        val repository = FakePreferencesRepository()
        val viewModel = onboarding(repository)
        viewModel.onPreferenceToggled("nature")
        viewModel.onPreferenceDeleted("reading")
        viewModel.add("Box")

        viewModel.onContinue()
        advanceUntilIdle()

        val expected = DefaultPreferences.items
            .filterNot { it.id == "reading" }
            .map { if (it.id == "nature") it.copy(isEnabled = true) else it } +
            PreferenceItem("custom-1", "Box", isEnabled = true)
        assertEquals(expected, repository.saved)
        assertTrue(viewModel.state().isDone)
        assertFalse(viewModel.state().showSavedConfirmation)
    }

    @Test
    fun `continue does nothing when no preference is enabled`() = runTest {
        val repository = FakePreferencesRepository()
        val viewModel = onboarding(repository)

        viewModel.onContinue()
        advanceUntilIdle()

        assertEquals(0, repository.saveCount)
        assertFalse(viewModel.state().isDone)
    }

    @Test
    fun `onboarding save failure shows a message and keeps the list`() = runTest {
        val viewModel = onboarding(failingRepository())
        viewModel.onPreferenceToggled("sport")

        viewModel.onContinue()
        advanceUntilIdle()

        with(viewModel.state()) {
            assertFalse(isDone)
            assertFalse(isSaving)
            assertNotNull(message)
            assertTrue(items.first { it.id == "sport" }.isEnabled)
        }
    }

    @Test
    fun `skip saves the defaults so onboarding is not shown again`() = runTest {
        val repository = FakePreferencesRepository()
        val viewModel = onboarding(repository)
        viewModel.onPreferenceToggled("sport")
        viewModel.add("Box")

        viewModel.onSkip()
        advanceUntilIdle()

        assertEquals(DefaultPreferences.items, repository.saved)
        assertTrue(viewModel.state().isDone)
    }

    @Test
    fun `onDoneHandled and onMessageShown reset the one-time events`() = runTest {
        val viewModel = onboarding()
        viewModel.onSkip()
        advanceUntilIdle()

        viewModel.onDoneHandled()
        viewModel.onMessageShown()

        assertFalse(viewModel.state().isDone)
        assertNull(viewModel.state().message)
    }

    // ---------- Profil ----------

    @Test
    fun `profile shows the saved list with save disabled`() = runTest {
        val viewModel = profile()

        with(viewModel.state()) {
            assertEquals(saved, items)
            assertFalse(hasUnsavedChanges)
            assertFalse(canSave)
        }
    }

    @Test
    fun `toggling in profile enables save and toggling back disables it`() = runTest {
        val viewModel = profile()

        viewModel.onPreferenceToggled("reading")
        assertTrue(viewModel.state().canSave)

        viewModel.onPreferenceToggled("reading")
        assertFalse(viewModel.state().canSave)
    }

    @Test
    fun `custom preference added in profile is persisted on save`() = runTest {
        val repository = FakePreferencesRepository(saved)
        val viewModel = profile(repository)
        viewModel.add("Înot")

        viewModel.onSaveChanges()
        advanceUntilIdle()

        assertEquals(saved + PreferenceItem("custom-1", "Înot", isEnabled = true), repository.saved)
        with(viewModel.state()) {
            assertFalse(isDone) // rămâne pe tab
            assertTrue(showSavedConfirmation)
            assertFalse(hasUnsavedChanges)
        }
    }

    @Test
    fun `deleted preference is gone after save`() = runTest {
        val repository = FakePreferencesRepository(saved)
        val viewModel = profile(repository)
        viewModel.onPreferenceDeleted("custom-yoga")

        viewModel.onSaveChanges()
        advanceUntilIdle()

        assertTrue(repository.saved!!.none { it.id == "custom-yoga" })
    }

    @Test
    fun `a new change after saving hides the confirmation`() = runTest {
        val viewModel = profile()
        viewModel.onPreferenceToggled("reading")
        viewModel.onSaveChanges()
        advanceUntilIdle()

        viewModel.onPreferenceToggled("sport")

        assertFalse(viewModel.state().showSavedConfirmation)
        assertTrue(viewModel.state().canSave)
    }

    @Test
    fun `save without changes does nothing`() = runTest {
        val repository = FakePreferencesRepository(saved)
        val viewModel = profile(repository)

        viewModel.onSaveChanges()
        advanceUntilIdle()

        assertEquals(0, repository.saveCount)
    }

    @Test
    fun `profile can delete everything and save an empty list`() = runTest {
        val repository = FakePreferencesRepository(saved)
        val viewModel = profile(repository)
        saved.forEach { viewModel.onPreferenceDeleted(it.id) }

        viewModel.onSaveChanges()
        advanceUntilIdle()

        assertEquals(emptyList<PreferenceItem>(), repository.saved)
        assertTrue(viewModel.state().showSavedConfirmation)
    }

    @Test
    fun `profile save failure shows a message, no confirmation, changes kept`() = runTest {
        val viewModel = profile(failingRepository(initial = saved))
        viewModel.add("Box")

        viewModel.onSaveChanges()
        advanceUntilIdle()

        with(viewModel.state()) {
            assertNotNull(message)
            assertFalse(showSavedConfirmation)
            assertTrue(hasUnsavedChanges)
            assertEquals("Box", items.last().name)
        }
    }

    @Test
    fun `onboarding actions are ignored in profile mode`() = runTest {
        val repository = FakePreferencesRepository(saved)
        val viewModel = profile(repository)
        viewModel.onPreferenceToggled("reading")

        viewModel.onContinue()
        viewModel.onSkip()
        advanceUntilIdle()

        assertEquals(0, repository.saveCount)
        assertFalse(viewModel.state().isDone)
    }
}
