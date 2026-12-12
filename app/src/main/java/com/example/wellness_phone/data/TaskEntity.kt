package com.example.wellness_phone.data

import androidx.room.ColumnInfo
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.PrimaryKey

enum class TaskSource { OWN, SUGGESTED }

// Location never leaves the phone (issue #1).
data class TaskPlace(
    val name: String,
    val latitude: Double,
    val longitude: Double,
) {
    val isPinned: Boolean get() = name == PINNED_PLACE_NAME
}

// The stored name of a spot long-pressed on the map; the screens show it as "pinned on the map".
const val PINNED_PLACE_NAME = "Pinned on the map"

// Tasks are archived, never deleted, so completions keep their task.
@Entity(tableName = "tasks")
data class TaskEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    @ColumnInfo(name = "duration_minutes") val durationMinutes: Int,
    @Embedded(prefix = "place_") val place: TaskPlace?,
    val source: TaskSource = TaskSource.OWN,
    @ColumnInfo(name = "created_at_millis") val createdAtMillis: Long,
    val archived: Boolean = false,
)
