package io.github.ambatucodedev.betah.core.data.search

import io.github.ambatucodedev.betah.core.model.AspectCount
import io.github.ambatucodedev.betah.core.model.GeoPoint
import io.github.ambatucodedev.betah.core.model.RequestedAspect
import io.github.ambatucodedev.betah.core.model.TravelAdvice
import org.junit.Assert.assertEquals
import org.junit.Test

class ScoringTest {
    @Test
    fun smoothsAspectScore() {
        assertEquals(0.75f, Scoring.aspectScore(AspectCount(8, 2), RequestedAspect.WIFI), 1e-6f)
        assertEquals(0.5f, Scoring.aspectScore(null, RequestedAspect.WIFI), 1e-6f)
        // One positive review does not give a perfect score.
        assertEquals(2f / 3f, Scoring.aspectScore(AspectCount(1, 0), RequestedAspect.WIFI), 1e-6f)
    }

    @Test
    fun livelyIsOneMinusCrowdScore() {
        val crowd = AspectCount(positive = 2, negative = 6)

        assertEquals(0.7f, Scoring.aspectScore(crowd, RequestedAspect.LIVELY), 1e-6f)
        assertEquals(0.3f, Scoring.aspectScore(crowd, RequestedAspect.QUIET), 1e-6f)
    }

    @Test
    fun mvpFinalScore() {
        assertEquals(0.7f * 0.8f + 0.3f * 0.8f, Scoring.finalScore(0.8f, 0.2f), 1e-6f)
    }

    @Test
    fun travelAdviceFollowsTheTable() {
        assertEquals(TravelAdvice.WALK, TripRisk.advice(0.2f, 0.8, weatherKnown = true))
        assertEquals(TravelAdvice.MOTORBIKE, TripRisk.advice(0.2f, 1.5, weatherKnown = true))
        assertEquals(TravelAdvice.PUBLIC_TRANSPORT, TripRisk.advice(0.5f, 0.5, weatherKnown = true))
        assertEquals(TravelAdvice.POSTPONE, TripRisk.advice(0.8f, 5.0, weatherKnown = true))
        // Without weather, distance alone decides.
        assertEquals(TravelAdvice.WALK, TripRisk.advice(0.5f, 0.9, weatherKnown = false))
        assertEquals(TravelAdvice.MOTORBIKE, TripRisk.advice(0.5f, 2.0, weatherKnown = false))
    }

    @Test
    fun haversineMatchesKnownDistance() {
        // About 4.9 km between the Tebet and Rawamangun area centres.
        val km = haversineKm(GeoPoint(-6.2262, 106.8583), GeoPoint(-6.1937, 106.8885))

        assertEquals(4.9, km, 0.1)
    }
}
