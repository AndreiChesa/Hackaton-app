package com.example.wellness_phone.data.remote

import okhttp3.Interceptor
import okhttp3.OkHttpClient

/**
 * Configurarea tile-urilor Azure Maps (Render API) pentru harta MapLibre.
 *
 * Cheia nu apare niciodată în URL-uri sau în stilul hărții: o adaugă [authInterceptor] ca header
 * `subscription-key`, doar pentru cererile către [HOST]. Astfel nu ajunge nici în log-uri.
 */
object AzureMapsConfig {

    const val HOST = "atlas.microsoft.com"
    const val DARK_BASE_TILESET = "microsoft.base.darkgrey"
    const val ATTRIBUTION = "© Microsoft Azure Maps · © TomTom"

    private const val API_VERSION = "2024-04-01"
    private const val TILE_SIZE = 256
    const val SUBSCRIPTION_KEY_HEADER = "subscription-key"

    fun tileUrl(tilesetId: String): String =
        "https://$HOST/map/tile?api-version=$API_VERSION&tilesetId=$tilesetId" +
            "&zoom={z}&x={x}&y={y}&tileSize=$TILE_SIZE"

    /** Stil MapLibre (JSON): harta Azure grayscale dark (tileset-ul include și etichetele). */
    fun darkStyleJson(backgroundColor: String = "#0A0A12"): String = """
        {
          "version": 8,
          "name": "azure-maps-dark",
          "sources": {
            "azure-base": {
              "type": "raster",
              "tiles": ["${tileUrl(DARK_BASE_TILESET)}"],
              "tileSize": $TILE_SIZE,
              "maxzoom": 22,
              "attribution": "$ATTRIBUTION"
            }
          },
          "layers": [
            { "id": "background", "type": "background", "paint": { "background-color": "$backgroundColor" } },
            { "id": "azure-base", "type": "raster", "source": "azure-base" }
          ]
        }
    """.trimIndent()

    fun authInterceptor(subscriptionKey: String): Interceptor = Interceptor { chain ->
        val request = chain.request()
        if (request.url.host == HOST && subscriptionKey.isNotBlank()) {
            chain.proceed(request.newBuilder().header(SUBSCRIPTION_KEY_HEADER, subscriptionKey).build())
        } else {
            chain.proceed(request)
        }
    }

    fun createHttpClient(subscriptionKey: String): OkHttpClient =
        OkHttpClient.Builder()
            .addInterceptor(authInterceptor(subscriptionKey))
            .build()
}
