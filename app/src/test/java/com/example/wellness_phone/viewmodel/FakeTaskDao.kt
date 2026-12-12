package com.example.wellness_phone.viewmodel

import com.example.wellness_phone.data.TaskCompletionEntity
import com.example.wellness_phone.data.TaskDao
import com.example.wellness_phone.data.TaskEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

class FakeTaskDao : TaskDao {
    private var nextTaskId = 1L
    private var nextCompletionId = 1L
    private val tasks = MutableStateFlow<List<TaskEntity>>(emptyList())
    val completions = MutableStateFlow<List<TaskCompletionEntity>>(emptyList())

    override suspend fun insertTask(task: TaskEntity): Long {
        val id = nextTaskId++
        tasks.value = tasks.value + task.copy(id = id)
        return id
    }

    override fun observeActiveTasks(): Flow<List<TaskEntity>> =
        tasks.map { list -> list.filter { !it.archived } }

    override suspend fun archiveTask(taskId: Long) {
        tasks.value = tasks.value.map { if (it.id == taskId) it.copy(archived = true) else it }
    }

    override suspend fun unarchiveTask(taskId: Long) {
        tasks.value = tasks.value.map { if (it.id == taskId) it.copy(archived = false) else it }
    }

    override suspend fun updateTask(taskId: Long, title: String, durationMinutes: Int) {
        tasks.value = tasks.value.map {
            if (it.id == taskId) it.copy(title = title, durationMinutes = durationMinutes) else it
        }
    }

    override suspend fun insertCompletion(completion: TaskCompletionEntity): Long {
        val id = nextCompletionId++
        completions.value = completions.value + completion.copy(id = id)
        return id
    }

    override fun observeCompletionsSince(fromMillis: Long): Flow<List<TaskCompletionEntity>> =
        completions.map { list -> list.filter { it.completedAtMillis >= fromMillis } }

    override suspend fun deleteCompletions(ids: List<Long>) {
        completions.value = completions.value.filterNot { it.id in ids }
    }

    override suspend fun deleteCompletionsAfter(afterMillis: Long) {
        completions.value = completions.value.filterNot { it.completedAtMillis > afterMillis }
    }

    override suspend fun archiveTasks(ids: List<Long>) {
        tasks.value = tasks.value.map { if (it.id in ids) it.copy(archived = true) else it }
    }

    override suspend fun deleteTasksWithoutCompletions(ids: List<Long>) {
        val withCompletions = completions.value.map { it.taskId }.toSet()
        tasks.value = tasks.value.filterNot { it.id in ids && it.id !in withCompletions }
    }
}
