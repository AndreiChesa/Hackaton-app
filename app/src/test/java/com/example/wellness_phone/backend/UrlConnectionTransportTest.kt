package com.example.wellness_phone.backend

import com.sun.net.httpserver.HttpServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import java.net.InetSocketAddress

class UrlConnectionTransportTest {

    private lateinit var server: HttpServer
    private var receivedKey: String? = null
    private var receivedBody: String? = null
    private var status = 200

    @Before
    fun setUp() {
        server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        server.createContext("/api/suggestions") { exchange ->
            receivedKey = exchange.requestHeaders.getFirst("X-API-Key")
            receivedBody = exchange.requestBody.bufferedReader().readText()
            val reply = """{"ok":true}""".toByteArray()
            exchange.sendResponseHeaders(status, reply.size.toLong())
            exchange.responseBody.use { it.write(reply) }
        }
        server.start()
    }

    @After
    fun tearDown() {
        server.stop(0)
    }

    private fun url() = "http://127.0.0.1:${server.address.port}/api/suggestions"

    @Test
    fun postsTheBodyWithTheApiKeyHeader() {
        val response = UrlConnectionTransport.post(url(), mapOf("X-API-Key" to "test-key"), """{"a":1}""")

        assertEquals(HttpResponse(200, """{"ok":true}"""), response)
        assertEquals("test-key", receivedKey)
        assertEquals("""{"a":1}""", receivedBody)
    }

    @Test
    fun errorStatusIsReturnedNotThrown() {
        status = 401

        assertEquals(401, UrlConnectionTransport.post(url(), emptyMap(), "{}").code)
    }
}
