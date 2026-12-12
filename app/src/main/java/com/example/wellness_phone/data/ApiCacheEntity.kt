package com.example.wellness_phone.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

// The last good response per backend endpoint, body as JSON text.
@Entity(tableName = "api_cache")
data class ApiCacheEntity(
    @PrimaryKey val endpoint: String,
    val body: String,
    @ColumnInfo(name = "fetched_at_millis") val fetchedAtMillis: Long,
)
