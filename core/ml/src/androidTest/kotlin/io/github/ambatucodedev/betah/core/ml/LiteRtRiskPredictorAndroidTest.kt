package io.github.ambatucodedev.betah.core.ml

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.ambatucodedev.betah.core.model.TripInput
import kotlin.math.abs
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LiteRtRiskPredictorAndroidTest {
    @Serializable
    private data class ParityFile(
        val samples: List<ParitySample>,
        @SerialName("monotonic_pairs") val monotonicPairs: List<MonotonicPair>
    )

    @Serializable
    private data class ParitySample(val input: List<Float>, val risk: Float)

    /** [higher] differs from [lower] only in [feature], and has more of it. */
    @Serializable
    private data class MonotonicPair(
        val feature: String,
        val lower: List<Float>,
        val higher: List<Float>
    )

    private val json = Json { ignoreUnknownKeys = true }

    private fun trip(values: List<Float>) = TripInput(
        distanceKm = values[0].toDouble(),
        hour = values[1].toInt(),
        isHoliday = values[2] >= 0.5f,
        rainMmPerHour = values[3].toDouble(),
        temperatureC = values[4].toDouble()
    )

    @Test
    fun liteRtMatchesPythonAndRiskMovesTheRightWay() = runTest {
        val assets = ApplicationProvider.getApplicationContext<Context>().assets
        val parity = json.decodeFromString(
            ParityFile.serializer(),
            assets.open("risk_parity_samples.json").bufferedReader().use { it.readText() }
        )
        val predictor = LiteRtRiskPredictor(assets)
        try {
            for (sample in parity.samples) {
                val risk = predictor.predict(trip(sample.input))
                val diff = abs(risk - sample.risk)
                assertTrue("Risk diff $diff exceeds 0.001 for ${sample.input}", diff <= 0.001f)
            }

            // More distance, rain, or heat never lowers the risk; a holiday never raises it.
            val byFeature = parity.monotonicPairs.groupBy { it.feature }
            assertTrue(byFeature.keys == MONOTONIC_FEATURES.keys)
            assertTrue(byFeature.getValue("rain_mm_per_hour").size >= 20)
            for (pair in parity.monotonicPairs) {
                val lower = predictor.predict(trip(pair.lower))
                val higher = predictor.predict(trip(pair.higher))
                val change = MONOTONIC_FEATURES.getValue(pair.feature) * (higher - lower)
                assertTrue(
                    "${pair.feature} moved the risk the wrong way for ${pair.lower}: " +
                        "$lower -> $higher",
                    change >= -TOLERANCE
                )
            }
        } finally {
            predictor.close()
        }
    }

    private companion object {
        /** 1: more never lowers the risk; -1: more never raises it. Hour has no direction. */
        val MONOTONIC_FEATURES = mapOf(
            "distance_km" to 1,
            "is_holiday" to -1,
            "rain_mm_per_hour" to 1,
            "temperature_c" to 1
        )
        const val TOLERANCE = 1e-6f
    }
}
