package io.github.ambatucodedev.betah.core.data.weather

import io.github.ambatucodedev.betah.core.data.local.WeatherCacheEntity
import io.github.ambatucodedev.betah.core.model.GeoPoint
import io.github.ambatucodedev.betah.core.model.Weather
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.runBlocking
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

// runBlocking, not runTest: the timeout must use real time while OkHttp waits on a real socket.
class OpenMeteoWeatherSourceTest {
    private val server = MockWebServer()
    private val cache = MemoryCache()
    private var now = 10_000_000L
    private val location = GeoPoint(-6.22618, 106.85834)

    private fun source(timeoutMillis: Long = 2_000) = OpenMeteoWeatherSource(
        api = OpenMeteoWeatherSource.api(server.url("/").toString()),
        cache = cache,
        clock = { now },
        timeoutMillis = timeoutMillis
    )

    private fun respond(body: String, code: Int = 200) =
        server.enqueue(MockResponse.Builder().code(code).body(body).build())

    @Before
    fun start() = server.start()

    @After
    fun stop() = server.close()

    @Test
    fun fetchesRoundedLocationAndCachesTheReading() = runBlocking {
        respond("""{"current":{"interval":900,"precipitation":0.5,"temperature_2m":27.4}}""")

        val weather = source().current(location)

        // 0.5 mm in 15 minutes is 2 mm per hour.
        assertEquals(Weather(rainMmPerHour = 2.0, temperatureC = 27.4), weather)
        val url = server.takeRequest().url
        assertEquals("-6.23", url.queryParameter("latitude"))
        assertEquals("106.86", url.queryParameter("longitude"))
        assertEquals(
            WeatherCacheEntity("-6.23,106.86", 2.0, 27.4, now),
            cache.entries["-6.23,106.86"]
        )
    }

    @Test
    fun freshCacheIsUsedWithoutTheNetwork() = runBlocking {
        cache.entries["-6.23,106.86"] =
            WeatherCacheEntity("-6.23,106.86", 0.0, 30.0, now - 59 * 60_000)

        assertEquals(Weather(0.0, 30.0), source().current(location))
        assertEquals(0, server.requestCount)
    }

    @Test
    fun staleCacheCountsAsEmpty() = runBlocking {
        cache.entries["-6.23,106.86"] =
            WeatherCacheEntity("-6.23,106.86", 0.0, 30.0, now - 61 * 60_000)
        respond("error", code = 500)

        assertNull(source().current(location))
        assertEquals(1, server.requestCount)
    }

    @Test
    fun offlineNeverAsksTheNetwork() = runBlocking {
        assertNull(source().current(location, allowNetwork = false))
        assertEquals(0, server.requestCount)
    }

    @Test
    fun givesUpAfterTheTimeout() = runBlocking {
        server.enqueue(
            MockResponse.Builder()
                .body("""{"current":{"precipitation":0,"temperature_2m":30}}""")
                .headersDelay(3, TimeUnit.SECONDS)
                .build()
        )

        val started = System.nanoTime()
        val weather = source(timeoutMillis = 200).current(location)

        assertNull(weather)
        assertEquals(true, System.nanoTime() - started < TimeUnit.SECONDS.toNanos(2))
    }

    @Test
    fun cachingNewReadingDeletesEntriesOlderThanAnHour() = runBlocking {
        val freshKey = "-6.20,106.80"
        val boundaryKey = "-6.21,106.81"
        val staleKey = "-6.22,106.82"
        cache.entries[freshKey] =
            WeatherCacheEntity(freshKey, 0.0, 29.0, now - 59 * 60_000L)
        cache.entries[boundaryKey] =
            WeatherCacheEntity(boundaryKey, 0.0, 28.0, now - 60 * 60_000L)
        cache.entries[staleKey] =
            WeatherCacheEntity(staleKey, 1.0, 27.0, now - 60 * 60_000L - 1)
        respond("""{"current":{"interval":900,"precipitation":0.5,"temperature_2m":27.4}}""")

        source().current(location)

        assertEquals(setOf("-6.23,106.86", freshKey, boundaryKey), cache.entries.keys)
    }

    private class MemoryCache : WeatherCache {
        val entries = mutableMapOf<String, WeatherCacheEntity>()

        override suspend fun get(locationKey: String) = entries[locationKey]

        override suspend fun put(entry: WeatherCacheEntity) {
            entries[entry.locationKey] = entry
        }

        override suspend fun deleteOlderThan(cutoffMillis: Long) {
            entries.entries.removeAll { it.value.fetchedAt < cutoffMillis }
        }
    }
}
