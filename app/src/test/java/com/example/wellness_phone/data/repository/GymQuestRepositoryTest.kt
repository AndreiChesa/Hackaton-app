package com.example.wellness_phone.data.repository

import com.example.wellness_phone.data.TaskCompletionDao
import com.example.wellness_phone.data.TaskCompletionEntity
import com.example.wellness_phone.data.model.FallbackReason
import com.example.wellness_phone.data.model.QuestSource
import com.example.wellness_phone.data.remote.AzureFixtures
import com.example.wellness_phone.data.remote.AzureMapsSearchClient
import com.example.wellness_phone.util.distanceInMeters
import com.example.wellness_phone.util.isValidCoordinate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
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
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset

class GymQuestRepositoryTest {

    private lateinit var server: MockWebServer
    private lateinit var completionDao: FakeTaskCompletionDao
    private val fixedClock = Clock.fixed(Instant.ofEpochMilli(1_700_000_000_000L), ZoneOffset.UTC)

    @Before
    fun setUp() {
        server = MockWebServer().apply { start() }
        completionDao = FakeTaskCompletionDao()
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    private fun newRepository(apiKey: String = "test-key"): GymQuestRepository =
        GymQuestRepository(
            searchClient = AzureMapsSearchClient(
                subscriptionKey = apiKey,
                httpClient = OkHttpClient(),
                baseUrl = server.url("/"),
                ioDispatcher = Dispatchers.Unconfined,
            ),
            completionDao = completionDao,
            clock = fixedClock,
        )

    @Test
    fun `gyms found by Azure Maps are returned as quests`() = runTest {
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
    fun `completing a gym persists in Room and survives repository restart`() = runTest {
        server.enqueue(MockResponse().setBody(AzureFixtures.searchJson))
        val firstRepo = newRepository()
        val gymId = firstRepo.getQuests().getOrThrow().quests.first().id

        val completed = firstRepo.completeQuest(gymId, TaskCompletionEntity.VERIFICATION_IM_HERE).getOrThrow()
        assertTrue(completed.isCompleted)
        assertEquals(1, completionDao.inserted.size)
        assertEquals(TaskCompletionEntity.VERIFICATION_IM_HERE, completionDao.inserted.first().verification)
        assertEquals(fixedClock.millis(), completionDao.inserted.first().completedAtMillis)

        // Simulate app restart with a fresh repository reading the same Room DAO
        server.enqueue(MockResponse().setBody(AzureFixtures.searchJson))
        val restartedRepo = newRepository()
        val questsAfterRestart = restartedRepo.getQuests().getOrThrow().quests
        assertTrue(questsAfterRestart.first { it.id == gymId }.isCompleted)
        assertEquals(1, questsAfterRestart.count { it.isCompleted })
    }

    @Test
    fun `a gym completed offline stays completed when Azure Maps comes back`() = runTest {
        server.enqueue(MockResponse().setResponseCode(503))
        val repo = newRepository()
        val gymId = ClujGymsFallback.gyms.first().id
        repo.getQuests()
        repo.completeQuest(gymId)

        server.enqueue(MockResponse().setBody(AzureFixtures.searchJson))
        val quests = repo.getQuests().getOrThrow().quests

        assertTrue(quests.first { it.id == gymId }.isCompleted)
        assertEquals(1, quests.count { it.isCompleted })
    }

    @Test
    fun `completing an unknown id returns a failure`() = runTest {
        server.enqueue(MockResponse().setBody(AzureFixtures.searchJson))
        val repo = newRepository()
        repo.getQuests()

        val result = repo.completeQuest("unknown-id")

        assertTrue(result.exceptionOrNull() is NoSuchElementException)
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

    private class FakeTaskCompletionDao : TaskCompletionDao {
        val inserted = mutableListOf<TaskCompletionEntity>()
        private val flow = MutableStateFlow<List<TaskCompletionEntity>>(emptyList())

        override suspend fun getCompletedTaskIds(): List<String> = inserted.map { it.taskId }.distinct()

        override fun observeCompletedTaskIds(): Flow<List<String>> =
            flow.map { list -> list.map { it.taskId }.distinct() }

        override suspend fun insert(completion: TaskCompletionEntity): Long {
            inserted += completion
            flow.value = inserted.toList()
            return inserted.size.toLong()
        }
    }
}
