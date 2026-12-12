package com.example.wellness_phone.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

// kind is a NotificationKind name. windowStartMillis is set for heads-ups and their "Not now" rows, else null.
@Entity(tableName = "notification_log")
data class NotificationLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val kind: String,
    @ColumnInfo(name = "at_millis") val atMillis: Long,
    @ColumnInfo(name = "window_start_millis") val windowStartMillis: Long? = null,
)
