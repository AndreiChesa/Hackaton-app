package com.example.wellness_phone.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "task_completions",
    indices = [Index(value = ["taskId"])],
)
data class TaskCompletionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val taskId: String,
    val completedAtMillis: Long,
    val verification: String,
) {
    companion object {
        const val VERIFICATION_IM_HERE = "im_here"
        const val VERIFICATION_MANUAL = "manual"
        const val VERIFICATION_DWELL_DEBUG = "dwell_debug"
    }
}
