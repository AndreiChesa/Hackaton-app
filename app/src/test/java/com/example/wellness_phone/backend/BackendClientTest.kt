package com.example.wellness_phone.backend

import com.example.wellness_phone.data.ApiCacheRepository
import com.example.wellness_phone.data.AppDatabase
import com.example.wellness_phone.data.TEST_CLOCK
import com.example.wellness_phone.data.TEST_NOW
import com.example.wellness_phone.data.inMemoryDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.IOException
import java.net.SocketTimeoutException

@RunWith(RobolectricTestRunner::class)
class BackendClientTest {

    private lateinit var database: AppDatabase
    private lateinit var cache: ApiCacheRepository
    private val sentHeaders = mutableListOf<Map<String, String>>()
    private val sentUrls = mutableListOf<String>()
    private var reply: () -> HttpResponse = { HttpResponse(200, sampleBody(SUGGESTIONS_ENDPOINT)) }

    private val fakeTransport = HttpTransport { url, headers, _ ->
        sentUrls += url
        sentHeaders += headers
        reply()
    }

    @Before
    fun setUp() {
        database = inMemoryDatabase()
        cache = ApiCacheRepository(database.apiCacheDao(), TEST_CLOCK)
    }

    @After
    fun tearDown() {
        database.close()
    }

    private fun client(seed: (String) -> String? = { null }) =
        BackendClient("https://example.test/", "test-key", cache, seed, fakeTransport, Dispatchers.Unconfined)

    private val suggestionsRequest = SuggestionsRequest(listOf("reading"), 30)

    @Test
    fun sendsTheApiKeyAndNoUserId() = runBlocking {
        client().suggestions(suggestionsRequest)

        assertEquals("https://example.test/api/suggestions", sentUrls.single())
        assertEquals("test-key", sentHeaders.single()["X-API-Key"])
        assertFalse(sentHeaders.single().keys.any { it.contains("User", ignoreCase = true) })
    }

    @Test
    fun successIsReturnedFreshAndCached() = runBlocking {
        val result = client().suggestions(suggestionsRequest)

        assertTrue(result is BackendResult.Fresh)
        val row = cache.get(SUGGESTIONS_ENDPOINT)!!
        assertEquals(sampleBody(SUGGESTIONS_ENDPOINT), row.body)
        assertEquals(TEST_NOW.toEpochMilli(), row.fetchedAtMillis)
    }

    @Test
    fun weeklyReviewSuccessIsCachedUnderItsEndpoint() = runBlocking {
        reply = { HttpResponse(200, sampleBody(WEEKLY_REVIEW_ENDPOINT)) }

        val result = client().weeklyReview(sampleWeeklyReviewRequest())

        assertTrue(result is BackendResult.Fresh)
        assertEquals("https://example.test/api/weekly-review", sentUrls.single())
        assertEquals(sampleBody(WEEKLY_REVIEW_ENDPOINT), cache.get(WEEKLY_REVIEW_ENDPOINT)!!.body)
    }

    @Test
    fun everyFailureFallsBackToTheCache() = runBlocking {
        val cachedBody = sampleBody(SUGGESTIONS_ENDPOINT)
        cache.put(SUGGESTIONS_ENDPOINT, cachedBody)
        val failures: List<() -> HttpResponse> = listOf(
            { throw IOException("no network") },
            { throw SocketTimeoutException("timeout") },
            { HttpResponse(401, """{"detail": "Invalid or missing API key"}""") },
            { HttpResponse(422, """{"detail": []}""") },
            { HttpResponse(500, "") },
            { HttpResponse(503, "") },
            { HttpResponse(200, "<html>proxy error</html>") },
            { HttpResponse(200, """{"suggestions": [], "source": "ai"}""") },
        )

        for (failure in failures) {
            reply = failure
            val result = client().suggestions(suggestionsRequest)

            assertEquals(BackendResult.Cached(SuggestionsResponse.parse(cachedBody)!!, TEST_NOW.toEpochMilli()), result)
            assertEquals(cachedBody, cache.get(SUGGESTIONS_ENDPOINT)!!.body)
        }
    }

    @Test
    fun suggestionLongerThanTheTimeAvailableIsAFailure() = runBlocking {
        val result = client().suggestions(SuggestionsRequest(listOf("reading"), 10))

        assertEquals(BackendResult.Unavailable, result)
        assertNull(cache.get(SUGGESTIONS_ENDPOINT))
    }

    @Test
    fun noCacheAndNoSampleIsUnavailable() = runBlocking {
        reply = { throw IOException("no network") }

        assertEquals(BackendResult.Unavailable, client().suggestions(suggestionsRequest))
        assertEquals(BackendResult.Unavailable, client().weeklyReview(sampleWeeklyReviewRequest()))
    }

    @Test
    fun withoutCacheTheShippedSampleIsUsed() = runBlocking {
        reply = { HttpResponse(500, "") }

        val result = client(seed = ::sampleBody).weeklyReview(sampleWeeklyReviewRequest())

        assertEquals(BackendResult.Cached(WeeklyReviewResponse.parse(sampleBody(WEEKLY_REVIEW_ENDPOINT))!!, null), result)
    }

    @Test
    fun unexpectedTransportErrorDoesNotLeak() = runBlocking {
        reply = { throw SecurityException("no INTERNET permission") }

        assertEquals(BackendResult.Unavailable, client().suggestions(suggestionsRequest))
    }
}
