package io.github.ambatucodedev.betah.core.data.weather

import io.github.ambatucodedev.betah.core.data.local.WeatherCacheDao
import io.github.ambatucodedev.betah.core.data.local.WeatherCacheEntity
import io.github.ambatucodedev.betah.core.model.GeoPoint
import io.github.ambatucodedev.betah.core.model.Weather
import io.github.ambatucodedev.betah.core.model.WeatherSource
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory

/**
 * Current weather from Open-Meteo (PRD P1-3).
 *
 * - A cached reading at most 60 minutes old is used without asking the network.
 * - Otherwise Open-Meteo is asked, waiting at most 2 seconds, and the answer is cached.
 * - Offline, after a failure, or with only an older reading, the weather is unavailable (`null`).
 */
class OpenMeteoWeatherSource internal constructor(
    private val api: OpenMeteoApi,
    private val cache: WeatherCache,
    private val clock: () -> Long = System::currentTimeMillis,
    private val timeoutMillis: Long = TIMEOUT_MILLIS
) : WeatherSource {
    override suspend fun current(location: GeoPoint, allowNetwork: Boolean): Weather? {
        val rounded = RoundedLocation.of(location)
        val cached = cache.get(rounded.key)?.takeIf { clock() - it.fetchedAt in 0..MAX_AGE_MILLIS }
        if (cached != null) return Weather(cached.rainMm, cached.tempC)
        if (!allowNetwork) return null

        val current = withTimeoutOrNull(timeoutMillis) {
            try {
                api.current(rounded.latitude, rounded.longitude).current
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                null
            }
        } ?: return null

        val weather = Weather(current.rainMmPerHour, current.temperatureC)
        val now = clock()
        cache.put(
            WeatherCacheEntity(rounded.key, weather.rainMmPerHour, weather.temperatureC, now)
        )
        cache.deleteOlderThan(now - MAX_AGE_MILLIS)
        return weather
    }

    companion object {
        const val TIMEOUT_MILLIS = 2_000L
        const val MAX_AGE_MILLIS = 60 * 60 * 1000L
        const val BASE_URL = "https://api.open-meteo.com/"

        fun create(dao: WeatherCacheDao, baseUrl: String = BASE_URL): OpenMeteoWeatherSource =
            OpenMeteoWeatherSource(api(baseUrl), RoomWeatherCache(dao))

        internal fun api(baseUrl: String): OpenMeteoApi {
            val client = OkHttpClient.Builder()
                .callTimeout(TIMEOUT_MILLIS, TimeUnit.MILLISECONDS)
                .build()
            val json = Json { ignoreUnknownKeys = true }
            return Retrofit.Builder()
                .baseUrl(baseUrl)
                .client(client)
                .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
                .build()
                .create(OpenMeteoApi::class.java)
        }
    }
}
