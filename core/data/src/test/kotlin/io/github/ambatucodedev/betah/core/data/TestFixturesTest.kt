package io.github.ambatucodedev.betah.core.data

import io.github.ambatucodedev.betah.core.model.AspectClassifier
import io.github.ambatucodedev.betah.core.model.RiskPredictor
import io.github.ambatucodedev.betah.core.model.TripInput
import io.github.ambatucodedev.betah.core.testing.FakeAspectClassifier
import io.github.ambatucodedev.betah.core.testing.FakeRiskPredictor
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TestFixturesTest {
    @Test
    fun fakesStandInForModelBackedContracts() = runTest {
        val classifier: AspectClassifier = FakeAspectClassifier()
        val riskPredictor: RiskPredictor = FakeRiskPredictor(risk = 0.5f)

        assertTrue(classifier.predict("sepi, banyak colokan").isEmpty())
        assertEquals(0.5f, riskPredictor.predict(TripInput()), 0f)
    }
}
