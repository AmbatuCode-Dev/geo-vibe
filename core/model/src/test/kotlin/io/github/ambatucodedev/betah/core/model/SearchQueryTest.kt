package io.github.ambatucodedev.betah.core.model

import java.time.LocalDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SearchQueryTest {
    private fun query(
        text: String = "",
        aspects: Set<RequestedAspect> = emptySet(),
        radiusKm: Double = 2.0
    ) = SearchQuery(
        location = GeoPoint(-6.2, 106.85),
        radiusKm = radiusKm,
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

    @Test
    fun usesLiveWeatherOnlineByDefault() {
        val query = query(text = "wifi kenceng")

        assertEquals(WeatherSetting.Live, query.weather)
        assertFalse(query.offline)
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

    @Test(expected = IllegalArgumentException::class)
    fun rejectsRadiusAboveLimit() {
        query(text = "sepi", radiusKm = SearchQuery.MAX_RADIUS_KM + 0.1)
    }

    @Test
    fun priceRangesOverlapWhenTheyShareAnyValue() {
        val budget = PriceRange(20_000, 30_000)

        assertTrue(PriceRange(30_000, 50_000).overlaps(budget))
        assertTrue(PriceRange(10_000, 60_000).overlaps(budget))
        assertFalse(PriceRange(31_000, 50_000).overlaps(budget))
    }
}
