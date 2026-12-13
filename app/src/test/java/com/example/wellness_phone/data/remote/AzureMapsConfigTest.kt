package com.example.wellness_phone.data.remote

import okhttp3.Call
import okhttp3.Connection
import okhttp3.Interceptor
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.TimeUnit

class AzureMapsConfigTest {

    private val fakeKey = "test-key-123"

    @Test
    fun `tile url targets the tileset and keeps MapLibre placeholders`() {
        val url = AzureMapsConfig.tileUrl(AzureMapsConfig.DARK_BASE_TILESET)

        assertTrue(url.startsWith("https://atlas.microsoft.com/map/tile?"))
        assertTrue(url.contains("tilesetId=microsoft.base.darkgrey"))
        assertTrue(url.contains("zoom={z}&x={x}&y={y}"))
    }

    @Test
    fun `dark style uses the grayscale dark tileset with attribution`() {
        val style = AzureMapsConfig.darkStyleJson("#121318")

        assertTrue(style.contains(AzureMapsConfig.DARK_BASE_TILESET))
        assertTrue(style.contains(AzureMapsConfig.ATTRIBUTION))
    }

    @Test
    fun `a blank key uses the key-less OpenStreetMap tiles, a key uses Azure`() {
        assertEquals(AzureMapsConfig.TileSource.OSM, AzureMapsConfig.tileSourceFor(""))
        assertEquals(AzureMapsConfig.TileSource.OSM, AzureMapsConfig.tileSourceFor("  "))
        assertEquals(AzureMapsConfig.TileSource.AZURE, AzureMapsConfig.tileSourceFor(fakeKey))
    }

    @Test
    fun `OpenStreetMap style uses its tile server with its attribution and no Azure host`() {
        val style = AzureMapsConfig.darkStyleJson("#121318", AzureMapsConfig.TileSource.OSM)

        assertTrue(style.contains("https://tile.openstreetmap.org/{z}/{x}/{y}.png"))
        assertTrue(style.contains(AzureMapsConfig.OSM_ATTRIBUTION))
        assertFalse(style.contains(AzureMapsConfig.HOST))
    }

    @Test
    fun `style and urls never contain a subscription key`() {
        val style = AzureMapsConfig.darkStyleJson("#121318")

        assertFalse(style.contains("subscription-key"))
        assertFalse(AzureMapsConfig.tileUrl("any").contains("subscription-key"))
    }

    @Test
    fun `interceptor adds the key header for Azure Maps requests`() {
        val sent = intercept("https://atlas.microsoft.com/map/tile?x=1", fakeKey)

        assertEquals(fakeKey, sent.header("subscription-key"))
    }

    @Test
    fun `interceptor never sends the key to other hosts`() {
        val sent = intercept("https://example.com/tile.png", fakeKey)

        assertNull(sent.header("subscription-key"))
    }

    @Test
    fun `blank key adds no header`() {
        val sent = intercept("https://atlas.microsoft.com/map/tile", "")

        assertNull(sent.header("subscription-key"))
    }

    private fun intercept(url: String, key: String): Request {
        val chain = FakeInterceptorChain(Request.Builder().url(url).build())
        AzureMapsConfig.authInterceptor(key).intercept(chain)
        return requireNotNull(chain.forwarded)
    }

    private class FakeInterceptorChain(private val initial: Request) : Interceptor.Chain {
        var forwarded: Request? = null
            private set

        override fun request(): Request = initial

        override fun proceed(request: Request): Response {
            forwarded = request
            return Response.Builder()
                .request(request)
                .protocol(Protocol.HTTP_1_1)
                .code(200)
                .message("OK")
                .body("".toResponseBody())
                .build()
        }

        override fun call(): Call = error("unused")
        override fun connectTimeoutMillis(): Int = 0
        override fun connection(): Connection? = null
        override fun readTimeoutMillis(): Int = 0
        override fun withConnectTimeout(timeout: Int, unit: TimeUnit): Interceptor.Chain = this
        override fun withReadTimeout(timeout: Int, unit: TimeUnit): Interceptor.Chain = this
        override fun withWriteTimeout(timeout: Int, unit: TimeUnit): Interceptor.Chain = this
        override fun writeTimeoutMillis(): Int = 0
    }

    @Test
    fun creditMatchesTheTileSource() {
        assertEquals("© OpenStreetMap contributors", AzureMapsConfig.attributionFor(AzureMapsConfig.tileSourceFor("")))
        assertEquals(AzureMapsConfig.ATTRIBUTION, AzureMapsConfig.attributionFor(AzureMapsConfig.tileSourceFor("key")))
    }
}
