package com.example.wellness_phone.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

// type holds a detection UsageEventType name (APP_FOREGROUND, SCREEN_OFF, ...).
// packageName is null for screen and keyguard events.
@Entity(tableName = "usage_events", indices = [Index("at_millis")])
data class UsageEventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "at_millis") val atMillis: Long,
    val type: String,
    @ColumnInfo(name = "package_name") val packageName: String?,
)
