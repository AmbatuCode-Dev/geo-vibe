package io.github.ambatucodedev.betah.core.data.local

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(entities = [WeatherCacheEntity::class], version = 1, exportSchema = true)
abstract class BetahDatabase : RoomDatabase() {
    abstract fun weatherCacheDao(): WeatherCacheDao
}
