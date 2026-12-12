package com.example.wellness_phone.data

import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.Clock
import java.time.Duration

@RunWith(RobolectricTestRunner::class)
class ApiCacheRepositoryTest {

    private lateinit var database: AppDatabase
    private lateinit var repository: ApiCacheRepository

    @Before
    fun setUp() {
        database = inMemoryDatabase()
        repository = ApiCacheRepository(database.apiCacheDao(), TEST_CLOCK)
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun missingEndpointIsNull() = runBlocking {
        assertNull(repository.get("/api/suggestions"))
    }

    @Test
    fun putStampsTheClockTime() = runBlocking {
        repository.put("/api/suggestions", """{"tasks":[]}""")

        assertEquals(ApiCacheEntity("/api/suggestions", """{"tasks":[]}""", TEST_NOW.toEpochMilli()), repository.get("/api/suggestions"))
    }

    @Test
    fun putAgainReplacesTheEarlierResponse() = runBlocking {
        repository.put("/api/review", "old")
        val later = Clock.offset(TEST_CLOCK, Duration.ofHours(1))
        ApiCacheRepository(database.apiCacheDao(), later).put("/api/review", "new")

        val cached = repository.get("/api/review")

        assertEquals("new", cached?.body)
        assertEquals(later.millis(), cached?.fetchedAtMillis)
    }
}
