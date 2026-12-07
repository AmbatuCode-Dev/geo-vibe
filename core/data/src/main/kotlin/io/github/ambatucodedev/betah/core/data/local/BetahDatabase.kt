package io.github.ambatucodedev.betah.core.data.local

import android.content.Context
import androidx.room.AutoMigration
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        WeatherCacheEntity::class,
        ReviewEntity::class,
        ReviewSentenceEntity::class,
        ReviewAspectEntity::class
    ],
    version = 2,
    exportSchema = true,
    autoMigrations = [AutoMigration(from = 1, to = 2)]
)
abstract class BetahDatabase : RoomDatabase() {
    abstract fun weatherCacheDao(): WeatherCacheDao

    abstract fun userReviewDao(): UserReviewDao

    companion object {
        /** The app's backup rules exclude this file (PRD 13). */
        const val NAME = "betah.db"

        fun build(context: Context): BetahDatabase =
            Room.databaseBuilder(context, BetahDatabase::class.java, NAME).build()
    }
}
