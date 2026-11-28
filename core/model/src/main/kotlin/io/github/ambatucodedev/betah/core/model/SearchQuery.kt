package io.github.ambatucodedev.betah.core.model

import java.time.LocalDateTime

/**
 * One search request.
 *
 * [text] may be blank when at least one aspect is chosen with the buttons. [time] is the device
 * time, or the simulated time while Simulation is on.
 */
data class SearchQuery(
    val location: GeoPoint,
    val radiusKm: Double,
    val text: String,
    val requestedAspects: Set<RequestedAspect>,
    val priceRange: PriceRange?,
    val time: LocalDateTime
) {
    init {
        require(radiusKm > 0) { "radiusKm must be positive" }
        require(text.length <= MAX_TEXT_LENGTH) {
            "text is longer than $MAX_TEXT_LENGTH characters"
        }
        require(text.isNotBlank() || requestedAspects.isNotEmpty()) {
            "text or at least one requested aspect is required"
        }
        require(
            !requestedAspects.containsAll(setOf(RequestedAspect.QUIET, RequestedAspect.LIVELY))
        ) { "QUIET and LIVELY cannot be requested together" }
    }

    companion object {
        const val MAX_TEXT_LENGTH = 200
    }
}

/** The aspect buttons on the search screen. [wantedLabel] is the label a place should have. */
enum class RequestedAspect(val aspect: Aspect, val wantedLabel: SentimentLabel) {
    POWER_OUTLET(Aspect.POWER_OUTLET, SentimentLabel.POSITIVE),
    WIFI(Aspect.WIFI, SentimentLabel.POSITIVE),
    QUIET(Aspect.CROWD, SentimentLabel.POSITIVE),
    LIVELY(Aspect.CROWD, SentimentLabel.NEGATIVE),
    PARKING(Aspect.PARKING, SentimentLabel.POSITIVE),
    PRICE(Aspect.PRICE, SentimentLabel.POSITIVE)
}

/** Price per person in rupiah. */
data class PriceRange(val minRupiah: Int, val maxRupiah: Int) {
    init {
        require(minRupiah >= 0) { "minRupiah must not be negative" }
        require(maxRupiah >= minRupiah) { "maxRupiah must not be below minRupiah" }
    }
}
