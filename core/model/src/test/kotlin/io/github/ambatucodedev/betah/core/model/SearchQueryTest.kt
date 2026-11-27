package io.github.ambatucodedev.betah.core.model

import java.time.LocalDateTime
import org.junit.Assert.assertEquals
import org.junit.Test

class SearchQueryTest {
    private fun query(text: String = "", aspects: Set<RequestedAspect> = emptySet()) = SearchQuery(
        location = GeoPoint(-6.2, 106.85),
        radiusKm = 2.0,
        text = text,
        requestedAspects = aspects,
        priceRange = null,
        time = LocalDateTime.of(2026, 1, 5, 10, 0)
    )

    @Test
    fun acceptsButtonsWithoutText() {
        val aspects = setOf(RequestedAspect.WIFI)

        assertEquals(aspects, query(aspects = aspects).requestedAspects)
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsQueryWithoutTextOrAspect() {
        query()
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsQuietAndLivelyTogether() {
        query(aspects = setOf(RequestedAspect.QUIET, RequestedAspect.LIVELY))
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsTextLongerThanLimit() {
        query(text = "a".repeat(SearchQuery.MAX_TEXT_LENGTH + 1))
    }
}
