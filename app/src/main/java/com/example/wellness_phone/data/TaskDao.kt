package com.example.wellness_phone.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface TaskDao {
    @Insert
    suspend fun insertTask(task: TaskEntity): Long

    @Query("SELECT * FROM tasks WHERE archived = 0 ORDER BY created_at_millis, id")
    fun observeActiveTasks(): Flow<List<TaskEntity>>

    @Query("UPDATE tasks SET archived = 1 WHERE id = :taskId")
    suspend fun archiveTask(taskId: Long)

    @Query("UPDATE tasks SET archived = 0 WHERE id = :taskId")
    suspend fun unarchiveTask(taskId: Long)

    // The place and the past completions stay as they are.
    @Query("UPDATE tasks SET title = :title, duration_minutes = :durationMinutes WHERE id = :taskId")
    suspend fun updateTask(taskId: Long, title: String, durationMinutes: Int)

    @Insert
    suspend fun insertCompletion(completion: TaskCompletionEntity): Long

    @Query("SELECT * FROM task_completions WHERE completed_at_millis >= :fromMillis ORDER BY completed_at_millis, id")
    fun observeCompletionsSince(fromMillis: Long): Flow<List<TaskCompletionEntity>>

    @Query("DELETE FROM task_completions WHERE id IN (:ids)")
    suspend fun deleteCompletions(ids: List<Long>)

    @Query("DELETE FROM task_completions WHERE completed_at_millis > :afterMillis")
    suspend fun deleteCompletionsAfter(afterMillis: Long)

    @Query("UPDATE tasks SET archived = 1 WHERE id IN (:ids)")
    suspend fun archiveTasks(ids: List<Long>)

    // Tasks that still have a completion stay, archived: tasks are never deleted from under their completions.
    @Query("DELETE FROM tasks WHERE id IN (:ids) AND id NOT IN (SELECT task_id FROM task_completions)")
    suspend fun deleteTasksWithoutCompletions(ids: List<Long>)
}
