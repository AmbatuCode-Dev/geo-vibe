package io.github.ambatucodedev.betah.core.data

import io.github.ambatucodedev.betah.core.model.Aspect
import io.github.ambatucodedev.betah.core.model.AspectClassifier
import io.github.ambatucodedev.betah.core.model.GeoPoint
import io.github.ambatucodedev.betah.core.model.RiskPredictor
import io.github.ambatucodedev.betah.core.model.SentimentLabel
import io.github.ambatucodedev.betah.core.model.TripInput
import io.github.ambatucodedev.betah.core.model.WeatherSource
import io.github.ambatucodedev.betah.core.testing.FakeAspectClassifier
import io.github.ambatucodedev.betah.core.testing.FakeRiskPredictor
import io.github.ambatucodedev.betah.core.testing.FakeWeatherSource
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TestFixturesTest {
    @Test
    fun fakesStandInForBackendDependencies() = runTest {
        val classifier: AspectClassifier = FakeAspectClassifier()
        val riskPredictor: RiskPredictor = FakeRiskPredictor(risk = 0.5f)
        val weatherSource: WeatherSource = FakeWeatherSource()
        val trip = TripInput(
            distanceKm = 1.2,
            hour = 10,
            isHoliday = false,
            rainMmPerHour = 0.0,
            temperatureC = 30.0
        )

        val predictions = classifier.predict("sepi, banyak colokan")

        assertEquals(Aspect.entries.toSet(), predictions.keys)
        assertTrue(predictions.values.all { it.label == SentimentLabel.NONE })
        assertEquals(0.5f, riskPredictor.predict(trip), 0f)
        assertNull(weatherSource.current(GeoPoint(-6.2, 106.85)))
    }
}
