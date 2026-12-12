package com.example.wellness_phone.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

enum class CompletionVerification { MANUAL, IM_HERE, PHONE_DOWN }

@Entity(
    tableName = "task_completions",
    foreignKeys = [ForeignKey(entity = TaskEntity::class, parentColumns = ["id"], childColumns = ["task_id"])],
    indices = [Index("task_id"), Index("completed_at_millis")],
)
data class TaskCompletionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "task_id") val taskId: Long,
    @ColumnInfo(name = "completed_at_millis") val completedAtMillis: Long,
    val verification: CompletionVerification,
)
