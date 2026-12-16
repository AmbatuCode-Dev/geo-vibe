package io.github.ambatucodedev.betah

import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.ambatucodedev.betah.core.ml.LiteRtAspectClassifier
import io.github.ambatucodedev.betah.core.ml.LiteRtRiskPredictor
import io.github.ambatucodedev.betah.core.model.RequestedAspect
import io.github.ambatucodedev.betah.core.model.SearchNotice
import io.github.ambatucodedev.betah.core.model.SearchOutcome
import io.github.ambatucodedev.betah.core.model.SearchQuery
import java.time.LocalDateTime
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class BetahLiteRtIntegrationAndroidTest {
    @Test
    fun appContainerSearchesBundledPlacesWithLiteRtClassifier() = runTest {
        val app = ApplicationProvider.getApplicationContext<BetahApplication>()
        val container = app.container
        assertTrue(container.aspectClassifier is LiteRtAspectClassifier)
        assertTrue(container.riskPredictor is LiteRtRiskPredictor)

        val tebet = container.areaSource.areas().first { it.id == "tebet" }
        val query = SearchQuery(
            location = tebet.center,
            radiusKm = 2.0,
            text = "sepi, banyak colokan",
            requestedAspects = emptySet(),
            priceRange = null,
            time = LocalDateTime.of(2026, 12, 9, 10, 0)
        )

        val outcome = container.searchPlaces(query) as SearchOutcome.Results
        assertEquals(
            setOf(RequestedAspect.QUIET, RequestedAspect.POWER_OUTLET),
            outcome.searchedAspects
        )
        assertFalse(SearchNotice.CLASSIFIER_UNAVAILABLE in outcome.notices)
        assertTrue(outcome.places.isNotEmpty())
        assertNotEquals("unavailable", container.aspectClassifier.modelVersion)
        assertNotNull(container.getPlaceDetail(outcome.places.first().id, query))
    }
}
