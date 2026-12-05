package io.github.ambatucodedev.betah.core.testing

import io.github.ambatucodedev.betah.core.model.Aspect
import io.github.ambatucodedev.betah.core.model.AspectPrediction
import io.github.ambatucodedev.betah.core.model.SentimentLabel
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FakeUserReviewsTest {
    @Test
    fun analyzesEachSentenceAndKeepsOneReviewPerPlace() = runTest {
        val classifier = FakeAspectClassifier(
            predictions = mapOf(Aspect.WIFI to AspectPrediction(SentimentLabel.POSITIVE, 0.9f))
        )
        val reviews = FakeUserReviews(classifier)

        val draft = reviews.analyze("p1", "Wifi kenceng. Colokan banyak!")
        reviews.save(draft)
        reviews.save(reviews.analyze("p1", "Rame banget."))

        assertEquals(listOf("Wifi kenceng.", "Colokan banyak!", "Rame banget."), classifier.texts)
        assertEquals("fake", draft.modelVersion)
        assertEquals("Rame banget.", reviews.get("p1")?.text)
    }

    @Test
    fun returnsSentencesWithoutPredictionsWhenModelIsUnavailable() = runTest {
        val reviews = FakeUserReviews(FakeAspectClassifier(unavailable = true))

        val draft = reviews.analyze("p1", "Sepi. Parkir susah.")

        assertNull(draft.modelVersion)
        assertEquals(2, draft.sentences.size)
        assertTrue(draft.sentences.all { it.predicted.isEmpty() })
    }

    @Test
    fun deletesReview() = runTest {
        val reviews = FakeUserReviews()
        reviews.save(reviews.analyze("p1", "Sepi."))

        reviews.delete("p1")

        assertNull(reviews.get("p1"))
    }
}
