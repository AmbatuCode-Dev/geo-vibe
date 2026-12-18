package io.github.ambatucodedev.betah.core.data.weather

import io.github.ambatucodedev.betah.core.data.local.WeatherCacheDao
import io.github.ambatucodedev.betah.core.data.local.WeatherCacheEntity
import io.github.ambatucodedev.betah.core.model.GeoPoint
import java.util.Locale

/** Stores one weather reading per rounded location. */
internal interface WeatherCache {
    suspend fun get(locationKey: String): WeatherCacheEntity?

    suspend fun put(entry: WeatherCacheEntity)

    suspend fun deleteOlderThan(cutoffMillis: Long)
}

internal class RoomWeatherCache(private val dao: WeatherCacheDao) : WeatherCache {
    override suspend fun get(locationKey: String) = dao.get(locationKey)

    override suspend fun put(entry: WeatherCacheEntity) = dao.upsert(entry)

    override suspend fun deleteOlderThan(cutoffMillis: Long) = dao.deleteOlderThan(cutoffMillis)
}

/**
 * A location rounded to two decimals, about 1 km (PRD 12.1, 13). Used both as the cache key and as
 * the coordinates sent to Open-Meteo, so the exact location never leaves the device.
 */
internal data class RoundedLocation(val latitude: String, val longitude: String) {
    val key: String get() = "$latitude,$longitude"

    companion object {
        fun of(point: GeoPoint) = RoundedLocation(round(point.lat), round(point.lon))

        // Locale.ROOT keeps the decimal point a dot on every device.
        private fun round(value: Double) = String.format(Locale.ROOT, "%.2f", value + 0.0)
    }
}
