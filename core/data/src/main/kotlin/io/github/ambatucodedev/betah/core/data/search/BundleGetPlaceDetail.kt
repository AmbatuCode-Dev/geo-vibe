package io.github.ambatucodedev.betah.core.data.search

import io.github.ambatucodedev.betah.core.data.bundle.CatalogRepository
import io.github.ambatucodedev.betah.core.model.AspectClassifier
import io.github.ambatucodedev.betah.core.model.GetPlaceDetail
import io.github.ambatucodedev.betah.core.model.PlaceDetail
import io.github.ambatucodedev.betah.core.model.RiskPredictor
import io.github.ambatucodedev.betah.core.model.SearchNotice
import io.github.ambatucodedev.betah.core.model.SearchQuery
import io.github.ambatucodedev.betah.core.model.UserReviews
import io.github.ambatucodedev.betah.core.model.WeatherSource
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Loads one bundled place for the detail screen, seen from the search that led to it.
 *
 * @param userReviews `null` when writing reviews is cut from the release.
 * @param hybridRetrieval Must match [BundleSearchPlaces], so the detail shows the same score.
 */
class BundleGetPlaceDetail(
    private val catalogRepository: CatalogRepository,
    classifier: AspectClassifier,
    weatherSource: WeatherSource,
    riskPredictor: RiskPredictor,
    private val userReviews: UserReviews? = null,
    hybridRetrieval: Boolean = true,
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default
) : GetPlaceDetail {
    private val aspectReader = QueryAspectReader(classifier)
    private val tripRisk = TripRisk(weatherSource, riskPredictor)
    private val placeResults = PlaceResults(tripRisk, hybridRetrieval)

    override suspend fun invoke(placeId: String, query: SearchQuery): PlaceDetail? =
        withContext(dispatcher) {
            val catalog = catalogRepository.catalog()
            val place = catalog.place(placeId) ?: return@withContext null
            val reading = aspectReader.read(query)
            val searched = (reading as? AspectReading.Read)?.aspects ?: query.requestedAspects
            val weather = tripRisk.weatherFor(query)
            val notices = buildSet {
                if (reading !is AspectReading.Read) add(SearchNotice.CLASSIFIER_UNAVAILABLE)
                if (weather == null) add(SearchNotice.WEATHER_UNAVAILABLE)
            }
            PlaceDetail(
                place = placeResults.build(catalog, place, query, searched, weather),
                quotes = Quotes.perAspect(place),
                userReview = userReview(placeId),
                notices = notices
            )
        }

    private suspend fun userReview(placeId: String) = try {
        userReviews?.get(placeId)
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        null
    }
}
