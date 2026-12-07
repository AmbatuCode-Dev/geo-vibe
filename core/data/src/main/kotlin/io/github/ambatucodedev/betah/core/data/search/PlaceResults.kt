package io.github.ambatucodedev.betah.core.data.search

import io.github.ambatucodedev.betah.core.data.bundle.Catalog
import io.github.ambatucodedev.betah.core.data.bundle.CatalogPlace
import io.github.ambatucodedev.betah.core.model.PlaceResult
import io.github.ambatucodedev.betah.core.model.RequestedAspect
import io.github.ambatucodedev.betah.core.model.SearchQuery
import io.github.ambatucodedev.betah.core.model.Weather

/** Builds the [PlaceResult] of one place for one search; shared by search and detail. */
internal class PlaceResults(private val tripRisk: TripRisk) {
    suspend fun build(
        catalog: Catalog,
        place: CatalogPlace,
        query: SearchQuery,
        searched: Set<RequestedAspect>,
        weather: Weather?
    ): PlaceResult {
        val distanceKm = haversineKm(query.location, place.location)
        val today = query.time.toLocalDate()
        val isHoliday = today in catalog.holidays
        val isYesterdayHoliday = today.minusDays(1) in catalog.holidays
        val risk = tripRisk.risk(distanceKm, weather, query.time.hour, isHoliday)
        val scored = place.hasReviews && searched.isNotEmpty()
        val aspectScore = if (scored) Scoring.aspectScore(place, searched) else null
        return PlaceResult(
            id = place.id,
            name = place.name,
            location = place.location,
            distanceKm = distanceKm,
            score = aspectScore?.let { Scoring.finalScore(it, risk) },
            isWeakMatch = aspectScore != null && aspectScore < Scoring.WEAK_MATCH_THRESHOLD,
            aspects = place.aspectCounts,
            quote = if (scored) Quotes.forSearch(place, searched) else null,
            priceRange = place.priceRange,
            priceCheckedAt = place.priceCheckedAt,
            openState = OpeningHours.stateAt(
                place.openingHours,
                query.time,
                isHoliday,
                isYesterdayHoliday
            ),
            isSample = place.isSample,
            risk = risk,
            travelAdvice = TripRisk.advice(risk, distanceKm, weatherKnown = weather != null)
        )
    }
}
