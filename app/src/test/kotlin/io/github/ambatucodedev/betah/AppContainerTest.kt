package io.github.ambatucodedev.betah

import io.github.ambatucodedev.betah.core.model.GeoPoint
import io.github.ambatucodedev.betah.core.model.RequestedAspect
import io.github.ambatucodedev.betah.core.model.SearchQuery
import java.time.LocalDateTime
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertNotNull
import org.junit.Test

class AppContainerTest {
    @Test
    fun providesSearchPlaces() = runTest {
        val query = SearchQuery(
            location = GeoPoint(-6.2, 106.85),
            radiusKm = 2.0,
            text = "",
            requestedAspects = setOf(RequestedAspect.WIFI),
            priceRange = null,
            time = LocalDateTime.of(2026, 1, 5, 10, 0)
        )

        assertNotNull(AppContainer().searchPlaces(query))
    }
}
