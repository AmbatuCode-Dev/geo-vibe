package io.github.ambatucodedev.betah.core.data.search

import io.github.ambatucodedev.betah.core.data.bundle.CatalogPlace
import io.github.ambatucodedev.betah.core.data.bundle.CatalogRepository
import io.github.ambatucodedev.betah.core.model.AspectClassifier
import io.github.ambatucodedev.betah.core.model.DataUnavailableException
import io.github.ambatucodedev.betah.core.model.PlaceResult
import io.github.ambatucodedev.betah.core.model.RiskPredictor
import io.github.ambatucodedev.betah.core.model.SearchNotice
import io.github.ambatucodedev.betah.core.model.SearchOutcome
import io.github.ambatucodedev.betah.core.model.SearchPlaces
import io.github.ambatucodedev.betah.core.model.SearchQuery
import io.github.ambatucodedev.betah.core.model.WeatherSource
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Searches the bundled places (PRD 11): filter by radius and price, read the aspects, score, add
 * the trip risk, and return the best three with a quote.
 *
 * @param hybridRetrieval Adds TF-IDF similarity (v1.0). `false` keeps the MVP score.
 */
class BundleSearchPlaces(
    private val catalogRepository: CatalogRepository,
    classifier: AspectClassifier,
    weatherSource: WeatherSource,
    riskPredictor: RiskPredictor,
    hybridRetrieval: Boolean = true,
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default
) : SearchPlaces {
    private val aspectReader = QueryAspectReader(classifier)
    private val tripRisk = TripRisk(weatherSource, riskPredictor)
    private val placeResults = PlaceResults(tripRisk, hybridRetrieval)

    override suspend fun invoke(query: SearchQuery): SearchOutcome =
        withContext(dispatcher) { search(query) }

    private suspend fun search(query: SearchQuery): SearchOutcome {
        val catalog = try {
            catalogRepository.catalog()
        } catch (_: DataUnavailableException) {
            return SearchOutcome.DataUnavailable
        }

        val reading = when (val result = aspectReader.read(query)) {
            AspectReading.TooLong -> return SearchOutcome.QueryTooLong
            AspectReading.NothingRead -> return SearchOutcome.NoAspectDetected
            AspectReading.ClassifierUnavailable -> return SearchOutcome.ClassifierUnavailable
            is AspectReading.Read -> result
        }

        val inRadius = catalog.places.filter {
            haversineKm(query.location, it.location) <= query.radiusKm
        }
        val reviewed = inRadius.filter { it.hasReviews }
        // Outside the areas with reviews, OpenStreetMap places are shown without scores (PRD 6).
        val pool = reviewed.ifEmpty { inRadius }
        val candidates = withinBudget(pool, query)
        if (candidates.isEmpty()) {
            return SearchOutcome.NoResults(
                withoutPriceFilter = query.priceRange != null && pool.isNotEmpty()
            )
        }

        val weather = tripRisk.weatherFor(query)
        val places = candidates
            .map { placeResults.build(catalog, it, query, reading.aspects, weather) }
            .sortedWith(ranking)
            .take(SearchOutcome.Results.MAX_PLACES)

        val notices = buildSet {
            if (weather == null) add(SearchNotice.WEATHER_UNAVAILABLE)
            if (reading.classifierFailed) add(SearchNotice.CLASSIFIER_UNAVAILABLE)
            if (reviewed.isEmpty()) add(SearchNotice.NO_REVIEWS_NEARBY)
        }
        return SearchOutcome.Results(places, reading.aspects, notices)
    }

    /** A place passes when its price range overlaps the budget; unknown prices do not (P0-4). */
    private fun withinBudget(places: List<CatalogPlace>, query: SearchQuery): List<CatalogPlace> {
        val budget = query.priceRange ?: return places
        return places.filter { it.priceRange?.overlaps(budget) == true }
    }

    internal companion object {
        /** Highest score first; equal scores, and places without scores, nearest first (P0-5). */
        val ranking: Comparator<PlaceResult> =
            compareByDescending<PlaceResult> { it.score ?: -1f }.thenBy { it.distanceKm }
    }
}
