package io.github.ambatucodedev.betah.core.testing

import io.github.ambatucodedev.betah.core.model.GeoPoint
import io.github.ambatucodedev.betah.core.model.RequestedAspect
import io.github.ambatucodedev.betah.core.model.SearchOutcome
import io.github.ambatucodedev.betah.core.model.SearchQuery
import java.time.LocalDateTime
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Test

class FakeSearchPlacesTest {
    @Test
    fun returnsConfiguredOutcomeAndRecordsQuery() = runTest {
        val outcome = SearchOutcome.Results(places = emptyList())
        val query = SearchQuery(
            location = GeoPoint(-6.2, 106.85),
            radiusKm = 2.0,
            text = "",
            requestedAspects = setOf(RequestedAspect.WIFI),
            priceRange = null,
            time = LocalDateTime.of(2026, 1, 5, 10, 0)
        )
        val searchPlaces = FakeSearchPlaces(outcome)

        assertSame(outcome, searchPlaces(query))
        assertEquals(listOf(query), searchPlaces.queries)
    }
}
