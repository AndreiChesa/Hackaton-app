package com.example.wellness_phone.data

import androidx.room.ColumnInfo
import androidx.room.Entity

// date is the local date as ISO text (2026-12-12), hour is 0..23 in local time.
@Entity(tableName = "hourly_usage", primaryKeys = ["date", "hour", "package_name"])
data class HourlyUsageEntity(
    val date: String,
    val hour: Int,
    @ColumnInfo(name = "package_name") val packageName: String,
    val minutes: Double,
)
