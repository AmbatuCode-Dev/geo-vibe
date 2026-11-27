package io.github.ambatucodedev.betah.core.testing

import io.github.ambatucodedev.betah.core.model.Aspect
import io.github.ambatucodedev.betah.core.model.AspectClassifier
import io.github.ambatucodedev.betah.core.model.AspectPrediction

class FakeAspectClassifier(var predictions: Map<Aspect, AspectPrediction> = emptyMap()) :
    AspectClassifier {
    val texts = mutableListOf<String>()

    override suspend fun predict(text: String): Map<Aspect, AspectPrediction> {
        texts += text
        return predictions
    }
}
