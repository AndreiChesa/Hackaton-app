package com.example.wellness_phone.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

// reason holds a FlagReason name, choice a NudgeChoice name; choice stays null until the user taps an option.
@Entity(tableName = "nudge_log", indices = [Index("at_millis")])
data class NudgeLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "package_name") val packageName: String,
    val reason: String,
    @ColumnInfo(name = "at_millis") val atMillis: Long,
    val choice: String? = null,
)
