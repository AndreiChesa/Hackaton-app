package com.example.wellness_phone.data

import java.time.Clock

class ApiCacheRepository(private val dao: ApiCacheDao, private val clock: Clock) {

    suspend fun get(endpoint: String): ApiCacheEntity? = dao.get(endpoint)

    suspend fun put(endpoint: String, body: String) =
        dao.put(ApiCacheEntity(endpoint = endpoint, body = body, fetchedAtMillis = clock.millis()))
}
