package io.github.ambatucodedev.betah.core.data.search

import io.github.ambatucodedev.betah.core.data.TestBundles.query
import io.github.ambatucodedev.betah.core.model.Aspect
import io.github.ambatucodedev.betah.core.model.AspectPrediction
import io.github.ambatucodedev.betah.core.model.RequestedAspect
import io.github.ambatucodedev.betah.core.model.SentimentLabel
import io.github.ambatucodedev.betah.core.testing.FakeAspectClassifier
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class QueryAspectReaderTest {
    private fun predicted(vararg labels: Pair<Aspect, SentimentLabel>) =
        labels.associate { (aspect, label) -> aspect to AspectPrediction(label, 0.9f) }

    @Test
    fun negativeCrowdMeansLivelyButOtherNegativesAreNotWishes() {
        val aspects = QueryAspectReader.fromPredictions(
            predicted(
                Aspect.CROWD to SentimentLabel.NEGATIVE,
                Aspect.WIFI to SentimentLabel.NEGATIVE,
                Aspect.POWER_OUTLET to SentimentLabel.POSITIVE
            )
        )

        assertEquals(setOf(RequestedAspect.LIVELY, RequestedAspect.POWER_OUTLET), aspects)
    }

    @Test
    fun buttonsWinOverText() = runTest {
        val classifier = FakeAspectClassifier(predicted(Aspect.CROWD to SentimentLabel.POSITIVE))
        val reading = QueryAspectReader(classifier).read(
            query(text = "sepi", aspects = setOf(RequestedAspect.LIVELY))
        )

        assertEquals(AspectReading.Read(setOf(RequestedAspect.LIVELY), false), reading)
    }

    @Test
    fun buttonsOnlyDoNotCallTheClassifier() = runTest {
        val classifier = FakeAspectClassifier()

        QueryAspectReader(classifier).read(query(aspects = setOf(RequestedAspect.WIFI)))

        assertTrue(classifier.texts.isEmpty())
    }

    @Test
    fun reportsTooLongAndNothingRead() = runTest {
        val reader = QueryAspectReader(FakeAspectClassifier())
        val tooLong = List(33) { "a" }.joinToString(" ")

        assertEquals(AspectReading.TooLong, reader.read(query(text = tooLong)))
        assertEquals(AspectReading.NothingRead, reader.read(query(text = "tempat enak")))
    }

    @Test
    fun classifierFailureFallsBackToButtons() = runTest {
        val reader = QueryAspectReader(FakeAspectClassifier(unavailable = true))

        assertEquals(AspectReading.ClassifierUnavailable, reader.read(query(text = "sepi")))
        assertEquals(
            AspectReading.Read(setOf(RequestedAspect.WIFI), classifierFailed = true),
            reader.read(query(text = "sepi", aspects = setOf(RequestedAspect.WIFI)))
        )
    }
}
