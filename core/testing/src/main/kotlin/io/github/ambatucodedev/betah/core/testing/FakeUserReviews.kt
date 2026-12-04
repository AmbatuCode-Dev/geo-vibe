package io.github.ambatucodedev.betah.core.testing

import io.github.ambatucodedev.betah.core.model.AspectClassifier
import io.github.ambatucodedev.betah.core.model.ModelUnavailableException
import io.github.ambatucodedev.betah.core.model.ReviewDraft
import io.github.ambatucodedev.betah.core.model.ReviewSentence
import io.github.ambatucodedev.betah.core.model.SentenceSplitter
import io.github.ambatucodedev.betah.core.model.UserReview
import io.github.ambatucodedev.betah.core.model.UserReviews
import java.time.Instant

/** Keeps reviews in memory and predicts with [classifier]. */
class FakeUserReviews(
    private val classifier: AspectClassifier = FakeAspectClassifier(),
    private val clock: () -> Instant = { Instant.parse("2026-12-07T03:00:00Z") }
) : UserReviews {
    val reviews = mutableMapOf<String, UserReview>()

    override suspend fun analyze(placeId: String, text: String): ReviewDraft {
        val parts = SentenceSplitter.split(text)
        return try {
            ReviewDraft(
                placeId = placeId,
                text = text,
                sentences = parts.map { ReviewSentence(it, classifier.predict(it)) },
                modelVersion = classifier.modelVersion
            )
        } catch (_: ModelUnavailableException) {
            ReviewDraft(placeId, text, parts.map { ReviewSentence(it, emptyMap()) }, null)
        }
    }

    override suspend fun get(placeId: String): UserReview? = reviews[placeId]

    override suspend fun save(draft: ReviewDraft): UserReview {
        val review = UserReview(
            placeId = draft.placeId,
            text = draft.text,
            sentences = draft.sentences,
            modelVersion = draft.modelVersion,
            savedAt = clock()
        )
        reviews[draft.placeId] = review
        return review
    }

    override suspend fun delete(placeId: String) {
        reviews -= placeId
    }
}
