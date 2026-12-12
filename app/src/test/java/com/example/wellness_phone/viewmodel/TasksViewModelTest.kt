package com.example.wellness_phone.viewmodel

import com.example.wellness_phone.backend.BackendResult
import com.example.wellness_phone.backend.ResponseSource
import com.example.wellness_phone.backend.Suggestion
import com.example.wellness_phone.backend.SuggestionsRequest
import com.example.wellness_phone.backend.SuggestionsResponse
import com.example.wellness_phone.data.TaskSource
import com.example.wellness_phone.data.TasksRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class TasksViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val walk = Suggestion("Short walk", 10, "Around the block, no phone.")
    private val read = Suggestion("Read 10 pages", 15, "The book you started.")
    private val request = SuggestionsRequest(listOf("Reading"), 30)

    private lateinit var taskDao: FakeTaskDao
    private lateinit var tasksRepository: TasksRepository
    private var requestsSent = 0

    private fun TestScope.createViewModel(
        buildRequest: suspend () -> SuggestionsRequest? = { request },
        fetch: suspend (SuggestionsRequest) -> BackendResult<SuggestionsResponse> = {
            BackendResult.Fresh(SuggestionsResponse(listOf(walk, read), ResponseSource.AI))
        },
        enabledInterests: Flow<List<String>> = flowOf(emptyList()),
    ): TasksViewModel {
        taskDao = FakeTaskDao()
        tasksRepository = TasksRepository(taskDao, SchedulerClock(testScheduler))
        val vm = TasksViewModel(
            tasksRepository = tasksRepository,
            buildSuggestionsRequest = buildRequest,
            fetchSuggestions = {
                requestsSent++
                fetch(it)
            },
            enabledInterests = enabledInterests,
        )
        advanceUntilIdle()
        return vm
    }

    @Test
    fun `fresh suggestions from the backend are shown`() = runTest {
        val vm = createViewModel()

        assertEquals(listOf(walk, read), vm.uiState.value.suggestions)
    }

    @Test
    fun `a cached answer is shown when the backend is offline`() = runTest {
        val vm = createViewModel(
            fetch = { BackendResult.Cached(SuggestionsResponse(listOf(read), ResponseSource.FALLBACK), null) },
        )

        assertEquals(listOf(read), vm.uiState.value.suggestions)
    }

    @Test
    fun `nothing available hides the suggestions`() = runTest {
        val vm = createViewModel(fetch = { BackendResult.Unavailable })

        assertTrue(vm.uiState.value.suggestions.isEmpty())
    }

    @Test
    fun `no enabled interest sends no request and hides the suggestions`() = runTest {
        val vm = createViewModel(buildRequest = { null })

        assertEquals(0, requestsSent)
        assertTrue(vm.uiState.value.suggestions.isEmpty())
    }

    @Test
    fun `an error while building or fetching hides the suggestions without crashing`() = runTest {
        val failingBuild = createViewModel(buildRequest = { throw IOException("database closed") })
        assertTrue(failingBuild.uiState.value.suggestions.isEmpty())

        val failingFetch = createViewModel(fetch = { throw IOException("timeout") })
        assertTrue(failingFetch.uiState.value.suggestions.isEmpty())
    }

    @Test
    fun `one tap adds a suggestion as a SUGGESTED task and takes it off the card`() = runTest {
        val vm = createViewModel()

        vm.addSuggestion(walk)
        advanceUntilIdle()

        val task = tasksRepository.observeActiveTasks().first().single()
        assertEquals("Short walk", task.title)
        assertEquals(10, task.durationMinutes)
        assertEquals(TaskSource.SUGGESTED, task.source)
        assertNull(task.place)
        assertEquals(listOf(read), vm.uiState.value.suggestions)
    }

    @Test
    fun `a double tap adds the suggestion only once`() = runTest {
        val vm = createViewModel()

        vm.addSuggestion(walk)
        vm.addSuggestion(walk)
        advanceUntilIdle()

        assertEquals(1, tasksRepository.observeActiveTasks().first().size)
    }

    @Test
    fun `a suggestion that is already an active task is not offered`() = runTest {
        val vm = createViewModel()

        tasksRepository.addTask("  read 10 PAGES ", 15)
        advanceUntilIdle()

        assertEquals(listOf(walk), vm.uiState.value.suggestions)
    }

    @Test
    fun `suggestions reload when enabled interests change`() = runTest {
        val interests = MutableStateFlow<List<String>>(emptyList())
        val vm = createViewModel(
            buildRequest = {
                val current = interests.value
                if (current.isEmpty()) null else SuggestionsRequest(current, 30)
            },
            enabledInterests = interests,
        )
        assertTrue(vm.uiState.value.suggestions.isEmpty())
        assertEquals(0, requestsSent)

        interests.value = listOf("Reading")
        advanceUntilIdle()

        assertEquals(1, requestsSent)
        assertEquals(listOf(walk, read), vm.uiState.value.suggestions)
    }

    @Test
    fun `choosing a suggestion the user already has as a task adds no copy`() = runTest {
        val vm = createViewModel()
        tasksRepository.addTask("SHORT WALK", 20)

        vm.addSuggestion(walk)
        advanceUntilIdle()

        assertEquals(listOf("SHORT WALK"), tasksRepository.observeActiveTasks().first().map { it.title })
    }
}
