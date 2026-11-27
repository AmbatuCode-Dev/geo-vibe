package io.github.ambatucodedev.betah.core.data.local

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert

@Dao
interface WeatherCacheDao {
    @Upsert
    suspend fun upsert(entry: WeatherCacheEntity)

    @Query("SELECT * FROM weather_cache WHERE area = :area")
    suspend fun get(area: String): WeatherCacheEntity?
}
