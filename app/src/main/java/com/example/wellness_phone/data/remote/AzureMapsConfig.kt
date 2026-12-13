package com.example.wellness_phone.data.remote

import okhttp3.Interceptor
import okhttp3.OkHttpClient

/**
 * Tile setup for the MapLibre map: Azure Maps (Render API) with a key, OpenStreetMap's key-less tiles without one.
 *
 * The key is never embedded in URLs or the map style; [authInterceptor] attaches it as a
 * `subscription-key` header only for requests to [HOST]. OpenStreetMap requests carry only tile coordinates.
 */
object AzureMapsConfig {

    const val HOST = "atlas.microsoft.com"
    const val DARK_BASE_TILESET = "microsoft.base.darkgrey"
    const val ATTRIBUTION = "© Microsoft Azure Maps © TomTom"
    const val BASE_LAYER_ID = "base"

    const val OSM_HOST = "tile.openstreetmap.org"
    const val OSM_ATTRIBUTION = "© OpenStreetMap contributors"
    private const val OSM_MAX_ZOOM = 19
    // The OpenStreetMap tile servers ask every app to identify itself.
    const val OSM_USER_AGENT = "Foreground-hackathon-demo (Android)"
    private const val AZURE_MAX_ZOOM = 22

    enum class TileSource { AZURE, OSM }

    /** Without a key, Azure answers every tile with 401, so the key-less OpenStreetMap tiles are used instead. */
    fun tileSourceFor(subscriptionKey: String): TileSource =
        if (subscriptionKey.isBlank()) TileSource.OSM else TileSource.AZURE

    /** The credit the tiles' licence asks for; also shown as text on the map, as MapLibre's (i) lists only linked ones. */
    fun attributionFor(source: TileSource): String = if (source == TileSource.AZURE) ATTRIBUTION else OSM_ATTRIBUTION

    fun osmTileUrls(): List<String> = listOf("https://$OSM_HOST/{z}/{x}/{y}.png")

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
            TileSource.OSM -> osmTileUrls()
        }
        val maxZoom = if (source == TileSource.AZURE) AZURE_MAX_ZOOM else OSM_MAX_ZOOM
        val attribution = attributionFor(source)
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
        } else if (request.url.host == OSM_HOST) {
            chain.proceed(request.newBuilder().header("User-Agent", OSM_USER_AGENT).build())
        } else {
            chain.proceed(request)
        }
    }

    fun createHttpClient(subscriptionKey: String): OkHttpClient =
        OkHttpClient.Builder()
            .addInterceptor(authInterceptor(subscriptionKey))
            .build()
}
