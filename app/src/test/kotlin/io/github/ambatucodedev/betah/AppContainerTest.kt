package io.github.ambatucodedev.betah

import io.github.ambatucodedev.betah.core.model.RequestedAspect
import io.github.ambatucodedev.betah.core.model.SearchOutcome
import io.github.ambatucodedev.betah.core.model.SearchQuery
import java.io.File
import java.time.LocalDateTime
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AppContainerTest {
    private val container = AppContainer({
        File("../core/data/src/main/assets/bundle/bundle.json").readText()
    })

    @Test
    fun searchesTheShippedSampleData() = runTest {
        val tebet = container.areaSource.areas().first { it.id == "tebet" }
        val query = SearchQuery(
            location = tebet.center,
            radiusKm = 2.0,
            text = "sepi, banyak colokan",
            requestedAspects = emptySet(),
            priceRange = null,
            time = LocalDateTime.of(2026, 12, 7, 10, 0)
        )

        val outcome = container.searchPlaces(query) as SearchOutcome.Results

        assertEquals(
            setOf(RequestedAspect.QUIET, RequestedAspect.POWER_OUTLET),
            outcome.searchedAspects
        )
        assertTrue(outcome.places.all { it.isSample })
        assertNotNull(container.getPlaceDetail(outcome.places.first().id, query))
    }
}
