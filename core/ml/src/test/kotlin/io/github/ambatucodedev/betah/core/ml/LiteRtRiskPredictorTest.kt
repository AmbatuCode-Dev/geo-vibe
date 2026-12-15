package io.github.ambatucodedev.betah.core.ml

import io.github.ambatucodedev.betah.core.model.ModelUnavailableException
import io.github.ambatucodedev.betah.core.model.TripInput
import java.io.File
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class LiteRtRiskPredictorTest {
    @Serializable
    private data class ParityFile(
        @SerialName("model_version") val modelVersion: String,
        val features: List<String>,
        val samples: List<ParitySample>
    )

    @Serializable
    private data class ParitySample(val input: List<Float>, val risk: Float)

    private val json = Json { ignoreUnknownKeys = true }

    private fun assetText(name: String): String {
        val candidates =
            listOf(File("src/main/assets/$name"), File("core/ml/src/main/assets/$name"))
        return candidates.first { it.exists() }.readText()
    }

    private class FakeAssets(
        var metaProvider: () -> String,
        var runnerFactory: () -> RiskModelRunner
    ) : RiskModelAssets {
        override fun readMeta(): String = metaProvider()

        override fun openRunner(): RiskModelRunner = runnerFactory()
    }

    private class FakeRunner(private val output: (FloatArray) -> Float) : RiskModelRunner {
        var lastInput: FloatArray? = null
        var closed = false

        override fun run(features: FloatArray): Float {
            lastInput = features
            return output(features)
        }

        override fun close() {
            closed = true
        }
    }

    private val simpleMeta = """
        {
          "model_version": "risk-test",
          "features": ["distance_km", "hour", "is_holiday", "rain_mm_per_hour", "temperature_c"],
          "mean": [4.0, 12.0, 0.0, 3.0, 30.0],
          "std": [2.0, 6.0, 0.5, 5.0, 4.0]
        }
    """.trimIndent()

    private val trip = TripInput(
        distanceKm = 6.0,
        hour = 18,
        isHoliday = true,
        rainMmPerHour = 8.0,
        temperatureC = 26.0
    )

    @Test
    fun shippedMetaMatches20ParitySamples() {
        val meta = RiskModelMetaParser.parse(assetText(RiskModelSpec.META_ASSET))
        val parity = json.decodeFromString(
            ParityFile.serializer(),
            assetText("risk_parity_samples.json")
        )
        assertEquals(meta.modelVersion, parity.modelVersion)
        assertEquals(RiskModelSpec.FEATURES, parity.features)
        assertEquals(20, parity.samples.size)
        for (sample in parity.samples) {
            assertEquals(RiskModelSpec.FEATURE_COUNT, sample.input.size)
            assertTrue(sample.risk in 0f..1f)
        }
    }

    @Test
    fun standardizesTheTripInFeatureOrder() = runTest {
        val runner = FakeRunner { 0.42f }
        val predictor = LiteRtRiskPredictor(
            FakeAssets({ simpleMeta }, { runner }),
            Dispatchers.Unconfined
        )

        assertEquals(0.42f, predictor.predict(trip), 0f)
        assertArrayEquals(
            floatArrayOf(1f, 1f, 2f, 1f, -1f),
            runner.lastInput,
            1e-6f
        )
    }

    @Test
    fun loadsOnceAndClosesTheRunner() = runTest {
        var opened = 0
        val runner = FakeRunner { 0.3f }
        val predictor = LiteRtRiskPredictor(
            FakeAssets({ simpleMeta }, {
                opened++
                runner
            }),
            Dispatchers.Unconfined
        )

        predictor.predict(trip)
        predictor.predict(trip)
        assertEquals(1, opened)

        predictor.close()
        assertTrue(runner.closed)
        assertThrowsModelUnavailable { predictor.predict(trip) }
    }

    @Test
    fun outputOutsideZeroToOneIsUnavailable() = runTest {
        for (bad in listOf(Float.NaN, -0.1f, 1.2f)) {
            val predictor = LiteRtRiskPredictor(
                FakeAssets({ simpleMeta }, { FakeRunner { bad } }),
                Dispatchers.Unconfined
            )
            assertThrowsModelUnavailable { predictor.predict(trip) }
        }
    }

    @Test
    fun loadFailureIsUnavailableAndRetriedNextTime() = runTest {
        var failOpen = true
        val predictor = LiteRtRiskPredictor(
            FakeAssets({ simpleMeta }, {
                if (failOpen) throw UnsatisfiedLinkError("missing native runtime")
                FakeRunner { 0.6f }
            }),
            Dispatchers.Unconfined
        )

        assertThrowsModelUnavailable { predictor.predict(trip) }
        failOpen = false
        assertEquals(0.6f, predictor.predict(trip), 0f)
    }

    @Test
    fun cancellationIsNotWrapped() = runTest {
        val predictor = LiteRtRiskPredictor(
            FakeAssets({ simpleMeta }, { FakeRunner { throw CancellationException("stop") } }),
            Dispatchers.Unconfined
        )
        var cancelled = false
        try {
            predictor.predict(trip)
        } catch (_: CancellationException) {
            cancelled = true
        }
        assertTrue(cancelled)
    }

    @Test
    fun rejectsMetaWithWrongFeaturesOrStd() {
        assertThrows(IllegalArgumentException::class.java) {
            RiskModelMetaParser.parse(simpleMeta.replace("\"hour\", ", ""))
        }
        assertThrows(IllegalArgumentException::class.java) {
            RiskModelMetaParser.parse(simpleMeta.replace("0.5, 5.0", "0.0, 5.0"))
        }
        assertThrows(IllegalArgumentException::class.java) {
            RiskModelMetaParser.parse(
                simpleMeta.replace(
                    "\"is_holiday\", \"rain_mm_per_hour\"",
                    "\"rain_mm_per_hour\", \"is_holiday\""
                )
            )
        }
    }

    private suspend fun assertThrowsModelUnavailable(block: suspend () -> Unit) {
        var threw = false
        try {
            block()
        } catch (_: ModelUnavailableException) {
            threw = true
        }
        assertTrue("Expected ModelUnavailableException", threw)
    }
}
