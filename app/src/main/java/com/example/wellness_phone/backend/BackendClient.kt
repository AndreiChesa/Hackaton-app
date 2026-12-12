package com.example.wellness_phone.backend

import com.example.wellness_phone.data.ApiCacheRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException

const val SUGGESTIONS_ENDPOINT = "/api/suggestions"
const val WEEKLY_REVIEW_ENDPOINT = "/api/weekly-review"

sealed interface BackendResult<out T> {
    data class Fresh<T>(val value: T) : BackendResult<T>

    // fetchedAtMillis is null for the sample shipped with the app.
    data class Cached<T>(val value: T, val fetchedAtMillis: Long?) : BackendResult<T>

    data object Unavailable : BackendResult<Nothing>
}

// Call ahead of time and keep the result, never when a pause screen appears (issue #1).
class BackendClient(
    private val baseUrl: String,
    private val apiKey: String,
    private val cache: ApiCacheRepository,
    private val seedBody: (endpoint: String) -> String? = { null },
    private val transport: HttpTransport = UrlConnectionTransport,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) {

    suspend fun suggestions(request: SuggestionsRequest): BackendResult<SuggestionsResponse> =
        call(
            SUGGESTIONS_ENDPOINT,
            request.toJson(),
            parseFresh = { SuggestionsResponse.parse(it, request.availableMinutes) },
            // A stored answer was valid for its own request, which may have had more minutes.
            parseStored = { SuggestionsResponse.parse(it) },
        )

    suspend fun weeklyReview(request: WeeklyReviewRequest): BackendResult<WeeklyReviewResponse> =
        call(WEEKLY_REVIEW_ENDPOINT, request.toJson(), WeeklyReviewResponse::parse, WeeklyReviewResponse::parse)

    private suspend fun <T> call(
        endpoint: String,
        requestBody: String,
        parseFresh: (String) -> T?,
        parseStored: (String) -> T?,
    ): BackendResult<T> = withContext(ioDispatcher) {
        val body = postOrNull(endpoint, requestBody)
        val fresh = body?.let(parseFresh)
        if (body != null && fresh != null) {
            cache.put(endpoint, body)
            return@withContext BackendResult.Fresh(fresh)
        }
        storedOrUnavailable(endpoint, parseStored)
    }

    // Null on any failure: no network, timeout, 401, 422, 5xx.
    private fun postOrNull(endpoint: String, requestBody: String): String? {
        val response = try {
            transport.post(baseUrl.trimEnd('/') + endpoint, headers(), requestBody)
        } catch (_: IOException) {
            return null
        } catch (_: RuntimeException) {
            // A bad base URL or a missing permission must not reach the caller either.
            return null
        }
        return response.body.takeIf { response.code == HTTP_OK }
    }

    private fun headers() = mapOf("X-API-Key" to apiKey, "Content-Type" to "application/json")

    private suspend fun <T> storedOrUnavailable(endpoint: String, parse: (String) -> T?): BackendResult<T> {
        cache.get(endpoint)?.let { row ->
            parse(row.body)?.let { return BackendResult.Cached(it, row.fetchedAtMillis) }
        }
        val seed = seedBody(endpoint)?.let(parse) ?: return BackendResult.Unavailable
        return BackendResult.Cached(seed, fetchedAtMillis = null)
    }

    private companion object {
        const val HTTP_OK = 200
    }
}
