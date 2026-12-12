package com.example.wellness_phone.data.remote

import okhttp3.Interceptor
import okhttp3.OkHttpClient

/**
 * Tile setup for the MapLibre map: Azure Maps (Render API) with a key, CARTO's key-less dark basemap without one.
 *
 * The key is never embedded in URLs or the map style; [authInterceptor] attaches it as a
 * `subscription-key` header only for requests to [HOST]. CARTO requests carry only tile coordinates.
 */
object AzureMapsConfig {

    const val HOST = "atlas.microsoft.com"
    const val DARK_BASE_TILESET = "microsoft.base.darkgrey"
    const val ATTRIBUTION = "© Microsoft Azure Maps © TomTom"
    const val BASE_LAYER_ID = "base"

    const val CARTO_HOST = "basemaps.cartocdn.com"
    const val CARTO_ATTRIBUTION = "© OpenStreetMap contributors © CARTO"
    private val CARTO_SUBDOMAINS = listOf("a", "b", "c", "d")
    private const val CARTO_MAX_ZOOM = 20
    private const val AZURE_MAX_ZOOM = 22

    enum class TileSource { AZURE, CARTO }

    /** Without a key, Azure answers every tile with 401, so the key-less CARTO tiles are used instead. */
    fun tileSourceFor(subscriptionKey: String): TileSource =
        if (subscriptionKey.isBlank()) TileSource.CARTO else TileSource.AZURE

    fun cartoDarkTileUrls(): List<String> = CARTO_SUBDOMAINS.map { "https://$it.$CARTO_HOST/dark_all/{z}/{x}/{y}.png" }

    private const val API_VERSION = "2024-04-01"
    private const val TILE_SIZE = 256
    const val SUBSCRIPTION_KEY_HEADER = "subscription-key"

    fun tileUrl(tilesetId: String): String =
        "https://$HOST/map/tile?api-version=$API_VERSION&tilesetId=$tilesetId" +
            "&zoom={z}&x={x}&y={y}&tileSize=$TILE_SIZE"

    /** MapLibre style (JSON): a dark raster map that already includes the labels. Both sources use 256 px tiles. */
    fun darkStyleJson(backgroundColor: String, source: TileSource = TileSource.AZURE): String {
        val tiles = when (source) {
            TileSource.AZURE -> listOf(tileUrl(DARK_BASE_TILESET))
            TileSource.CARTO -> cartoDarkTileUrls()
        }
        val maxZoom = if (source == TileSource.AZURE) AZURE_MAX_ZOOM else CARTO_MAX_ZOOM
        val attribution = if (source == TileSource.AZURE) ATTRIBUTION else CARTO_ATTRIBUTION
        return """
            {
              "version": 8,
              "name": "dark-base",
              "sources": {
                "base": {
                  "type": "raster",
                  "tiles": [${tiles.joinToString { "\"$it\"" }}],
                  "tileSize": $TILE_SIZE,
                  "maxzoom": $maxZoom,
                  "attribution": "$attribution"
                }
              },
              "layers": [
                { "id": "background", "type": "background", "paint": { "background-color": "$backgroundColor" } },
                { "id": "$BASE_LAYER_ID", "type": "raster", "source": "base" }
              ]
            }
        """.trimIndent()
    }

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
