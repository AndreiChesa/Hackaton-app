package com.example.wellness_phone.data.remote

import okhttp3.Interceptor
import okhttp3.OkHttpClient

/**
 * Azure Maps tile setup (Render API) for the MapLibre map.
 *
 * The key is never embedded in URLs or the map style; [authInterceptor] attaches it as a
 * `subscription-key` header only for requests to [HOST].
 */
object AzureMapsConfig {

    const val HOST = "atlas.microsoft.com"
    const val DARK_BASE_TILESET = "microsoft.base.darkgrey"
    const val ATTRIBUTION = "© Microsoft Azure Maps · © TomTom"
    const val BASE_LAYER_ID = "azure-base"

    private const val API_VERSION = "2024-04-01"
    private const val TILE_SIZE = 256
    const val SUBSCRIPTION_KEY_HEADER = "subscription-key"

    fun tileUrl(tilesetId: String): String =
        "https://$HOST/map/tile?api-version=$API_VERSION&tilesetId=$tilesetId" +
            "&zoom={z}&x={x}&y={y}&tileSize=$TILE_SIZE"

    /** MapLibre style (JSON): the Azure dark grey map; the tileset already includes the labels. */
    fun darkStyleJson(backgroundColor: String): String = """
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
            { "id": "$BASE_LAYER_ID", "type": "raster", "source": "azure-base" }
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
