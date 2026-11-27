package io.github.ambatucodedev.betah.core.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "weather_cache")
data class WeatherCacheEntity(
    @PrimaryKey val area: String,
    @ColumnInfo(name = "rain_mm") val rainMm: Double,
    @ColumnInfo(name = "temp_c") val tempC: Double,
    /** Epoch milliseconds. */
    @ColumnInfo(name = "fetched_at") val fetchedAt: Long
)
