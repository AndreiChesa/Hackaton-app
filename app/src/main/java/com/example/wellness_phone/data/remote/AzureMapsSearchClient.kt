package com.example.wellness_phone.data.remote

import com.example.wellness_phone.data.model.GeoPoint
import com.example.wellness_phone.util.isValidCoordinate
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import java.util.concurrent.TimeUnit

/** Cheia Azure Maps lipsește din local.properties: nu facem cererea deloc. */
class MissingApiKeyException : IllegalStateException("Lipsește AZURE_MAPS_KEY din local.properties")

/** Azure Maps a răspuns cu un cod HTTP de eroare (ex: 401 cheie invalidă, 429 prea multe cereri). */
class AzureMapsHttpException(val code: Int) : IOException("Azure Maps a răspuns cu HTTP $code")

/**
 * Client pentru Azure Maps Search API (`search/fuzzy/json`).
 *
 * Cheia e trimisă doar în header-ul `subscription-key`, niciodată în URL. Orice eroare (cheie lipsă,
 * rețea, timeout, HTTP, JSON invalid) e întoarsă ca [Result.failure], ca aplicația să nu crape.
 */
class AzureMapsSearchClient(
    private val subscriptionKey: String,
    private val httpClient: OkHttpClient = defaultHttpClient(),
    private val baseUrl: HttpUrl = "https://${AzureMapsConfig.HOST}/".toHttpUrl(),
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) {

    suspend fun searchFuzzy(
        query: String,
        center: GeoPoint,
        radiusMeters: Int,
        limit: Int,
        countrySet: String,
    ): Result<List<SearchResultDto>> {
        if (subscriptionKey.isBlank()) return Result.failure(MissingApiKeyException())
        if (!isValidCoordinate(center.latitude, center.longitude)) {
            return Result.failure(IllegalArgumentException("Coordonate invalide: $center"))
        }

        val url = baseUrl.newBuilder()
            .addPathSegments("search/fuzzy/json")
            .addQueryParameter("api-version", API_VERSION)
            .addQueryParameter("query", query)
            .addQueryParameter("lat", center.latitude.toString())
            .addQueryParameter("lon", center.longitude.toString())
            .addQueryParameter("radius", radiusMeters.toString())
            .addQueryParameter("limit", limit.toString())
            .addQueryParameter("countrySet", countrySet)
            .build()
        val request = Request.Builder()
            .url(url)
            .header(AzureMapsConfig.SUBSCRIPTION_KEY_HEADER, subscriptionKey)
            .get()
            .build()

        return withContext(ioDispatcher) {
            try {
                httpClient.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) throw AzureMapsHttpException(response.code)
                    val body = response.body?.string().orEmpty()
                    Result.success(json.decodeFromString<SearchResponseDto>(body).results)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: IOException) {
                Result.failure(e) // fără rețea, timeout, HTTP 4xx/5xx
            } catch (e: SerializationException) {
                Result.failure(e) // răspuns care nu e JSON-ul așteptat
            } catch (e: IllegalArgumentException) {
                Result.failure(e)
            }
        }
    }

    companion object {
        private const val API_VERSION = "1.0"
        private const val TIMEOUT_SECONDS = 10L

        private val json = Json { ignoreUnknownKeys = true }

        fun defaultHttpClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .readTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .callTimeout(TIMEOUT_SECONDS * 2, TimeUnit.SECONDS)
            .build()
    }
}
