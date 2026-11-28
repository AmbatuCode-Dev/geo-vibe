package io.github.ambatucodedev.betah.core.model

import java.time.LocalDate

sealed interface SearchOutcome {
    /** Up to three places, best first. */
    data class Results(val places: List<PlaceResult>, val notices: Set<SearchNotice> = emptySet()) :
        SearchOutcome

    /** No aspect could be read from the text; the user should pick one with the buttons. */
    data object NoAspectDetected : SearchOutcome

    /** The text has more tokens than the classifier reads; the user should shorten it. */
    data object QueryTooLong : SearchOutcome

    /** The classifier could not be loaded and no aspect was chosen with the buttons. */
    data object ClassifierUnavailable : SearchOutcome

    /** No place matches; removing the price filter may help. */
    data object NoResults : SearchOutcome

    /** The bundled data could not be read; the user can retry loading it. */
    data object DataUnavailable : SearchOutcome
}

/** Problems that did not stop the search but must be shown with the results. */
enum class SearchNotice {
    WEATHER_UNAVAILABLE,

    /** Only the aspect buttons were used because the classifier could not be loaded. */
    CLASSIFIER_UNAVAILABLE,

    /** No reviewed places near the location; results are OpenStreetMap places without scores. */
    NO_REVIEWS_NEARBY
}

data class PlaceResult(
    val id: String,
    val name: String,
    val location: GeoPoint,
    /** Straight-line distance. */
    val distanceKm: Double,
    /** In `0..1`, or `null` for a place without reviews. */
    val score: Float?,
    /** The score is below the match threshold, so the place is shown as a weak match. */
    val isWeakMatch: Boolean,
    /** Review counts for every aspect; empty for a place without reviews. */
    val aspects: Map<Aspect, AspectCount>,
    /** A sentence from a real review that supports the result, if there is one. */
    val quote: String?,
    val priceRange: PriceRange?,
    val priceCheckedAt: LocalDate?,
    val openState: OpenState,
    /** A fictional place that must be labelled as a sample wherever it is shown. */
    val isSample: Boolean,
    /** Trip risk in `0..1`. */
    val risk: Float
)

data class AspectCount(val positive: Int, val negative: Int) {
    val total: Int get() = positive + negative

    val hasLittleData: Boolean get() = total < MIN_REVIEWS

    companion object {
        const val MIN_REVIEWS = 3
    }
}

/** Permanently closed places are never returned. */
enum class OpenState {
    OPEN,
    CLOSED_NOW,
    UNKNOWN
}
