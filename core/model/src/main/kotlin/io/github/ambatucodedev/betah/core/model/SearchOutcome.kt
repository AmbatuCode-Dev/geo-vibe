package io.github.ambatucodedev.betah.core.model

import java.time.LocalDate

sealed interface SearchOutcome {
    /**
     * One to three places, best first. Equal scores are ordered by distance.
     *
     * @property searchedAspects The aspects the places were ranked by: the buttons, plus the
     *   aspects read from the text. The UI marks these as the aspects it understood (PRD P0-2).
     */
    data class Results(
        val places: List<PlaceResult>,
        val searchedAspects: Set<RequestedAspect>,
        val notices: Set<SearchNotice> = emptySet()
    ) : SearchOutcome {
        init {
            require(places.size in 1..MAX_PLACES) { "places must hold 1 to $MAX_PLACES places" }
            require(searchedAspects.isNotEmpty()) { "searchedAspects must not be empty" }
        }

        companion object {
            const val MAX_PLACES = 3
        }
    }

    /** No aspect could be read from the text; the user should pick one with the buttons. */
    data object NoAspectDetected : SearchOutcome

    /** The text has more tokens than the classifier reads; the user should shorten it. */
    data object QueryTooLong : SearchOutcome

    /** The classifier could not be loaded and no aspect was chosen with the buttons. */
    data object ClassifierUnavailable : SearchOutcome

    /**
     * No place matches.
     *
     * @property withoutPriceFilter `true` when the same search without the price filter would
     *   return places, so the UI should offer to remove the filter.
     */
    data class NoResults(val withoutPriceFilter: Boolean) : SearchOutcome

    /** The bundled data could not be read; searching again retries loading it. */
    data object DataUnavailable : SearchOutcome
}

/** Problems that did not stop the search but must be shown with the results. */
enum class SearchNotice {
    /** Risk is 0.5 for every place and the travel advice uses distance only. */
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
    /** Straight-line distance, shown as an estimate. */
    val distanceKm: Double,
    /** Final score in `0..1`, or `null` for a place without reviews. */
    val score: Float?,
    /**
     * The aspect part of the score is below the match threshold (PRD 6), so the place is shown
     * under "kurang cocok". Always `false` for a place without reviews.
     */
    val isWeakMatch: Boolean,
    /** Review counts for every aspect; empty for a place without reviews. */
    val aspects: Map<Aspect, AspectCount>,
    /** A sentence from a real review that supports the result, if there is one. Never invented. */
    val quote: String?,
    val priceRange: PriceRange?,
    val priceCheckedAt: LocalDate?,
    val openState: OpenState,
    /** A fictional place that must be labelled as a sample wherever it is shown. */
    val isSample: Boolean,
    /** Trip risk in `0..1`; 0.5 when the weather is unavailable. */
    val risk: Float,
    val travelAdvice: TravelAdvice
) {
    /** The evidence for one searched aspect, for "8 dari 10 ulasan positif". */
    fun evidence(requested: RequestedAspect): Evidence? =
        aspects[requested.aspect]?.let { Evidence(it.countOf(requested.wantedLabel), it.total) }
}

/** [matching] of [total] reviews have the label the user asked for. */
data class Evidence(val matching: Int, val total: Int) {
    val hasLittleData: Boolean get() = total < AspectCount.MIN_REVIEWS
}

data class AspectCount(val positive: Int, val negative: Int) {
    init {
        require(positive >= 0 && negative >= 0) { "counts must not be negative" }
    }

    val total: Int get() = positive + negative

    val hasLittleData: Boolean get() = total < MIN_REVIEWS

    fun countOf(label: SentimentLabel): Int = when (label) {
        SentimentLabel.POSITIVE -> positive
        SentimentLabel.NEGATIVE -> negative
        SentimentLabel.NONE -> 0
    }

    companion object {
        /** One review is enough to show a verdict; 1–2 reviews are marked "belum banyak" in the UI. */
        const val MIN_REVIEWS = 1
    }
}

/** Permanently closed places are never returned. */
enum class OpenState {
    OPEN,
    CLOSED_NOW,
    UNKNOWN
}

/** One suggested way to get there (PRD 10). Shown from v1.0. */
enum class TravelAdvice {
    WALK,
    MOTORBIKE,
    PUBLIC_TRANSPORT,

    /** Postpone the trip or pick a closer place. */
    POSTPONE
}
