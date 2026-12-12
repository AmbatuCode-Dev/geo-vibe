package io.github.ambatucodedev.betah.core.ml

import io.github.ambatucodedev.betah.core.model.Aspect
import io.github.ambatucodedev.betah.core.model.AspectPrediction
import io.github.ambatucodedev.betah.core.model.ModelUnavailableException
import io.github.ambatucodedev.betah.core.model.SentimentLabel
import io.github.ambatucodedev.betah.core.model.Tokenizer
import io.github.ambatucodedev.betah.core.model.Vocabulary
import java.io.File
import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class LiteRtAspectClassifierTest {
    @Serializable
    private data class ParityFile(
        @SerialName("model_version") val modelVersion: String,
        @SerialName("max_tokens") val maxTokens: Int,
        val aspects: List<String>,
        val labels: List<String>,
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

    private fun assetText(name: String): String {
        val candidates =
            listOf(File("src/main/assets/$name"), File("core/ml/src/main/assets/$name"))
        return candidates.first { it.exists() }.readText()
    }

    private class FakeAssets(
        var metaProvider: () -> String,
        var vocabProvider: () -> String,
        var runnerFactory: () -> AspectModelRunner
    ) : AspectModelAssets {
        override fun readMeta(): String = metaProvider()

        override fun readVocab(): String = vocabProvider()

        override fun openRunner(): AspectModelRunner = runnerFactory()
    }

    @Test
    fun shippedAssetsMatchMetadataVocabularyAnd20ParitySamples() = runTest {
        val metaText = assetText(AspectModelSpec.META_ASSET)
        val vocabText = assetText(AspectModelSpec.VOCAB_ASSET)
        val parity = json.decodeFromString(
            ParityFile.serializer(),
            assetText("parity_samples.json")
        )

        val meta = AspectModelMetaParser.parse(metaText)
        val vocabulary = Vocabulary.parse(vocabText)
        assertEquals(meta.vocabSize, vocabulary.size)
        assertEquals(meta.modelVersion, parity.modelVersion)
        assertEquals(Tokenizer.MAX_TOKENS, parity.maxTokens)
        assertEquals(Aspect.entries.map { it.key }, parity.aspects)
        assertEquals(SentimentLabel.entries.map { it.key }, parity.labels)
        assertEquals(20, parity.samples.size)

        val probsByTokens = parity.samples.associate { sample ->
            val encoded = Tokenizer.encode(sample.text, vocabulary)
            assertArrayEquals(
                "Token mismatch for \"${sample.text}\"",
                sample.tokens.toIntArray(),
                encoded
            )
            sample.tokens to sample.probs.flatten().toFloatArray()
        }

        val classifier = LiteRtAspectClassifier(
            assets = FakeAssets(
                metaProvider = { metaText },
                vocabProvider = { vocabText },
                runnerFactory = {
                    object : AspectModelRunner {
                        override fun run(tokens: IntArray): FloatArray =
                            probsByTokens.getValue(tokens.toList())

                        override fun close() = Unit
                    }
                }
            ),
            dispatcher = Dispatchers.Unconfined
        )

        assertEquals(parity.modelVersion, classifier.modelVersion)
        for (sample in parity.samples) {
            val prediction = classifier.predict(sample.text)
            assertEquals(Aspect.entries.toSet(), prediction.keys)
            for ((aspectIndex, aspect) in Aspect.entries.withIndex()) {
                val expectedLabelKey = sample.labels.getValue(aspect.key)
                val expectedLabel = SentimentLabel.entries.first { it.key == expectedLabelKey }
                val expectedConf = sample.probs[aspectIndex].max()
                assertEquals(
                    "Label mismatch for ${aspect.key} on \"${sample.text}\"",
                    expectedLabel,
                    prediction.getValue(aspect).label
                )
                assertEquals(
                    expectedConf,
                    prediction.getValue(aspect).confidence,
                    1e-6f
                )
            }
        }
        classifier.close()
    }

    @Test
    fun appliesThresholdsAndPreservesRawConfidence() {
        val thresholds = FloatArray(Aspect.entries.size) { 0.5f }
        // colokan: below threshold (0.49 -> NONE, confidence 0.49)
        // wifi: exactly at threshold (0.50 -> POSITIVE, confidence 0.50)
        // harga: high negative (0.85 -> NEGATIVE, confidence 0.85)
        // keramaian: none highest above threshold (0.70 -> NONE)
        // parkir: minor float overshoot clamped to 1.0 (1.0000001 -> POSITIVE, confidence 1.0)
        val probs = floatArrayOf(
            0.20f, 0.31f, 0.49f,
            0.25f, 0.25f, 0.50f,
            0.05f, 0.85f, 0.10f,
            0.70f, 0.20f, 0.10f,
            -0.0f, 0.0f, 1.0000001f
        )

        val decoded = AspectOutputDecoder.decode(probs, thresholds)

        assertEquals(AspectPrediction(SentimentLabel.NONE, 0.49f), decoded[Aspect.POWER_OUTLET])
        assertEquals(AspectPrediction(SentimentLabel.POSITIVE, 0.50f), decoded[Aspect.WIFI])
        assertEquals(AspectPrediction(SentimentLabel.NEGATIVE, 0.85f), decoded[Aspect.PRICE])
        assertEquals(AspectPrediction(SentimentLabel.NONE, 0.70f), decoded[Aspect.CROWD])
        assertEquals(AspectPrediction(SentimentLabel.POSITIVE, 1.0f), decoded[Aspect.PARKING])
    }

    @Test
    fun serializesConcurrentInferenceAndClosesRunnerCleanly() = runTest {
        val activeCalls = AtomicInteger(0)
        val maxConcurrent = AtomicInteger(0)
        var runnerClosed = false

        val classifier = LiteRtAspectClassifier(
            assets = FakeAssets(
                metaProvider = { assetText(AspectModelSpec.META_ASSET) },
                vocabProvider = { assetText(AspectModelSpec.VOCAB_ASSET) },
                runnerFactory = {
                    object : AspectModelRunner {
                        override fun run(tokens: IntArray): FloatArray {
                            val current = activeCalls.incrementAndGet()
                            maxConcurrent.updateAndGet { max -> maxOf(max, current) }
                            Thread.sleep(5)
                            activeCalls.decrementAndGet()
                            return FloatArray(AspectOutputDecoder.expectedOutputSize) { index ->
                                if (index % 3 == 0) 0.9f else 0.05f
                            }
                        }

                        override fun close() {
                            runnerClosed = true
                        }
                    }
                }
            )
        )

        val results = (1..8).map {
            async(Dispatchers.Default) { classifier.predict("sepi, banyak colokan") }
        }.awaitAll()

        assertEquals(1, maxConcurrent.get())
        assertTrue(results.all { it.size == Aspect.entries.size })

        classifier.close()
        assertTrue(runnerClosed)

        var threwClosed = false
        try {
            classifier.predict("wifi kenceng")
        } catch (_: ModelUnavailableException) {
            threwClosed = true
        }
        assertTrue(threwClosed)
    }

    @Test
    fun wrapsLoadAndInferenceFailuresInModelUnavailableAndRetriesLoad() = runTest {
        var shouldFailOpen = true
        var failOutputShape = false
        val assets = FakeAssets(
            metaProvider = { assetText(AspectModelSpec.META_ASSET) },
            vocabProvider = { assetText(AspectModelSpec.VOCAB_ASSET) },
            runnerFactory = {
                if (shouldFailOpen) throw UnsatisfiedLinkError("missing native runtime")
                object : AspectModelRunner {
                    override fun run(tokens: IntArray): FloatArray = if (failOutputShape) {
                        floatArrayOf(1f)
                    } else {
                        FloatArray(AspectOutputDecoder.expectedOutputSize) {
                            if (it % 3 == 0) 0.9f else 0.05f
                        }
                    }

                    override fun close() = Unit
                }
            }
        )

        val classifier = LiteRtAspectClassifier(assets, Dispatchers.Unconfined)
        assertThrowsModelUnavailable { classifier.predict("wifi cepat") }

        shouldFailOpen = false
        val recovered = classifier.predict("wifi cepat")
        assertEquals(Aspect.entries.toSet(), recovered.keys)

        failOutputShape = true
        assertThrowsModelUnavailable { classifier.predict("wifi cepat") }
    }

    @Test
    fun propagatesCancellationExceptionWithoutWrapping() = runTest {
        val classifier = LiteRtAspectClassifier(
            assets = FakeAssets(
                metaProvider = { assetText(AspectModelSpec.META_ASSET) },
                vocabProvider = { assetText(AspectModelSpec.VOCAB_ASSET) },
                runnerFactory = {
                    object : AspectModelRunner {
                        override fun run(tokens: IntArray): FloatArray =
                            throw CancellationException("cancelled")

                        override fun close() = Unit
                    }
                }
            ),
            dispatcher = Dispatchers.Unconfined
        )

        var cancelled = false
        try {
            classifier.predict("sepi")
        } catch (_: CancellationException) {
            cancelled = true
        }
        assertTrue(cancelled)
    }

    @Test
    fun rejectsVocabSizeMismatchWithMetadata() = runTest {
        val metaText = assetText(AspectModelSpec.META_ASSET)
        val smallVocab = "[PAD]\n[UNK]\nsepi\n"
        val classifier = LiteRtAspectClassifier(
            assets = FakeAssets(
                metaProvider = { metaText },
                vocabProvider = { smallVocab },
                runnerFactory = {
                    object : AspectModelRunner {
                        override fun run(tokens: IntArray): FloatArray =
                            FloatArray(AspectOutputDecoder.expectedOutputSize)

                        override fun close() = Unit
                    }
                }
            ),
            dispatcher = Dispatchers.Unconfined
        )

        assertThrowsModelUnavailable { classifier.predict("sepi") }
        assertThrows(IllegalArgumentException::class.java) {
            AspectModelMetaParser.parse("{}")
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
