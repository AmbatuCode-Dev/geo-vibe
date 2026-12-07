package io.github.ambatucodedev.betah.core.model

interface AspectClassifier {
    /** Identifies the model, for example `aspect-cnn-2026-12-01`. Stored with every prediction. */
    val modelVersion: String

    /**
     * Predicts a label for every aspect of one sentence. The map always holds all five aspects.
     *
     * The confidence threshold is applied here, because it is set by the ML team from validation
     * data and stored with the model: an aspect whose best label is below the threshold is
     * returned as [SentimentLabel.NONE].
     *
     * Callers that need the token limit check it with [Tokenizer] before calling.
     *
     * @throws ModelUnavailableException when the model cannot be loaded.
     */
    suspend fun predict(text: String): Map<Aspect, AspectPrediction>
}

/**
 * The label after the threshold, and the model's probability for the most likely label before the
 * threshold, in `0..1`.
 */
data class AspectPrediction(val label: SentimentLabel, val confidence: Float) {
    init {
        require(confidence in 0f..1f) { "confidence must be in 0..1" }
    }
}
