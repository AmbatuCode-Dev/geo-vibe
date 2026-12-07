package io.github.ambatucodedev.betah.core.model

/**
 * Loads one place for the detail screen (PRD P0-7), so the screen can be rebuilt from an id after
 * the process is recreated or after the user saves a review.
 */
interface GetPlaceDetail {
    /**
     * Returns the place as seen from [query]: distance, risk, and advice use its location, time,
     * and weather, and [PlaceResult.quote] supports its aspects. Returns `null` when no place has
     * [placeId].
     *
     * @throws DataUnavailableException when the bundled data cannot be read.
     */
    suspend operator fun invoke(placeId: String, query: SearchQuery): PlaceDetail?
}

data class PlaceDetail(
    val place: PlaceResult,
    /** The best real sentence for each aspect that has one. Never invented. */
    val quotes: Map<Aspect, String>,
    /** The user's own review of this place. It never changes the bundled scores. */
    val userReview: UserReview?,
    /** Set when the weather was unavailable while computing [PlaceResult.risk]. */
    val notices: Set<SearchNotice> = emptySet()
)
