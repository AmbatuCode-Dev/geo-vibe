package io.github.ambatucodedev.betah.core.model

import java.time.LocalDateTime

/**
 * One search request.
 *
 * [text] may be blank when at least one aspect is chosen with the buttons. When the text and the
 * buttons disagree on an aspect, the buttons win (PRD 5.4).
 *
 * Simulation (PRD P0-8) only changes values in this query: [location], [time], [weather], and
 * [offline]. There is no separate code path for it.
 *
 * @property time The device time, or the simulated time while Simulation is on. It decides the
 *   hour, the holiday flag, and whether a place is open.
 * @property weather Where the weather for the trip risk comes from.
 * @property offline The network must not be used. A cached weather reading that is still fresh is
 *   used; otherwise the weather is unavailable. Ignored when [weather] is not [WeatherSetting.Live].
 */
data class SearchQuery(
    val location: GeoPoint,
    val radiusKm: Double,
    val text: String,
    val requestedAspects: Set<RequestedAspect>,
    val priceRange: PriceRange?,
    val time: LocalDateTime,
    val weather: WeatherSetting = WeatherSetting.Live,
    val offline: Boolean = false
) {
    init {
        require(radiusKm > 0 && radiusKm <= MAX_RADIUS_KM) {
            "radiusKm must be in (0, $MAX_RADIUS_KM]"
        }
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

        /** Larger radii leave the pilot areas and make the straight-line distance misleading. */
        const val MAX_RADIUS_KM = 10.0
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

/**
 * Price per person in rupiah.
 *
 * A place passes the price filter when its range overlaps the chosen range. A place without a
 * known price does not pass while a price filter is set.
 */
data class PriceRange(val minRupiah: Int, val maxRupiah: Int) {
    init {
        require(minRupiah >= 0) { "minRupiah must not be negative" }
        require(maxRupiah >= minRupiah) { "maxRupiah must not be below minRupiah" }
    }

    fun overlaps(other: PriceRange): Boolean =
        minRupiah <= other.maxRupiah && other.minRupiah <= maxRupiah
}
