package io.github.ambatucodedev.betah.core.model

import java.time.Instant

/**
 * The user's own reviews (PRD P1-5): one per place, stored only on the device, and never part of
 * the bundled scores.
 */
interface UserReviews {
    /**
     * Splits [text] into sentences with [SentenceSplitter] and predicts each one.
     *
     * Never throws for model failures: when the classifier cannot be loaded, every sentence comes
     * back without predictions and [ReviewDraft.modelVersion] is `null`, so the user labels the
     * aspects manually.
     *
     * @throws IllegalArgumentException when [text] is blank or longer than
     *   [ReviewDraft.MAX_TEXT_LENGTH].
     */
    suspend fun analyze(placeId: String, text: String): ReviewDraft

    /** Returns the user's review of [placeId], or `null` when there is none. */
    suspend fun get(placeId: String): UserReview?

    /** Saves [draft], replacing the user's earlier review of the same place. */
    suspend fun save(draft: ReviewDraft): UserReview

    /** Deletes the review and its corrections. Does nothing when there is no review. */
    suspend fun delete(placeId: String)
}

/** A review the user is writing or editing, ready to be corrected and saved. */
data class ReviewDraft(
    val placeId: String,
    val text: String,
    val sentences: List<ReviewSentence>,
    /** The classifier that made the predictions, or `null` when it could not be loaded. */
    val modelVersion: String?
) {
    init {
        require(text.isNotBlank()) { "text must not be blank" }
        require(text.length <= MAX_TEXT_LENGTH) {
            "text is longer than $MAX_TEXT_LENGTH characters"
        }
    }

    companion object {
        const val MAX_TEXT_LENGTH = 1000
    }
}

/**
 * One sentence of a review. [predicted] is what the model said and never changes; [corrected]
 * holds only the aspects the user set, including aspects the model missed.
 */
data class ReviewSentence(
    val text: String,
    val predicted: Map<Aspect, AspectPrediction>,
    val corrected: Map<Aspect, SentimentLabel> = emptyMap()
) {
    /** The label shown and stored as final: the correction if there is one, else the prediction. */
    fun label(aspect: Aspect): SentimentLabel =
        corrected[aspect] ?: predicted[aspect]?.label ?: SentimentLabel.NONE

    /** The user changed the label of [aspect] away from the prediction. */
    fun isCorrected(aspect: Aspect): Boolean = aspect in corrected &&
        corrected[aspect] != (predicted[aspect]?.label ?: SentimentLabel.NONE)

    fun withCorrection(aspect: Aspect, label: SentimentLabel): ReviewSentence =
        copy(corrected = corrected + (aspect to label))
}

data class UserReview(
    val placeId: String,
    val text: String,
    val sentences: List<ReviewSentence>,
    val modelVersion: String?,
    val savedAt: Instant
)
