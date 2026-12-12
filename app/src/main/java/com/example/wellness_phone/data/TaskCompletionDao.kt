package com.example.wellness_phone.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface TaskCompletionDao {
    @Query("SELECT DISTINCT taskId FROM task_completions")
    suspend fun getCompletedTaskIds(): List<String>

    @Query("SELECT DISTINCT taskId FROM task_completions")
    fun observeCompletedTaskIds(): Flow<List<String>>

    @Insert
    suspend fun insert(completion: TaskCompletionEntity): Long
}
