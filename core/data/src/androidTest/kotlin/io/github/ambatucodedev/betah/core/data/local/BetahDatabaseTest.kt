package io.github.ambatucodedev.betah.core.data.local

import androidx.room.Room
import androidx.room.testing.MigrationTestHelper
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import io.github.ambatucodedev.betah.core.data.reviews.RoomUserReviews
import io.github.ambatucodedev.betah.core.model.Aspect
import io.github.ambatucodedev.betah.core.model.AspectClassifier
import io.github.ambatucodedev.betah.core.model.AspectPrediction
import io.github.ambatucodedev.betah.core.model.SentimentLabel
import java.time.Instant
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class BetahDatabaseTest {
    @get:Rule
    val migrations = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        BetahDatabase::class.java
    )

    private val db = Room.inMemoryDatabaseBuilder(
        ApplicationProvider.getApplicationContext(),
        BetahDatabase::class.java
    ).build()

    private val classifier = object : AspectClassifier {
        override val modelVersion = "test"

        override suspend fun predict(text: String) = Aspect.entries.associateWith {
            AspectPrediction(SentimentLabel.NONE, 1f)
        }
    }

    @After
    fun close() = db.close()

    @Test
    fun reviewRoundTripsThroughTheTables() = runTest {
        val reviews = RoomUserReviews(db.userReviewDao(), classifier) { Instant.ofEpochMilli(1) }
        val draft = reviews.analyze("p1", "Wifi kencang. Ramai sekali")
        val corrected = draft.copy(
            sentences = listOf(
                draft.sentences[0].withCorrection(Aspect.WIFI, SentimentLabel.POSITIVE),
                draft.sentences[1]
            )
        )

        val saved = reviews.save(corrected)
        reviews.save(corrected)

        assertEquals(corrected.sentences, saved.sentences)
        assertEquals(saved, reviews.get("p1"))
        reviews.delete("p1")
        assertNull(reviews.get("p1"))
    }

    @Test
    fun weatherCacheSurvivesTheMigrationToVersionTwo() {
        migrations.createDatabase(NAME, 1).use { v1 ->
            v1.execSQL(
                "INSERT INTO weather_cache VALUES ('-6.23,106.86', 1.5, 28.0, 42)"
            )
        }

        migrations.runMigrationsAndValidate(NAME, 2, true).use { v2 ->
            v2.query("SELECT COUNT(*) FROM weather_cache").use {
                it.moveToFirst()
                assertEquals(1, it.getInt(0))
            }
        }
    }

    @Test
    fun weatherCacheDeletesOnlyRowsOlderThanCutoff() = runTest {
        val dao = db.weatherCacheDao()
        dao.upsert(WeatherCacheEntity("-6.20,106.80", 0.0, 29.0, 100L))
        dao.upsert(WeatherCacheEntity("-6.21,106.81", 0.0, 28.0, 200L))

        dao.deleteOlderThan(200L)

        assertNull(dao.get("-6.20,106.80"))
        assertEquals(200L, dao.get("-6.21,106.81")?.fetchedAt)
    }

    private companion object {
        const val NAME = "migration-test.db"
    }
}
