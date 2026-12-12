package com.example.wellness_phone.data

import kotlinx.coroutines.flow.Flow
import java.time.Clock
import java.time.Instant

class TasksRepository(private val dao: TaskDao, private val clock: Clock) {

    fun observeActiveTasks(): Flow<List<TaskEntity>> = dao.observeActiveTasks()

    suspend fun addTask(
        title: String,
        durationMinutes: Int,
        place: TaskPlace? = null,
        source: TaskSource = TaskSource.OWN,
    ): Long = dao.insertTask(
        TaskEntity(
            title = title,
            durationMinutes = durationMinutes,
            place = place,
            source = source,
            createdAtMillis = clock.millis(),
        ),
    )

    suspend fun archiveTask(taskId: Long) = dao.archiveTask(taskId)

    // Undo of a delete: the task was only archived, so it comes back with its place and completions.
    suspend fun restoreTask(taskId: Long) = dao.unarchiveTask(taskId)

    suspend fun updateTask(taskId: Long, title: String, durationMinutes: Int) =
        dao.updateTask(taskId, title, durationMinutes)

    suspend fun completeTask(taskId: Long, verification: CompletionVerification): Long =
        dao.insertCompletion(
            TaskCompletionEntity(taskId = taskId, completedAtMillis = clock.millis(), verification = verification),
        )

    fun observeCompletionsSince(from: Instant): Flow<List<TaskCompletionEntity>> =
        dao.observeCompletionsSince(from.toEpochMilli())
}
