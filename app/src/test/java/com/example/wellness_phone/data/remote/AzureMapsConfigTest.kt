package com.example.wellness_phone.data.remote

import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import okhttp3.Interceptor
import okhttp3.Request
import okhttp3.Response
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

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
        val style = AzureMapsConfig.darkStyleJson()

        assertTrue(style.contains(AzureMapsConfig.DARK_BASE_TILESET))
        assertTrue(style.contains(AzureMapsConfig.ATTRIBUTION))
    }

    @Test
    fun `style and urls never contain a subscription key`() {
        val style = AzureMapsConfig.darkStyleJson()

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

    /** Rulează interceptorul pe o cerere și întoarce cererea trimisă mai departe. */
    private fun intercept(url: String, key: String): Request {
        val forwarded = slot<Request>()
        val chain = mockk<Interceptor.Chain> {
            every { request() } returns Request.Builder().url(url).build()
            every { proceed(capture(forwarded)) } returns mockk<Response>()
        }
        AzureMapsConfig.authInterceptor(key).intercept(chain)
        return forwarded.captured
    }
}
