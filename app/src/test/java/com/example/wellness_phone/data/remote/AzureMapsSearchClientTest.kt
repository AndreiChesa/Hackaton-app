package com.example.wellness_phone.data.remote

import com.example.wellness_phone.data.model.GeoPoint
import com.example.wellness_phone.data.repository.GymSearch
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.SerializationException
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.SocketPolicy
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.IOException
import java.util.concurrent.TimeUnit

/** Real HTTP requests to a local server (MockWebServer), without Azure and without the real key. */
class AzureMapsSearchClientTest {

    private val server = MockWebServer()
    private val testKey = "test-key-123"

    @Before
    fun setUp() = server.start()

    @After
    fun tearDown() = server.shutdown()

    private fun client(
        key: String = testKey,
        httpClient: OkHttpClient = OkHttpClient(),
    ) = AzureMapsSearchClient(subscriptionKey = key, httpClient = httpClient, baseUrl = server.url("/"))

    private suspend fun AzureMapsSearchClient.searchGyms(center: GeoPoint = GymSearch.CENTER) =
        searchFuzzy(GymSearch.QUERY, center, GymSearch.RADIUS_METERS, GymSearch.LIMIT, GymSearch.COUNTRY_SET)

    private fun enqueueJson(body: String, code: Int = 200) {
        server.enqueue(MockResponse().setResponseCode(code).setHeader("Content-Type", "application/json").setBody(body))
    }

    @Test
    fun `successful search returns every result from the response`() = runTest {
        enqueueJson(AzureFixtures.searchJson)

        val results = client().searchGyms().getOrThrow()

        assertEquals(9, results.size)
        with(results.first()) {
            assertEquals("POI", type)
            assertEquals("18 Gym", poi?.name)
            assertEquals(46.780767, position?.lat!!, 1e-9)
            assertEquals("Strada Aurel Vlaicu", address?.streetName)
        }
    }

    @Test
    fun `key is sent in the subscription-key header and never in the URL`() = runTest {
        enqueueJson(AzureFixtures.searchJson)

        client().searchGyms()

        val request = server.takeRequest()
        assertEquals(testKey, request.getHeader("subscription-key"))
        assertFalse(request.requestUrl.toString().contains(testKey))
    }

    @Test
    fun `request uses the 18 GYM search parameters`() = runTest {
        enqueueJson("""{"results": []}""")

        client().searchGyms()

        val url = server.takeRequest().requestUrl!!
        assertEquals("/search/fuzzy/json", url.encodedPath)
        assertEquals("1.0", url.queryParameter("api-version"))
        assertEquals("18 gym", url.queryParameter("query"))
        assertEquals("46.7712", url.queryParameter("lat"))
        assertEquals("23.6236", url.queryParameter("lon"))
        assertEquals("15000", url.queryParameter("radius"))
        assertEquals("20", url.queryParameter("limit"))
        assertEquals("RO", url.queryParameter("countrySet"))
    }

    @Test
    fun `empty results return an empty list`() = runTest {
        enqueueJson("""{"summary": {"numResults": 0}, "results": []}""")

        assertEquals(emptyList<SearchResultDto>(), client().searchGyms().getOrThrow())
    }

    @Test
    fun `response without a results field is treated as empty`() = runTest {
        enqueueJson("""{"summary": {"numResults": 0}}""")

        assertTrue(client().searchGyms().getOrThrow().isEmpty())
    }

    @Test
    fun `invalid key (HTTP 401) returns AzureMapsHttpException`() = runTest {
        enqueueJson("""{"error": {"code": "401 Unauthorized"}}""", code = 401)

        val error = client().searchGyms().exceptionOrNull()

        assertTrue(error is AzureMapsHttpException)
        assertEquals(401, (error as AzureMapsHttpException).code)
    }

    @Test
    fun `server error (HTTP 500) returns a failure`() = runTest {
        enqueueJson("oops", code = 500)

        assertTrue(client().searchGyms().exceptionOrNull() is AzureMapsHttpException)
    }

    @Test
    fun `POI category search sends the category ids and the given centre, with the key only in the header`() = runTest {
        enqueueJson(AzureFixtures.poiCafeJson)

        val results = client().searchPoiCategory("cafe", listOf(9376002, 9376006), GeoPoint(46.77, 23.59), 1_500, 8).getOrThrow()

        assertEquals(6, results.size)
        val request = server.takeRequest()
        val url = request.requestUrl!!
        assertEquals("/search/poi/category/json", url.encodedPath)
        assertEquals("1.0", url.queryParameter("api-version"))
        assertEquals("cafe", url.queryParameter("query"))
        assertEquals("9376002,9376006", url.queryParameter("categorySet"))
        assertEquals("46.77", url.queryParameter("lat"))
        assertEquals("23.59", url.queryParameter("lon"))
        assertEquals("1500", url.queryParameter("radius"))
        assertEquals("8", url.queryParameter("limit"))
        assertEquals(testKey, request.getHeader("subscription-key"))
        assertFalse(url.toString().contains(testKey))
    }

    @Test
    fun `POI category search without a key fails without any network call`() = runTest {
        val result = client(key = "").searchPoiCategory("park", listOf(9362008), GeoPoint(46.77, 23.59), 1_500, 8)

        assertTrue(result.exceptionOrNull() is MissingApiKeyException)
        assertEquals(0, server.requestCount)
    }

    @Test
    fun `malformed JSON returns a failure instead of crashing`() = runTest {
        enqueueJson("<html>nu e JSON</html>")

        assertTrue(client().searchGyms().exceptionOrNull() is SerializationException)
    }

    @Test
    fun `timeout returns a failure`() = runTest {
        server.enqueue(MockResponse().setSocketPolicy(SocketPolicy.NO_RESPONSE))
        val impatient = OkHttpClient.Builder().readTimeout(200, TimeUnit.MILLISECONDS).build()

        assertTrue(client(httpClient = impatient).searchGyms().exceptionOrNull() is IOException)
    }

    @Test
    fun `network error (server unreachable) returns a failure`() = runTest {
        val unreachable = client()
        server.shutdown()

        assertTrue(unreachable.searchGyms().exceptionOrNull() is IOException)
    }

    @Test
    fun `missing API key fails without any network call`() = runTest {
        val result = client(key = "  ").searchGyms()

        assertTrue(result.exceptionOrNull() is MissingApiKeyException)
        assertEquals(0, server.requestCount)
    }

    @Test
    fun `invalid center coordinates fail without any network call`() = runTest {
        val result = client().searchGyms(center = GeoPoint(latitude = 95.0, longitude = 23.6))

        assertTrue(result.exceptionOrNull() is IllegalArgumentException)
        assertEquals(0, server.requestCount)
    }
}
