package io.github.ambatucodedev.betah.core.model

interface AspectClassifier {
    /**
     * Predicts a label for every aspect of one sentence.
     *
     * @throws ModelUnavailableException when the model cannot be loaded.
     */
    suspend fun predict(text: String): Map<Aspect, AspectPrediction>
}

/** The most likely label and its probability. */
data class AspectPrediction(val label: SentimentLabel, val confidence: Float)
