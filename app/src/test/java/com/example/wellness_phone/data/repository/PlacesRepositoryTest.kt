package com.example.wellness_phone.data.repository

import com.example.wellness_phone.data.ApiCacheRepository
import com.example.wellness_phone.data.AppDatabase
import com.example.wellness_phone.data.SettingsRepository
import com.example.wellness_phone.data.TEST_NOW
import com.example.wellness_phone.data.inMemoryDatabase
import com.example.wellness_phone.data.model.GeoPoint
import com.example.wellness_phone.data.model.PlaceCategory
import com.example.wellness_phone.data.remote.AzureFixtures
import com.example.wellness_phone.data.remote.AzureMapsSearchClient
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.Dispatcher
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.RecordedRequest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.util.concurrent.CopyOnWriteArrayList

@RunWith(RobolectricTestRunner::class)
class PlacesRepositoryTest {

    private val server = MockWebServer()
    private val requests = CopyOnWriteArrayList<RecordedRequest>()
    private val clock = StepClock(TEST_NOW)
    private lateinit var database: AppDatabase
    private lateinit var settings: SettingsRepository

    private val centralCluj = GeoPoint(46.771234, 23.592345)

    @Before
    fun setUp() {
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                requests += request
                val body = if (request.requestUrl?.queryParameter("query") == "cafe") AzureFixtures.poiCafeJson else """{"results": []}"""
                return MockResponse().setHeader("Content-Type", "application/json").setBody(body)
            }
        }
        server.start()
        database = inMemoryDatabase()
        settings = SettingsRepository(database.settingsDao())
    }

    @After
    fun tearDown() {
        database.close()
        server.shutdown()
    }

    private fun repository(key: String = "test-key") = PlacesRepository(
        searchClient = AzureMapsSearchClient(subscriptionKey = key, httpClient = OkHttpClient(), baseUrl = server.url("/")),
        cache = ApiCacheRepository(database.apiCacheDao(), clock),
        settingsRepository = settings,
        clock = clock,
    )

    private suspend fun interests(vararg names: String) = names.forEach { settings.addInterest(it) }

    private fun searchedQueries() = requests.map { it.requestUrl!!.queryParameter("query") }.toSet()

    @Test
    fun `the search centre is rounded to two decimals`() {
        assertEquals(GeoPoint(46.77, 23.62), roundToArea(GeoPoint(46.7712, 23.6236)))
        assertEquals(GeoPoint(46.78, 23.59), roundToArea(GeoPoint(46.7763, 23.5949)))
        assertEquals(GeoPoint(-33.87, 151.21), roundToArea(GeoPoint(-33.8688, 151.2093)))
    }

    @Test
    fun `only the centre rounded to about 1 km is sent`() = runBlocking {
        interests("social")

        repository().placesAround(centralCluj)

        val url = requests.single().requestUrl!!
        assertEquals("46.77", url.queryParameter("lat"))
        assertEquals("23.59", url.queryParameter("lon"))
        assertTrue(requests.none { it.path!!.contains("46.7712") || it.path!!.contains("23.5923") })
    }

    @Test
    fun `only the categories that match enabled interests are searched`() = runBlocking {
        interests("reading", "walking", "social")
        settings.setInterestEnabled(settings.addInterest("social"), enabled = false)

        repository().placesAround(centralCluj)

        assertEquals(setOf("library", "park"), searchedQueries())
    }

    @Test
    fun `places come back with the category they were searched for`() = runBlocking {
        interests("social")

        val places = repository().placesAround(centralCluj)

        assertEquals(6, places.size)
        assertTrue(places.all { it.category == PlaceCategory.CAFE })
    }

    @Test
    fun `the same area within a day comes from the cache`() = runBlocking {
        interests("social")
        val repository = repository()

        val first = repository.placesAround(centralCluj)
        clock.advance(Duration.ofHours(23))
        val nearby = repository.placesAround(GeoPoint(46.7698, 23.5874)) // rounds to the same area

        assertEquals(1, requests.size)
        assertEquals(first, nearby)
    }

    @Test
    fun `after a day the area is searched again`() = runBlocking {
        interests("social")
        val repository = repository()

        repository.placesAround(centralCluj)
        clock.advance(Duration.ofHours(25))
        repository.placesAround(centralCluj)

        assertEquals(2, requests.size)
    }

    @Test
    fun `offline with nothing cached shows the bundled places of that category`() = runBlocking {
        interests("social")
        server.shutdown()

        val places = repository().placesAround(centralCluj)

        assertEquals(ClujPlacesFallback.places.filter { it.category == PlaceCategory.CAFE }, places)
    }

    @Test
    fun `offline with an old answer cached shows the old answer`() = runBlocking {
        interests("social")
        val repository = repository()
        repository.placesAround(centralCluj)
        clock.advance(Duration.ofDays(3))
        server.shutdown()

        val places = repository.placesAround(centralCluj)

        assertEquals(6, places.size)
        assertEquals("Bianco Milano", places.first().title)
    }

    @Test
    fun `without a map key it shows the bundled places and sends nothing`() = runBlocking {
        interests("culture")

        val places = repository(key = "").placesAround(centralCluj)

        assertEquals(0, requests.size)
        assertEquals(setOf(PlaceCategory.MUSEUM, PlaceCategory.CINEMA), places.map { it.category }.toSet())
    }

    @Test
    fun `with Places switched off in Profile nothing is searched or offered`() = runBlocking {
        interests("social")
        val repository = repository()
        repository.placesAround(centralCluj)
        settings.updateSettings { it.copy(placesEnabled = false) }
        requests.clear()

        assertEquals(emptyList<Any>(), repository.placesAround(GeoPoint(46.75, 23.6)))
        assertEquals(emptyList<String>(), repository.lastSeenPlaceNames())
        assertEquals(0, requests.size)
    }

    @Test
    fun `the nudge gets the nearest place of each matching category`() = runBlocking {
        interests("social", "culture")
        val repository = repository(key = "")
        assertEquals(emptyList<String>(), repository.lastSeenPlaceNames())

        repository.placesAround(centralCluj)

        assertEquals(listOf("Bianco Milano", "Muzeul de Artă", "Cinema Victoria"), repository.lastSeenPlaceNames())
    }

    private class StepClock(private var now: Instant, private val zone: ZoneId = ZoneId.of("Europe/Bucharest")) : Clock() {
        fun advance(duration: Duration) {
            now = now.plus(duration)
        }

        override fun getZone(): ZoneId = zone
        override fun withZone(zone: ZoneId): Clock = StepClock(now, zone)
        override fun instant(): Instant = now
    }
}
