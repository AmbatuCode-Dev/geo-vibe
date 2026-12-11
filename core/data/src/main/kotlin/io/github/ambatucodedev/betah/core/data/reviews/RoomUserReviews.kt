package io.github.ambatucodedev.betah.core.data.reviews

import io.github.ambatucodedev.betah.core.data.local.ReviewAspectEntity
import io.github.ambatucodedev.betah.core.data.local.ReviewEntity
import io.github.ambatucodedev.betah.core.data.local.ReviewSentenceEntity
import io.github.ambatucodedev.betah.core.data.local.UserReviewDao
import io.github.ambatucodedev.betah.core.model.Aspect
import io.github.ambatucodedev.betah.core.model.AspectClassifier
import io.github.ambatucodedev.betah.core.model.AspectPrediction
import io.github.ambatucodedev.betah.core.model.ReviewDraft
import io.github.ambatucodedev.betah.core.model.ReviewSentence
import io.github.ambatucodedev.betah.core.model.SentenceSplitter
import io.github.ambatucodedev.betah.core.model.SentimentLabel
import io.github.ambatucodedev.betah.core.model.UserReview
import io.github.ambatucodedev.betah.core.model.UserReviews
import java.time.Instant
import kotlinx.coroutines.CancellationException

/**
 * The user's reviews in Room (PRD P1-5): split into sentences, predicted per sentence, corrected
 * by the user, and stored only on the device. They never change the bundled scores.
 */
class RoomUserReviews(
    private val dao: UserReviewDao,
    private val classifier: AspectClassifier,
    private val clock: () -> Instant = Instant::now
) : UserReviews {
    override suspend fun analyze(placeId: String, text: String): ReviewDraft {
        // Checked before the classifier runs; ReviewDraft repeats the same rule.
        require(text.isNotBlank()) { "text must not be blank" }
        require(text.length <= ReviewDraft.MAX_TEXT_LENGTH) {
            "text is longer than ${ReviewDraft.MAX_TEXT_LENGTH} characters"
        }
        val sentences = SentenceSplitter.split(text)
        val predictions = try {
            sentences.map { classifier.predict(it) }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // The user labels the aspects manually when the model cannot be loaded.
            null
        }
        return ReviewDraft(
            placeId = placeId,
            text = text,
            sentences = sentences.mapIndexed { i, sentence ->
                ReviewSentence(sentence, predictions?.get(i).orEmpty())
            },
            modelVersion = predictions?.let { classifier.modelVersion }
        )
    }

    override suspend fun get(placeId: String): UserReview? {
        val review = dao.review(placeId) ?: return null
        return ReviewRows.toUserReview(review, dao.sentences(review.id), dao.aspects(review.id))
    }

    override suspend fun save(draft: ReviewDraft): UserReview {
        val rows = ReviewRows.of(draft, clock())
        dao.replace(rows.review, rows.sentences, rows.aspects)
        return requireNotNull(get(draft.placeId)) { "review of ${draft.placeId} was not saved" }
    }

    override suspend fun delete(placeId: String) = dao.delete(placeId)
}

/** Maps a review to and from its table rows. */
internal data class ReviewRows(
    val review: ReviewEntity,
    val sentences: List<ReviewSentenceEntity>,
    val aspects: List<ReviewAspectEntity>
) {
    companion object {
        private val aspectsByKey = Aspect.entries.associateBy { it.key }
        private val labelsByKey = SentimentLabel.entries.associateBy { it.key }

        /** Row ids are 0 until the DAO inserts the review. */
        fun of(draft: ReviewDraft, savedAt: Instant): ReviewRows = ReviewRows(
            review = ReviewEntity(
                placeId = draft.placeId,
                text = draft.text,
                createdAt = savedAt.toEpochMilli()
            ),
            sentences = draft.sentences.mapIndexed { i, sentence ->
                ReviewSentenceEntity(reviewId = 0, sentenceId = i, text = sentence.text)
            },
            aspects = draft.sentences.flatMapIndexed { i, sentence ->
                (sentence.predicted.keys + sentence.corrected.keys).map { aspect ->
                    val prediction = sentence.predicted[aspect]
                    ReviewAspectEntity(
                        reviewId = 0,
                        sentenceId = i,
                        aspect = aspect.key,
                        label = prediction?.label?.key,
                        correctedLabel = sentence.corrected[aspect]?.key,
                        confidence = prediction?.confidence,
                        modelVersion = prediction?.let { draft.modelVersion }
                    )
                }
            }
        )

        fun toUserReview(
            review: ReviewEntity,
            sentences: List<ReviewSentenceEntity>,
            aspects: List<ReviewAspectEntity>
        ): UserReview {
            val bySentence = aspects.groupBy { it.sentenceId }
            return UserReview(
                placeId = review.placeId,
                text = review.text,
                sentences = sentences.sortedBy { it.sentenceId }.map { row ->
                    toSentence(row, bySentence[row.sentenceId].orEmpty())
                },
                modelVersion = aspects.firstNotNullOfOrNull { it.modelVersion },
                savedAt = Instant.ofEpochMilli(review.createdAt)
            )
        }

        private fun toSentence(
            row: ReviewSentenceEntity,
            aspects: List<ReviewAspectEntity>
        ): ReviewSentence {
            val predicted = mutableMapOf<Aspect, AspectPrediction>()
            val corrected = mutableMapOf<Aspect, SentimentLabel>()
            for (aspectRow in aspects) {
                val aspect = aspectsByKey[aspectRow.aspect] ?: continue
                val label = aspectRow.label?.let(labelsByKey::get)
                if (label != null) {
                    predicted[aspect] = AspectPrediction(label, aspectRow.confidence ?: 0f)
                }
                aspectRow.correctedLabel?.let(labelsByKey::get)?.let { corrected[aspect] = it }
            }
            return ReviewSentence(row.text, predicted, corrected)
        }
    }
}
