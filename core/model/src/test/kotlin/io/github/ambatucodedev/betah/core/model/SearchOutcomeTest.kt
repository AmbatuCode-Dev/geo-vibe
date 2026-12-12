package io.github.ambatucodedev.betah.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SearchOutcomeTest {
    private fun place(aspects: Map<Aspect, AspectCount> = emptyMap()) = PlaceResult(
        id = "p1",
        name = "Tempat",
        location = GeoPoint(-6.2, 106.85),
        distanceKm = 0.5,
        score = 0.7f,
        isWeakMatch = false,
        aspects = aspects,
        quote = null,
        priceRange = null,
        priceCheckedAt = null,
        openState = OpenState.UNKNOWN,
        isSample = true,
        risk = 0.2f,
        travelAdvice = TravelAdvice.WALK
    )

    @Test(expected = IllegalArgumentException::class)
    fun resultsRejectNoPlaces() {
        SearchOutcome.Results(emptyList(), setOf(RequestedAspect.WIFI))
    }

    @Test(expected = IllegalArgumentException::class)
    fun resultsRejectMoreThanThreePlaces() {
        SearchOutcome.Results(List(4) { place() }, setOf(RequestedAspect.WIFI))
    }

    @Test
    fun livelyEvidenceCountsNegativeCrowdReviews() {
        val place = place(mapOf(Aspect.CROWD to AspectCount(positive = 2, negative = 6)))

        assertEquals(Evidence(matching = 6, total = 8), place.evidence(RequestedAspect.LIVELY))
        assertEquals(Evidence(matching = 2, total = 8), place.evidence(RequestedAspect.QUIET))
    }

    @Test
    fun evidenceIsMissingForAspectWithoutReviews() {
        assertNull(place().evidence(RequestedAspect.WIFI))
    }

    @Test
    fun littleDataOnlyWithoutReviews() {
        assertTrue(Evidence(matching = 0, total = 0).hasLittleData)
        assertFalse(Evidence(matching = 1, total = 1).hasLittleData)
    }
}
