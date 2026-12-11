package io.github.ambatucodedev.betah.core.ml

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.ambatucodedev.betah.core.model.Aspect
import io.github.ambatucodedev.betah.core.model.ModelUnavailableException
import io.github.ambatucodedev.betah.core.model.SentimentLabel
import io.github.ambatucodedev.betah.core.model.Tokenizer
import io.github.ambatucodedev.betah.core.model.Vocabulary
import kotlin.math.abs
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LiteRtAspectClassifierAndroidTest {
    @Serializable
    private data class ParityFile(
        @SerialName("model_version") val modelVersion: String,
        val samples: List<ParitySample>
    )

    @Serializable
    private data class ParitySample(
        val text: String,
        val tokens: List<Int>,
        val probs: List<List<Float>>,
        val labels: Map<String, String>
    )

    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun liteRtOutputMatchesPythonParityWithinTolerance() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val assets = context.assets
        val parity = json.decodeFromString(
            ParityFile.serializer(),
            assets.open("parity_samples.json").bufferedReader().use { it.readText() }
        )
        val vocabulary = Vocabulary.parse(
            assets.open(AspectModelSpec.VOCAB_ASSET).bufferedReader().use { it.readText() }
        )

        CompiledModelRunner.open(assets, AspectModelSpec.MODEL_ASSET).use { runner ->
            for (sample in parity.samples) {
                val tokens = Tokenizer.encode(sample.text, vocabulary)
                assertArrayEquals(sample.tokens.toIntArray(), tokens)
                val actual = runner.run(tokens)
                val expected = sample.probs.flatten().toFloatArray()
                assertEquals(expected.size, actual.size)
                val maxDiff = actual.indices.maxOf { abs(actual[it] - expected[it]) }
                assertTrue(
                    "Max prob diff $maxDiff exceeds 0.001 for \"${sample.text}\"",
                    maxDiff <= 0.001f
                )
            }
        }

        val classifier = LiteRtAspectClassifier(assets)
        try {
            assertEquals(parity.modelVersion, classifier.modelVersion)
            for (sample in parity.samples) {
                val predicted = classifier.predict(sample.text)
                for (aspect in Aspect.entries) {
                    val expectedLabel = SentimentLabel.entries.first {
                        it.key == sample.labels.getValue(aspect.key)
                    }
                    assertEquals(expectedLabel, predicted.getValue(aspect).label)
                }
            }

            val query = classifier.predict("sepi, banyak colokan")
            assertEquals(SentimentLabel.POSITIVE, query.getValue(Aspect.POWER_OUTLET).label)
            assertEquals(SentimentLabel.POSITIVE, query.getValue(Aspect.CROWD).label)

            val blank = classifier.predict("   ")
            assertTrue(blank.values.all { it.label == SentimentLabel.NONE })
        } finally {
            classifier.close()
        }

        var closed = false
        try {
            classifier.predict("sepi")
        } catch (_: ModelUnavailableException) {
            closed = true
        }
        assertTrue(closed)
    }
}
