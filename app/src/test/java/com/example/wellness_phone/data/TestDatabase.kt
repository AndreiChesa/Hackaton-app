package com.example.wellness_phone.data

import androidx.room.Room
import org.robolectric.RuntimeEnvironment
import java.time.Clock
import java.time.Instant
import java.time.ZoneId

val TEST_NOW: Instant = Instant.parse("2026-12-12T18:00:00Z")
val TEST_CLOCK: Clock = Clock.fixed(TEST_NOW, ZoneId.of("Europe/Bucharest"))

fun inMemoryDatabase(): AppDatabase =
    Room.inMemoryDatabaseBuilder(RuntimeEnvironment.getApplication(), AppDatabase::class.java)
        .allowMainThreadQueries()
        .build()
