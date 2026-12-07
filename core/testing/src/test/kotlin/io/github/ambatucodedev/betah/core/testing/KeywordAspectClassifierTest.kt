package io.github.ambatucodedev.betah.core.testing

import io.github.ambatucodedev.betah.core.model.Aspect
import io.github.ambatucodedev.betah.core.model.SentimentLabel
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class KeywordAspectClassifierTest {
    private val classifier = KeywordAspectClassifier()

    private suspend fun labels(text: String) = classifier.predict(text).filterValues {
        it.label != SentimentLabel.NONE
    }.mapValues { it.value.label }

    @Test
    fun readsTwoAspects() = runTest {
        assertEquals(
            mapOf(
                Aspect.CROWD to SentimentLabel.POSITIVE,
                Aspect.POWER_OUTLET to SentimentLabel.POSITIVE
            ),
            labels("sepi, banyak colokan")
        )
    }

    @Test
    fun handlesNegationAndSlang() = runTest {
        assertEquals(
            mapOf(Aspect.POWER_OUTLET to SentimentLabel.NEGATIVE),
            labels("nggak banyak colokan")
        )
        assertEquals(mapOf(Aspect.CROWD to SentimentLabel.NEGATIVE), labels("rame bgt"))
        assertEquals(mapOf(Aspect.WIFI to SentimentLabel.POSITIVE), labels("wifi gak lemot"))
    }

    @Test
    fun parkingPriceIsAboutParking() = runTest {
        assertEquals(mapOf(Aspect.PARKING to SentimentLabel.NEGATIVE), labels("parkir mahal"))
    }

    @Test
    fun alwaysReturnsAllAspects() = runTest {
        assertEquals(Aspect.entries.toSet(), classifier.predict("halo").keys)
    }
}
