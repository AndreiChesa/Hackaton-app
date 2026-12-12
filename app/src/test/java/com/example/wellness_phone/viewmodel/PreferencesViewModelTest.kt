package com.example.wellness_phone.viewmodel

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

    private fun TestScope.profile(
        repository: PreferencesRepository = FakePreferencesRepository(saved),
    ): PreferencesViewModel =
        PreferencesViewModel(repository, newId).also { advanceUntilIdle() }

    private fun failingRepository(initial: List<PreferenceItem> = saved) =
        FakePreferencesRepository(initial = initial, saveFailure = IOException("disk full"))

    private fun PreferencesViewModel.state() = uiState.value
    private fun PreferencesViewModel.item(name: String) = state().items.first { it.name == name }

    private fun PreferencesViewModel.add(name: String) {
        onAddPreferenceClicked()
        onNewPreferenceNameChanged(name)
        onAddPreferenceConfirmed()
    }

    // ---------- Initial state ----------

    @Test
    fun `profile shows the saved list with save disabled`() = runTest {
        val viewModel = profile()

        with(viewModel.state()) {
            assertFalse(isLoading)
            assertEquals(saved, items)
            assertEquals(2, enabledCount)
            assertFalse(hasUnsavedChanges)
            assertFalse(canSave)
        }
    }

    @Test
    fun `nothing saved yet shows an empty list`() = runTest {
        val viewModel = profile(FakePreferencesRepository())

        assertEquals(emptyList<PreferenceItem>(), viewModel.state().items)
        assertFalse(viewModel.state().canSave)
    }

    @Test
    fun `buttons are disabled while preferences are loading`() {
        val viewModel = PreferencesViewModel(FakePreferencesRepository(saved))

        viewModel.onPreferenceToggled("sport")
        viewModel.onAddPreferenceClicked()

        with(viewModel.state()) {
            assertTrue(isLoading)
            assertFalse(canSave)
            assertNull(addDialog)
        }
    }

    @Test
    fun `read error is treated as an empty list`() = runTest {
        val repository = FakePreferencesRepository(readFailure = IOException("disk"))

        val viewModel = profile(repository)

        assertFalse(viewModel.state().isLoading)
        assertEquals(emptyList<PreferenceItem>(), viewModel.state().items)
    }

    @Test
    fun `an external change is shown when there are no local edits`() = runTest {
        val repository = FakePreferencesRepository(saved)
        val viewModel = profile(repository)
        val updated = saved + PreferenceItem("4", "Music", isEnabled = true)

        repository.emitExternal(updated)
        advanceUntilIdle()

        assertEquals(updated, viewModel.state().items)
    }

    @Test
    fun `an external change does not overwrite local edits`() = runTest {
        val repository = FakePreferencesRepository(saved)
        val viewModel = profile(repository)
        viewModel.add("Box")

        repository.emitExternal(saved + PreferenceItem("4", "Music", isEnabled = true))
        advanceUntilIdle()

        assertEquals("Box", viewModel.state().items.last().name)
        assertTrue(viewModel.state().hasUnsavedChanges)
    }

    // ---------- Toggle ----------

    @Test
    fun `toggling enables save and toggling back disables it`() = runTest {
        val viewModel = profile()

        viewModel.onPreferenceToggled("reading")
        assertTrue(viewModel.item("Reading").isEnabled)
        assertTrue(viewModel.state().canSave)

        viewModel.onPreferenceToggled("reading")
        assertFalse(viewModel.item("Reading").isEnabled)
        assertFalse(viewModel.state().canSave)
    }

    @Test
    fun `discarding puts the stored list back`() = runTest {
        val viewModel = profile()
        viewModel.onPreferenceToggled("reading")
        viewModel.add("Climbing")

        viewModel.onDiscardChanges()

        assertEquals(saved, viewModel.state().items)
        assertFalse(viewModel.state().hasUnsavedChanges)
    }

    @Test
    fun `toggling an unknown id changes nothing`() = runTest {
        val viewModel = profile()

        viewModel.onPreferenceToggled("missing")

        assertEquals(saved, viewModel.state().items)
    }

    // ---------- Add ----------

    @Test
    fun `add opens an empty dialog with the add button disabled`() = runTest {
        val viewModel = profile()

        viewModel.onAddPreferenceClicked()

        assertEquals("", viewModel.state().addDialog!!.name)
        assertFalse(viewModel.state().addDialog!!.canConfirm)
    }

    @Test
    fun `new preference is added at the end, already enabled`() = runTest {
        val viewModel = profile()

        viewModel.add("Box")

        assertEquals(PreferenceItem("custom-1", "Box", isEnabled = true), viewModel.state().items.last())
        assertNull(viewModel.state().addDialog)
        assertTrue(viewModel.state().canSave)
    }

    @Test
    fun `new preference name is trimmed and spaces are collapsed`() = runTest {
        val viewModel = profile()

        viewModel.add("   Thai    boxing  ")

        assertEquals("Thai boxing", viewModel.state().items.last().name)
    }

    @Test
    fun `empty name is not added and the dialog stays open`() = runTest {
        val viewModel = profile()

        viewModel.add("   ")

        assertEquals(saved.size, viewModel.state().items.size)
        assertEquals(PreferenceNameError.EMPTY, viewModel.state().addDialog?.error)
    }

    @Test
    fun `duplicate name is rejected regardless of case`() = runTest {
        val viewModel = profile()

        viewModel.add("sPoRtS")

        assertEquals(saved.size, viewModel.state().items.size)
        assertEquals(PreferenceNameError.DUPLICATE, viewModel.state().addDialog?.error)
    }

    @Test
    fun `duplicate name is rejected without diacritics`() = runTest {
        val viewModel = profile()
        viewModel.add("Café")

        viewModel.add("cafe")

        assertEquals(1, viewModel.state().items.count { it.name.equals("Café", ignoreCase = true) })
        assertEquals(PreferenceNameError.DUPLICATE, viewModel.state().addDialog?.error)
    }

    @Test
    fun `typing shows duplicate errors live and clears them for a new name`() = runTest {
        val viewModel = profile()
        viewModel.onAddPreferenceClicked()

        viewModel.onNewPreferenceNameChanged("Reading")
        assertEquals(PreferenceNameError.DUPLICATE, viewModel.state().addDialog?.error)

        viewModel.onNewPreferenceNameChanged("Reading SF")
        assertNull(viewModel.state().addDialog?.error)
        assertTrue(viewModel.state().addDialog!!.canConfirm)
    }

    @Test
    fun `typed name is cut at the maximum length`() = runTest {
        val viewModel = profile()
        viewModel.onAddPreferenceClicked()

        viewModel.onNewPreferenceNameChanged("a".repeat(MAX_PREFERENCE_NAME_LENGTH + 10))

        assertEquals(MAX_PREFERENCE_NAME_LENGTH, viewModel.state().addDialog!!.name.length)
    }

    @Test
    fun `dismissing the dialog adds nothing`() = runTest {
        val viewModel = profile()
        viewModel.onAddPreferenceClicked()
        viewModel.onNewPreferenceNameChanged("Box")

        viewModel.onAddPreferenceDismissed()

        assertNull(viewModel.state().addDialog)
        assertEquals(saved, viewModel.state().items)
    }

    // ---------- Delete ----------

    @Test
    fun `deleting removes a preference`() = runTest {
        val viewModel = profile()

        viewModel.onPreferenceDeleted("reading")

        assertTrue(viewModel.state().items.none { it.id == "reading" })
        assertEquals(saved.size - 1, viewModel.state().items.size)
    }

    @Test
    fun `a deleted name can be added again`() = runTest {
        val viewModel = profile()
        viewModel.onPreferenceDeleted("sport")

        viewModel.add("Sports")

        assertTrue(viewModel.state().items.last().let { it.name == "Sports" && it.isEnabled })
    }

    // ---------- Save ----------

    @Test
    fun `custom preference is persisted on save`() = runTest {
        val repository = FakePreferencesRepository(saved)
        val viewModel = profile(repository)
        viewModel.add("Swimming")

        viewModel.onSaveChanges()
        advanceUntilIdle()

        assertEquals(saved + PreferenceItem("custom-1", "Swimming", isEnabled = true), repository.saved)
        with(viewModel.state()) {
            assertTrue(showSavedConfirmation)
            assertFalse(hasUnsavedChanges)
            assertFalse(isSaving)
        }
    }

    @Test
    fun `deleted preference is gone after save`() = runTest {
        val repository = FakePreferencesRepository(saved)
        val viewModel = profile(repository)
        viewModel.onPreferenceDeleted("custom-yoga")

        viewModel.onSaveChanges()
        advanceUntilIdle()

        assertTrue(repository.saved.none { it.id == "custom-yoga" })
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
    fun `cannot save when no interest is enabled`() = runTest {
        val repository = FakePreferencesRepository(saved)
        val viewModel = profile(repository)
        saved.forEach { viewModel.onPreferenceDeleted(it.id) }

        assertFalse(viewModel.state().canSave)
        viewModel.onSaveChanges()
        advanceUntilIdle()

        assertEquals(0, repository.saveCount)
        assertFalse(viewModel.state().showSavedConfirmation)
    }

    @Test
    fun `onSavedConfirmationHandled clears the confirmation`() = runTest {
        val viewModel = profile()
        viewModel.onPreferenceToggled("reading")
        viewModel.onSaveChanges()
        advanceUntilIdle()
        assertTrue(viewModel.state().showSavedConfirmation)

        viewModel.onSavedConfirmationHandled()

        assertFalse(viewModel.state().showSavedConfirmation)
    }

    @Test
    fun `save failure shows a message, no confirmation, changes kept`() = runTest {
        val viewModel = profile(failingRepository())
        viewModel.add("Box")

        viewModel.onSaveChanges()
        advanceUntilIdle()

        with(viewModel.state()) {
            assertNotNull(message)
            assertFalse(showSavedConfirmation)
            assertFalse(isSaving)
            assertTrue(hasUnsavedChanges)
            assertEquals("Box", items.last().name)
        }
    }

    @Test
    fun `onMessageShown clears the message`() = runTest {
        val viewModel = profile(failingRepository())
        viewModel.add("Box")
        viewModel.onSaveChanges()
        advanceUntilIdle()

        viewModel.onMessageShown()

        assertNull(viewModel.state().message)
    }
}
