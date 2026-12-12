package com.example.wellness_phone.backend

import java.net.HttpURLConnection
import java.net.URL

// A call can take about 10 s on the backend, so the contract suggests a 15 s client timeout.
private const val TIMEOUT_MILLIS = 15_000

data class HttpResponse(val code: Int, val body: String)

// Blocking; BackendClient calls it off the main thread. Throws IOException on network failure or timeout.
fun interface HttpTransport {
    fun post(url: String, headers: Map<String, String>, body: String): HttpResponse
}

object UrlConnectionTransport : HttpTransport {
    override fun post(url: String, headers: Map<String, String>, body: String): HttpResponse {
        val connection = URL(url).openConnection() as HttpURLConnection
        try {
            connection.requestMethod = "POST"
            connection.connectTimeout = TIMEOUT_MILLIS
            connection.readTimeout = TIMEOUT_MILLIS
            connection.doOutput = true
            headers.forEach(connection::setRequestProperty)
            connection.outputStream.use { it.write(body.toByteArray()) }
            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            return HttpResponse(code, stream?.bufferedReader()?.use { it.readText() }.orEmpty())
        } finally {
            connection.disconnect()
        }
    }
}
