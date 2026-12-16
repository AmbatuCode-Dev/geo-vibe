package io.github.ambatucodedev.betah.ui.search

import io.github.ambatucodedev.betah.core.model.PriceRange
import io.github.ambatucodedev.betah.core.model.RequestedAspect
import io.github.ambatucodedev.betah.core.testing.SampleData
import java.time.LocalDateTime
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SearchFormTest {

    @Test
    fun quietAddsQuietAspect() {
        assertEquals(setOf(RequestedAspect.QUIET), SearchForm(crowd = Crowd.QUIET).requestedAspects)
        assertEquals(emptySet<RequestedAspect>(), SearchForm(crowd = Crowd.ANY).requestedAspects)
        assertEquals(
            setOf(RequestedAspect.LIVELY),
            SearchForm(crowd = Crowd.LIVELY).requestedAspects
        )
    }

    @Test
    fun blankTextWithoutAspectsCannotSubmit() {
        assertFalse(SearchForm(text = "   ").canSubmit)
    }

    @Test
    fun textOrAspectCanSubmit() {
        assertTrue(SearchForm(text = "sepi").canSubmit)
        assertTrue(SearchForm(chipAspects = setOf(RequestedAspect.WIFI)).canSubmit)
        assertTrue(SearchForm(crowd = Crowd.QUIET).canSubmit)
    }

    @Test
    fun textOver200CannotSubmitAndIsKept() {
        val form = SearchForm(text = "a".repeat(201), chipAspects = setOf(RequestedAspect.WIFI))
        assertTrue(form.isTextTooLong)
        assertFalse(form.canSubmit)
        assertEquals(201, form.text.length)
    }

    @Test
    fun toQueryMapsEveryField() {
        val now = LocalDateTime.of(2026, 12, 9, 14, 0)
        val query = SearchForm(
            text = "sepi colokan",
            chipAspects = setOf(RequestedAspect.POWER_OUTLET),
            crowd = Crowd.QUIET,
            radiusKm = 1.5,
            price = PricePreset.FROM_25K_TO_50K
        ).toQuery(SampleData.tebet.center, now)

        assertEquals(SampleData.tebet.center, query.location)
        assertEquals(1.5, query.radiusKm, 0.0)
        assertEquals("sepi colokan", query.text)
        assertEquals(
            setOf(RequestedAspect.POWER_OUTLET, RequestedAspect.QUIET),
            query.requestedAspects
        )
        assertEquals(PriceRange(25_000, 50_000), query.priceRange)
        assertEquals(now, query.time)
    }

    @Test
    fun allPriceHasNoRange() {
        assertNull(PricePreset.ALL.range)
        assertEquals(PriceRange(100_000, Int.MAX_VALUE), PricePreset.ABOVE_100K.range)
    }

    @Test
    fun formSurvivesJson() {
        val form = SearchForm(
            text = "wifi kencang",
            chipAspects = setOf(RequestedAspect.WIFI, RequestedAspect.PRICE),
            crowd = Crowd.LIVELY,
            radiusKm = 3.5,
            areaId = "tebet",
            price = PricePreset.UNDER_25K,
            useGps = true
        )
        assertEquals(form, Json.decodeFromString<SearchForm>(Json.encodeToString(form)))
    }
}
