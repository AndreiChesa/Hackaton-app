package com.example.wellness_phone.data.repository

import com.example.wellness_phone.data.model.FallbackReason
import com.example.wellness_phone.data.model.QuestSource
import com.example.wellness_phone.data.remote.AzureFixtures
import com.example.wellness_phone.data.remote.AzureMapsHttpException
import com.example.wellness_phone.data.remote.AzureMapsSearchClient
import com.example.wellness_phone.data.remote.MissingApiKeyException
import com.example.wellness_phone.data.remote.PoiDto
import com.example.wellness_phone.data.remote.PositionDto
import com.example.wellness_phone.data.remote.SearchResultDto
import com.example.wellness_phone.util.distanceInMeters
import com.example.wellness_phone.util.isValidCoordinate
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException
import java.net.SocketTimeoutException

class GymQuestRepositoryTest {

    private val client = mockk<AzureMapsSearchClient>()
    private val repository = GymQuestRepository(client)

    private fun searchReturns(result: Result<List<SearchResultDto>>) {
        coEvery { client.searchFuzzy(any(), any(), any(), any(), any()) } returns result
    }

    @Test
    fun `gyms found by Azure Maps are returned as quests`() = runTest {
        searchReturns(Result.success(AzureFixtures.searchResults))

        val catalog = repository.getQuests().getOrThrow()

        assertEquals(QuestSource.AZURE_MAPS, catalog.source)
        assertNull(catalog.fallbackReason)
        assertEquals(AzureFixtures.GYM_COUNT, catalog.quests.size)
    }

    @Test
    fun `search uses the 18 GYM parameters around Cluj`() = runTest {
        searchReturns(Result.success(emptyList()))

        repository.getQuests()

        coVerify { client.searchFuzzy("18 gym", GymSearch.CENTER, 15_000, 20, "RO") }
    }

    @Test
    fun `zero results fall back to the local gyms`() = runTest {
        searchReturns(Result.success(emptyList()))

        val catalog = repository.getQuests().getOrThrow()

        assertEquals(QuestSource.LOCAL_FALLBACK, catalog.source)
        assertEquals(FallbackReason.NO_RESULTS, catalog.fallbackReason)
        assertEquals(ClujGymsFallback.gyms, catalog.quests)
    }

    @Test
    fun `results without any 18 GYM fall back to the local gyms`() = runTest {
        val notAGym = SearchResultDto(type = "POI", id = "x", poi = PoiDto("Club Kangoo Jumps"), position = PositionDto(46.76, 23.6))
        searchReturns(Result.success(listOf(notAGym)))

        val catalog = repository.getQuests().getOrThrow()

        assertEquals(FallbackReason.NO_RESULTS, catalog.fallbackReason)
        assertEquals(ClujGymsFallback.gyms, catalog.quests)
    }

    @Test
    fun `network error falls back to the local gyms`() = runTest {
        searchReturns(Result.failure(IOException("offline")))

        val catalog = repository.getQuests().getOrThrow()

        assertEquals(QuestSource.LOCAL_FALLBACK, catalog.source)
        assertEquals(FallbackReason.REQUEST_FAILED, catalog.fallbackReason)
        assertEquals(ClujGymsFallback.gyms, catalog.quests)
    }

    @Test
    fun `timeout and HTTP errors fall back to the local gyms`() = runTest {
        listOf(SocketTimeoutException("timeout"), AzureMapsHttpException(401), AzureMapsHttpException(500)).forEach { error ->
            searchReturns(Result.failure(error))

            assertEquals(FallbackReason.REQUEST_FAILED, repository.getQuests().getOrThrow().fallbackReason)
        }
    }

    @Test
    fun `missing API key falls back to the local gyms with its own reason`() = runTest {
        searchReturns(Result.failure(MissingApiKeyException()))

        val catalog = repository.getQuests().getOrThrow()

        assertEquals(FallbackReason.MISSING_API_KEY, catalog.fallbackReason)
        assertEquals(ClujGymsFallback.gyms, catalog.quests)
    }

    @Test
    fun `completing a gym marks it as completed`() = runTest {
        searchReturns(Result.success(AzureFixtures.searchResults))
        val gymId = repository.getQuests().getOrThrow().quests.first().id

        val completed = repository.completeQuest(gymId).getOrThrow()

        assertTrue(completed.isCompleted)
        assertTrue(repository.getQuests().getOrThrow().quests.first { it.id == gymId }.isCompleted)
    }

    @Test
    fun `a gym completed offline stays completed when Azure Maps comes back`() = runTest {
        searchReturns(Result.failure(IOException("offline")))
        val gymId = ClujGymsFallback.gyms.first().id
        repository.getQuests()
        repository.completeQuest(gymId)

        searchReturns(Result.success(AzureFixtures.searchResults))
        val quests = repository.getQuests().getOrThrow().quests

        assertTrue(quests.first { it.id == gymId }.isCompleted)
        assertEquals(1, quests.count { it.isCompleted })
    }

    @Test
    fun `completing an unknown id returns a failure`() = runTest {
        searchReturns(Result.success(AzureFixtures.searchResults))
        repository.getQuests()

        val result = repository.completeQuest("nu-exista")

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
            assertTrue("${gym.title} e la $km km de centru", km < 15)
        }
    }
}
