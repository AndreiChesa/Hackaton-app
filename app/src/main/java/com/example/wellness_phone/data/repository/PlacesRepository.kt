package com.example.wellness_phone.data.repository

import com.example.wellness_phone.data.ApiCacheEntity
import com.example.wellness_phone.data.ApiCacheRepository
import com.example.wellness_phone.data.SettingsRepository
import com.example.wellness_phone.data.model.GeoPoint
import com.example.wellness_phone.data.model.PlaceCategory
import com.example.wellness_phone.data.model.Quest
import com.example.wellness_phone.data.remote.AzureMapsSearchClient
import com.example.wellness_phone.data.remote.SearchResultDto
import com.example.wellness_phone.data.remote.toPlaces
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import java.time.Clock
import java.time.Duration
import kotlin.math.pow
import kotlin.math.roundToLong

/** The Azure Maps POI query for one kind of place. */
data class AzurePoiQuery(val query: String, val categoryIds: List<Int>)

/**
 * The kinds of place the Map searches for (#38). The ids are Azure Maps POI category ids, checked against the live
 * category tree on 12 Dec 2026. Azure has no board-game café or climbing-gym category, so those fall under cafés and gyms.
 */
val SearchablePlaceCategories: Map<PlaceCategory, AzurePoiQuery> = mapOf(
    PlaceCategory.GYM to AzurePoiQuery("gym", listOf(7320002, 7320004, 7320005)), // Fitness Club & Center, Sports Center, Thematic Sport Center
    PlaceCategory.PARK to AzurePoiQuery("park", listOf(9362008)), // Park
    PlaceCategory.LIBRARY to AzurePoiQuery("library", listOf(9913)), // Library
    PlaceCategory.CAFE to AzurePoiQuery("cafe", listOf(9376002, 9376006)), // Café, Coffee Shop
    PlaceCategory.MUSEUM to AzurePoiQuery("museum", listOf(7317)), // Museum
    PlaceCategory.CINEMA to AzurePoiQuery("cinema", listOf(7342)), // Movie Theater
)

/** Search parameters for places around the map centre (#38). */
object PlaceSearch {
    // Two decimals is about 1.1 km north-south and 0.8 km east-west in Cluj: the most precise point Azure ever gets (#1).
    const val AREA_DECIMALS = 2
    const val RADIUS_METERS = 1_500
    const val LIMIT_PER_CATEGORY = 8
    val CACHE_MAX_AGE: Duration = Duration.ofHours(24)
    const val NUDGE_PLACE_COUNT = 3
}

/** The map centre rounded to about 1 km, so the place search never reveals where exactly the user is looking. */
fun roundToArea(point: GeoPoint): GeoPoint {
    val factor = 10.0.pow(PlaceSearch.AREA_DECIMALS)
    return GeoPoint(
        latitude = (point.latitude * factor).roundToLong() / factor,
        longitude = (point.longitude * factor).roundToLong() / factor,
    )
}

/**
 * Places that match the user's interests around a map area. Each area and category is searched at most once a day;
 * without network it uses an older cached answer, then the bundled Cluj list. Nothing here goes to our backend.
 */
class PlacesRepository(
    private val searchClient: AzureMapsSearchClient,
    private val cache: ApiCacheRepository,
    private val settingsRepository: SettingsRepository,
    private val clock: Clock,
    private val fallbackPlaces: List<Quest> = ClujPlacesFallback.places,
) {

    suspend fun placesAround(center: GeoPoint): List<Quest> {
        if (!placesSwitchedOn()) return emptyList()
        val area = roundToArea(center)
        val categories = placeCategoriesFor(enabledInterests())
        val placesPerCategory = coroutineScope {
            categories.map { async { placesIn(area, it) } }.awaitAll()
        }
        rememberForNudges(placesPerCategory.mapNotNull { it.firstOrNull() })
        return placesPerCategory.flatten().distinctBy { it.id }
    }

    /** Names of places from the last Map visit, for the pause screen and heads-up when the user has no tasks. */
    suspend fun lastSeenPlaceNames(): List<String> {
        if (!placesSwitchedOn()) return emptyList()
        val body = cache.get(LAST_SEEN_KEY)?.body ?: return emptyList()
        return decodeOrNull<List<String>>(body).orEmpty()
    }

    private suspend fun placesSwitchedOn(): Boolean = settingsRepository.settings().placesEnabled

    private suspend fun enabledInterests(): List<String> =
        settingsRepository.observeInterests().first().filter { it.enabled }.map { it.name }

    private suspend fun placesIn(area: GeoPoint, category: PlaceCategory): List<Quest> {
        val azureQuery = SearchablePlaceCategories[category] ?: return emptyList()
        val key = cacheKey(area, category)
        val cached = cache.get(key)
        if (cached != null && isFresh(cached)) {
            decodeOrNull<List<SearchResultDto>>(cached.body)?.let { return it.toPlaces(category) }
        }
        return searchClient
            .searchPoiCategory(azureQuery.query, azureQuery.categoryIds, area, PlaceSearch.RADIUS_METERS, PlaceSearch.LIMIT_PER_CATEGORY)
            .fold(
                onSuccess = { results ->
                    cache.put(key, json.encodeToString(results))
                    results.toPlaces(category)
                },
                onFailure = { staleOrBundled(cached, category) },
            )
    }

    private fun staleOrBundled(cached: ApiCacheEntity?, category: PlaceCategory): List<Quest> {
        val stale = cached?.let { decodeOrNull<List<SearchResultDto>>(it.body) }
        return stale?.toPlaces(category) ?: fallbackPlaces.filter { it.category == category }
    }

    // Azure sorts by distance, so this keeps the nearest place of each matching category.
    private suspend fun rememberForNudges(nearestPerCategory: List<Quest>) {
        if (nearestPerCategory.isEmpty()) return
        val names = nearestPerCategory.take(PlaceSearch.NUDGE_PLACE_COUNT).map { it.title }
        cache.put(LAST_SEEN_KEY, json.encodeToString(names))
    }

    private fun isFresh(entry: ApiCacheEntity): Boolean =
        clock.millis() - entry.fetchedAtMillis in 0..PlaceSearch.CACHE_MAX_AGE.toMillis()

    private inline fun <reified T> decodeOrNull(body: String): T? =
        try {
            json.decodeFromString<T>(body)
        } catch (_: SerializationException) {
            null
        } catch (_: IllegalArgumentException) {
            null
        }

    private companion object {
        const val LAST_SEEN_KEY = "places:last-seen"

        val json = Json { ignoreUnknownKeys = true }

        fun cacheKey(area: GeoPoint, category: PlaceCategory) =
            "places:${category.name}:${area.latitude},${area.longitude}"
    }
}
