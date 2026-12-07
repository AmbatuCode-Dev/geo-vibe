package io.github.ambatucodedev.betah.core.data.search

import io.github.ambatucodedev.betah.core.data.bundle.Catalog
import io.github.ambatucodedev.betah.core.data.bundle.CatalogPlace
import io.github.ambatucodedev.betah.core.model.PlaceResult
import io.github.ambatucodedev.betah.core.model.RequestedAspect
import io.github.ambatucodedev.betah.core.model.SearchQuery
import io.github.ambatucodedev.betah.core.model.Weather

/**
 * Builds the [PlaceResult] of one place for one search; shared by search and detail.
 *
 * @param hybrid Adds TF-IDF similarity to the score and picks the quote by cosine (PRD P1-1).
 *   When TF-IDF is cut from the release, `false` keeps the MVP formula (PRD 15).
 */
internal class PlaceResults(private val tripRisk: TripRisk, private val hybrid: Boolean) {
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
        // Without text the similarity is 0 for every place (PRD 11).
        val bestMatch = if (scored && hybrid && query.text.isNotBlank()) {
            catalog.tfIdf.bestMatch(query.text, Quotes.matching(place, searched))
        } else {
            null
        }
        val similarity = bestMatch?.second?.toFloat() ?: 0f
        val score = aspectScore?.let {
            if (hybrid) Scoring.finalScore(it, similarity, risk) else Scoring.finalScore(it, risk)
        }
        return PlaceResult(
            id = place.id,
            name = place.name,
            location = place.location,
            distanceKm = distanceKm,
            score = score,
            isWeakMatch = aspectScore != null && aspectScore < Scoring.WEAK_MATCH_THRESHOLD,
            aspects = place.aspectCounts,
            quote = when {
                !scored -> null
                bestMatch != null -> bestMatch.first.text
                else -> Quotes.forSearch(place, searched)
            },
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
