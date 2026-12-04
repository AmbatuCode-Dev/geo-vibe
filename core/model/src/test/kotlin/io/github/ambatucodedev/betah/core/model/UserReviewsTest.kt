package io.github.ambatucodedev.betah.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UserReviewsTest {
    private val sentence = ReviewSentence(
        text = "Rame banget",
        predicted = mapOf(Aspect.CROWD to AspectPrediction(SentimentLabel.NEGATIVE, 0.8f))
    )

    @Test
    fun correctionWinsOverPrediction() {
        val corrected = sentence.withCorrection(Aspect.CROWD, SentimentLabel.POSITIVE)

        assertEquals(SentimentLabel.POSITIVE, corrected.label(Aspect.CROWD))
        assertTrue(corrected.isCorrected(Aspect.CROWD))
        assertEquals(SentimentLabel.NEGATIVE, corrected.predicted.getValue(Aspect.CROWD).label)
    }

    @Test
    fun correctionCanAddAnAspectTheModelMissed() {
        val corrected = sentence.withCorrection(Aspect.PARKING, SentimentLabel.NEGATIVE)

        assertEquals(SentimentLabel.NEGATIVE, corrected.label(Aspect.PARKING))
        assertTrue(corrected.isCorrected(Aspect.PARKING))
    }

    @Test
    fun correctionToTheSameLabelIsNotACorrection() {
        val corrected = sentence.withCorrection(Aspect.CROWD, SentimentLabel.NEGATIVE)

        assertFalse(corrected.isCorrected(Aspect.CROWD))
        assertEquals(SentimentLabel.NONE, corrected.label(Aspect.WIFI))
    }

    @Test(expected = IllegalArgumentException::class)
    fun draftRejectsBlankText() {
        ReviewDraft(placeId = "p1", text = " ", sentences = emptyList(), modelVersion = null)
    }
}
