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

    @Insert
    suspend fun insertCompletion(completion: TaskCompletionEntity): Long

    @Query("SELECT * FROM task_completions WHERE completed_at_millis >= :fromMillis ORDER BY completed_at_millis, id")
    fun observeCompletionsSince(fromMillis: Long): Flow<List<TaskCompletionEntity>>
}
