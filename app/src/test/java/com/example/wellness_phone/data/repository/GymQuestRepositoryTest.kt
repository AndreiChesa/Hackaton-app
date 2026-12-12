package com.example.wellness_phone.data.repository

import com.example.wellness_phone.data.TaskPlace
import com.example.wellness_phone.data.model.FallbackReason
import com.example.wellness_phone.data.model.Quest
import com.example.wellness_phone.data.model.QuestSource
import com.example.wellness_phone.data.remote.AzureFixtures
import com.example.wellness_phone.data.remote.AzureMapsSearchClient
import com.example.wellness_phone.util.distanceInMeters
import com.example.wellness_phone.util.isValidCoordinate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.SocketPolicy
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class GymQuestRepositoryTest {

    private lateinit var server: MockWebServer

    @Before
    fun setUp() {
        server = MockWebServer().apply { start() }
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    private fun newRepository(apiKey: String = "test-key", otherPlaces: List<Quest> = emptyList()): GymQuestRepository =
        GymQuestRepository(
            searchClient = AzureMapsSearchClient(
                subscriptionKey = apiKey,
                httpClient = OkHttpClient(),
                baseUrl = server.url("/"),
                ioDispatcher = Dispatchers.Unconfined,
            ),
            otherPlaces = otherPlaces,
        )

    @Test
    fun `gyms found by Azure Maps are returned as place pins`() = runTest {
        server.enqueue(MockResponse().setBody(AzureFixtures.searchJson))

        val catalog = newRepository().getQuests().getOrThrow()

        assertEquals(QuestSource.AZURE_MAPS, catalog.source)
        assertNull(catalog.fallbackReason)
        assertEquals(AzureFixtures.GYM_COUNT, catalog.quests.size)
    }

    @Test
    fun `search uses the 18 GYM parameters around Cluj`() = runTest {
        server.enqueue(MockResponse().setBody("""{"results":[]}"""))

        newRepository().getQuests()
        val request = server.takeRequest()
        val url = request.requestUrl!!

        assertEquals("18 gym", url.queryParameter("query"))
        assertEquals(GymSearch.CENTER.latitude.toString(), url.queryParameter("lat"))
        assertEquals(GymSearch.CENTER.longitude.toString(), url.queryParameter("lon"))
        assertEquals("15000", url.queryParameter("radius"))
        assertEquals("20", url.queryParameter("limit"))
        assertEquals("RO", url.queryParameter("countrySet"))
    }

    @Test
    fun `zero results fall back to the local gyms`() = runTest {
        server.enqueue(MockResponse().setBody("""{"results":[]}"""))

        val catalog = newRepository().getQuests().getOrThrow()

        assertEquals(QuestSource.LOCAL_FALLBACK, catalog.source)
        assertEquals(FallbackReason.NO_RESULTS, catalog.fallbackReason)
        assertEquals(ClujGymsFallback.gyms, catalog.quests)
    }

    @Test
    fun `results without any 18 GYM fall back to the local gyms`() = runTest {
        server.enqueue(
            MockResponse().setBody(
                """{"results":[{"type":"POI","id":"x","poi":{"name":"Club Kangoo Jumps"},"position":{"lat":46.76,"lon":23.6}}]}""",
            ),
        )

        val catalog = newRepository().getQuests().getOrThrow()

        assertEquals(FallbackReason.NO_RESULTS, catalog.fallbackReason)
        assertEquals(ClujGymsFallback.gyms, catalog.quests)
    }

    @Test
    fun `network and HTTP errors fall back to the local gyms`() = runTest {
        server.enqueue(MockResponse().setSocketPolicy(SocketPolicy.DISCONNECT_AT_START))
        assertEquals(FallbackReason.REQUEST_FAILED, newRepository().getQuests().getOrThrow().fallbackReason)

        server.enqueue(MockResponse().setResponseCode(401))
        assertEquals(FallbackReason.REQUEST_FAILED, newRepository().getQuests().getOrThrow().fallbackReason)

        server.enqueue(MockResponse().setResponseCode(500))
        assertEquals(FallbackReason.REQUEST_FAILED, newRepository().getQuests().getOrThrow().fallbackReason)
    }

    @Test
    fun `missing API key falls back to the local gyms with its own reason`() = runTest {
        val catalog = newRepository(apiKey = "").getQuests().getOrThrow()

        assertEquals(FallbackReason.MISSING_API_KEY, catalog.fallbackReason)
        assertEquals(ClujGymsFallback.gyms, catalog.quests)
    }

    @Test
    fun `a built-in venue is added to the gyms, online and offline`() = runTest {
        val venue = builtInPlaces(TaskPlace("Venue", 46.77, 23.59))
        server.enqueue(MockResponse().setBody(AzureFixtures.searchJson))

        val online = newRepository(otherPlaces = venue).getQuests().getOrThrow()
        val offline = newRepository(apiKey = "", otherPlaces = venue).getQuests().getOrThrow()

        assertEquals(venue, online.quests.takeLast(1))
        assertEquals(ClujGymsFallback.gyms + venue, offline.quests)
    }

    @Test
    fun `local fallback has 3 to 4 real Cluj gyms with valid, unique data`() {
        val gyms = ClujGymsFallback.gyms

        assertTrue(gyms.size in 3..4)
        assertEquals(gyms.size, gyms.map { it.id }.toSet().size)
        gyms.forEach { gym ->
            assertTrue(gym.title.startsWith("18 Gym"))
            assertTrue(gym.address.endsWith("Cluj-Napoca"))
            assertTrue(isValidCoordinate(gym.latitude, gym.longitude))
            val km = distanceInMeters(GymSearch.CENTER.latitude, GymSearch.CENTER.longitude, gym.latitude, gym.longitude) / 1000
            assertTrue("${gym.title} is $km km from center", km < 15)
        }
    }
}
