package io.github.ambatucodedev.betah.core.model

interface AspectClassifier {
    suspend fun predict(text: String): Map<Aspect, AspectPrediction>
}

/** Fields and failure cases are not decided yet. */
class AspectPrediction
