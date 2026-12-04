package io.github.ambatucodedev.betah.core.testing

import io.github.ambatucodedev.betah.core.model.Aspect
import io.github.ambatucodedev.betah.core.model.AspectClassifier
import io.github.ambatucodedev.betah.core.model.AspectPrediction
import io.github.ambatucodedev.betah.core.model.ModelUnavailableException
import io.github.ambatucodedev.betah.core.model.SentimentLabel

/**
 * Returns [predictions] for every text, filled up to all five aspects with
 * [SentimentLabel.NONE] as the contract requires. Throws [ModelUnavailableException] while
 * [unavailable] is `true`.
 */
class FakeAspectClassifier(
    var predictions: Map<Aspect, AspectPrediction> = emptyMap(),
    var unavailable: Boolean = false,
    override val modelVersion: String = "fake"
) : AspectClassifier {
    val texts = mutableListOf<String>()

    override suspend fun predict(text: String): Map<Aspect, AspectPrediction> {
        texts += text
        if (unavailable) throw ModelUnavailableException("fake classifier is unavailable")
        return Aspect.entries.associateWith { predictions[it] ?: NONE }
    }

    private companion object {
        val NONE = AspectPrediction(SentimentLabel.NONE, confidence = 1f)
    }
}
