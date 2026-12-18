package io.github.ambatucodedev.betah.core.data.local

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert

@Dao
interface WeatherCacheDao {
    @Upsert
    suspend fun upsert(entry: WeatherCacheEntity)

    @Query("SELECT * FROM weather_cache WHERE location_key = :locationKey")
    suspend fun get(locationKey: String): WeatherCacheEntity?

    @Query("DELETE FROM weather_cache WHERE fetched_at < :cutoffMillis")
    suspend fun deleteOlderThan(cutoffMillis: Long)
}
