package io.github.ambatucodedev.betah.core.data.reviews

import io.github.ambatucodedev.betah.core.data.local.ReviewAspectEntity
import io.github.ambatucodedev.betah.core.data.local.ReviewEntity
import io.github.ambatucodedev.betah.core.data.local.ReviewSentenceEntity
import io.github.ambatucodedev.betah.core.data.local.UserReviewDao
import io.github.ambatucodedev.betah.core.model.Aspect
import io.github.ambatucodedev.betah.core.model.AspectPrediction
import io.github.ambatucodedev.betah.core.model.SentimentLabel
import io.github.ambatucodedev.betah.core.testing.FakeAspectClassifier
import java.time.Instant
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RoomUserReviewsTest {
    private val dao = MemoryUserReviewDao()
    private val classifier = FakeAspectClassifier(
        predictions = mapOf(Aspect.WIFI to AspectPrediction(SentimentLabel.POSITIVE, 0.9f))
    )
    private val savedAt = Instant.parse("2026-12-04T03:00:00Z")
    private val reviews = RoomUserReviews(dao, classifier, clock = { savedAt })

    @Test
    fun analyzePredictsEverySentence() = runTest {
        val draft = reviews.analyze("p1", "Wifi kencang. Colokan sedikit")

        assertEquals(listOf("Wifi kencang.", "Colokan sedikit"), classifier.texts)
        assertEquals("fake", draft.modelVersion)
        assertEquals(2, draft.sentences.size)
        assertEquals(SentimentLabel.POSITIVE, draft.sentences[0].label(Aspect.WIFI))
    }

    @Test
    fun analyzeWithoutTheModelLeavesLabellingToTheUser() = runTest {
        classifier.unavailable = true

        val draft = reviews.analyze("p1", "Wifi kencang. Colokan sedikit")

        assertNull(draft.modelVersion)
        assertTrue(draft.sentences.all { it.predicted.isEmpty() })
    }

    @Test(expected = IllegalArgumentException::class)
    fun analyzeRejectsTextThatIsTooLong() = runTest {
        reviews.analyze("p1", "a".repeat(1001))
    }

    @Test
    fun savedReviewKeepsPredictionsAndCorrectionsApart() = runTest {
        val draft = reviews.analyze("p1", "Wifi kencang. Colokan sedikit")
        val corrected = draft.copy(
            sentences = listOf(
                draft.sentences[0].withCorrection(Aspect.WIFI, SentimentLabel.NEGATIVE),
                draft.sentences[1].withCorrection(Aspect.POWER_OUTLET, SentimentLabel.NEGATIVE)
            )
        )

        val saved = reviews.save(corrected)

        assertEquals(corrected.sentences, saved.sentences)
        assertEquals("fake", saved.modelVersion)
        assertEquals(savedAt, saved.savedAt)
        assertEquals(saved, reviews.get("p1"))
        val wifi = dao.aspects.single { it.sentenceId == 0 && it.aspect == "wifi" }
        assertEquals("pos", wifi.label)
        assertEquals("neg", wifi.correctedLabel)
    }

    @Test
    fun manualLabelsSaveWithoutModelVersion() = runTest {
        classifier.unavailable = true
        val draft = reviews.analyze("p1", "Ramai sekali")
        val labelled = draft.copy(
            sentences = listOf(
                draft.sentences[0].withCorrection(Aspect.CROWD, SentimentLabel.NEGATIVE)
            )
        )

        val saved = reviews.save(labelled)

        assertNull(saved.modelVersion)
        assertEquals(SentimentLabel.NEGATIVE, saved.sentences[0].label(Aspect.CROWD))
        assertFalse(saved.sentences[0].predicted.containsKey(Aspect.CROWD))
    }

    @Test
    fun savingAgainReplacesTheEarlierReview() = runTest {
        reviews.save(reviews.analyze("p1", "Wifi kencang. Colokan sedikit"))
        reviews.save(reviews.analyze("p1", "Sepi"))

        assertEquals("Sepi", reviews.get("p1")?.text)
        assertEquals(1, dao.reviews.size)
        assertEquals(1, dao.sentences.size)
    }

    @Test
    fun deleteRemovesTheReviewAndItsRows() = runTest {
        reviews.save(reviews.analyze("p1", "Wifi kencang"))
        reviews.save(reviews.analyze("p2", "Sepi"))

        reviews.delete("p1")
        reviews.delete("missing")

        assertNull(reviews.get("p1"))
        assertEquals("Sepi", reviews.get("p2")?.text)
        assertTrue(dao.aspects.none { it.reviewId == 1L })
    }

    @Test
    fun unknownKeysInStoredRowsAreSkipped() {
        val review = ReviewEntity(id = 1, placeId = "p1", text = "x", createdAt = 0)
        val sentence = ReviewSentenceEntity(1, 0, "x")
        val rows = listOf(
            ReviewAspectEntity(1, 0, "musholla", "pos", null, 0.5f, "m"),
            ReviewAspectEntity(1, 0, "wifi", "maybe", "pos", null, null)
        )

        val restored = ReviewRows.toUserReview(review, listOf(sentence), rows)

        assertEquals(emptyMap<Aspect, AspectPrediction>(), restored.sentences[0].predicted)
        assertEquals(mapOf(Aspect.WIFI to SentimentLabel.POSITIVE), restored.sentences[0].corrected)
    }

    /** The DAO's transactions run as written; only the generated queries are replaced. */
    private class MemoryUserReviewDao : UserReviewDao() {
        val reviews = mutableListOf<ReviewEntity>()
        val sentences = mutableListOf<ReviewSentenceEntity>()
        val aspects = mutableListOf<ReviewAspectEntity>()
        private var nextId = 1L

        override suspend fun review(placeId: String) = reviews.find { it.placeId == placeId }

        override suspend fun sentences(reviewId: Long) =
            sentences.filter { it.reviewId == reviewId }.sortedBy { it.sentenceId }

        override suspend fun aspects(reviewId: Long) = aspects.filter { it.reviewId == reviewId }

        override suspend fun insertReview(review: ReviewEntity): Long {
            val id = nextId++
            reviews += review.copy(id = id)
            return id
        }

        override suspend fun insertSentences(sentences: List<ReviewSentenceEntity>) {
            this.sentences += sentences
        }

        override suspend fun insertAspects(aspects: List<ReviewAspectEntity>) {
            this.aspects += aspects
        }

        override suspend fun deleteAspects(reviewId: Long) {
            aspects.removeAll { it.reviewId == reviewId }
        }

        override suspend fun deleteSentences(reviewId: Long) {
            sentences.removeAll { it.reviewId == reviewId }
        }

        override suspend fun deleteReview(reviewId: Long) {
            reviews.removeAll { it.id == reviewId }
        }
    }
}
