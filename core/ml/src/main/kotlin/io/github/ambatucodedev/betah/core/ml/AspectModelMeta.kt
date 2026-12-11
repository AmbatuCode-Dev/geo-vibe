package io.github.ambatucodedev.betah.core.ml

import io.github.ambatucodedev.betah.core.model.Aspect
import io.github.ambatucodedev.betah.core.model.AspectPrediction
import io.github.ambatucodedev.betah.core.model.SentimentLabel
import io.github.ambatucodedev.betah.core.model.Tokenizer
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
internal data class AspectModelMetaJson(
    @SerialName("model_version") val modelVersion: String,
    @SerialName("max_tokens") val maxTokens: Int,
    @SerialName("vocab_size") val vocabSize: Int,
    val aspects: List<String>,
    val labels: List<String>,
    val thresholds: Map<String, Float>
)

internal class AspectModelMetadata(
    val modelVersion: String,
    val vocabSize: Int,
    val thresholds: FloatArray
)

internal object AspectModelMetaParser {
    private val json = Json { ignoreUnknownKeys = true }

    fun parse(text: String): AspectModelMetadata {
        val raw = json.decodeFromString(AspectModelMetaJson.serializer(), text)
        require(raw.modelVersion.isNotBlank()) { "model_version is blank" }
        require(raw.maxTokens == Tokenizer.MAX_TOKENS) {
            "max_tokens ${raw.maxTokens} != ${Tokenizer.MAX_TOKENS}"
        }
        require(raw.vocabSize >= 2) { "vocab_size must be at least 2" }

        val expectedAspects = Aspect.entries.map { it.key }
        require(raw.aspects == expectedAspects) {
            "aspects ${raw.aspects} != $expectedAspects"
        }

        val expectedLabels = SentimentLabel.entries.map { it.key }
        require(raw.labels == expectedLabels) {
            "labels ${raw.labels} != $expectedLabels"
        }

        val thresholds = FloatArray(Aspect.entries.size) { index ->
            val key = Aspect.entries[index].key
            val threshold = requireNotNull(raw.thresholds[key]) { "missing threshold for $key" }
            require(threshold.isFinite() && threshold in 0f..1f) {
                "invalid threshold $threshold for $key"
            }
            threshold
        }
        return AspectModelMetadata(raw.modelVersion, raw.vocabSize, thresholds)
    }
}

internal object AspectOutputDecoder {
    private val aspects = Aspect.entries
    private val labels = SentimentLabel.entries

    val expectedOutputSize: Int = aspects.size * labels.size

    fun decode(probabilities: FloatArray, thresholds: FloatArray): Map<Aspect, AspectPrediction> {
        require(probabilities.size == expectedOutputSize) {
            "expected $expectedOutputSize output values, got ${probabilities.size}"
        }
        require(thresholds.size == aspects.size) {
            "expected ${aspects.size} thresholds, got ${thresholds.size}"
        }

        return buildMap(aspects.size) {
            for (aspectIndex in aspects.indices) {
                val base = aspectIndex * labels.size
                var bestIndex = 0
                var bestProb = -1f
                for (labelIndex in labels.indices) {
                    val prob = probabilities[base + labelIndex]
                    require(prob.isFinite()) { "non-finite probability at aspect $aspectIndex" }
                    if (prob > bestProb) {
                        bestProb = prob
                        bestIndex = labelIndex
                    }
                }
                val confidence = bestProb.coerceIn(0f, 1f)
                val label =
                    if (bestProb < thresholds[aspectIndex]) {
                        SentimentLabel.NONE
                    } else {
                        labels[bestIndex]
                    }
                put(aspects[aspectIndex], AspectPrediction(label = label, confidence = confidence))
            }
        }
    }
}
