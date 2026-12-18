package io.github.ambatucodedev.betah.ui.search

import io.github.ambatucodedev.betah.core.model.GeoPoint
import io.github.ambatucodedev.betah.core.model.PriceRange
import io.github.ambatucodedev.betah.core.model.RequestedAspect
import io.github.ambatucodedev.betah.core.model.SearchQuery
import java.time.LocalDateTime
import kotlinx.serialization.Serializable

/** The Suasana choice. Sepi and Rame are one control, so they can never be on together. */
enum class Crowd(val requested: RequestedAspect?) {
    QUIET(RequestedAspect.QUIET),
    ANY(null),
    LIVELY(RequestedAspect.LIVELY)
}

/** Budget per person. A price range filters places; the Harga chip asks about reviews instead. */
enum class PricePreset(val range: PriceRange?) {
    ALL(null),
    UNDER_25K(PriceRange(0, 25_000)),
    FROM_25K_TO_50K(PriceRange(25_000, 50_000)),
    FROM_50K_TO_100K(PriceRange(50_000, 100_000)),
    ABOVE_100K(PriceRange(100_000, Int.MAX_VALUE))
}

/** The aspect chips on Cari, in display order. Sepi and Rame live in the Suasana control. */
val CHIP_ASPECTS: List<RequestedAspect> = listOf(
    RequestedAspect.POWER_OUTLET,
    RequestedAspect.WIFI,
    RequestedAspect.PARKING,
    RequestedAspect.PRICE
)

/**
 * Everything the user filled in on Cari. Saved across process death as JSON.
 *
 * @property areaId The chosen area. While [useGps] is on, the one to fall back to.
 * @property useGps Search from the phone's position. Only the choice is saved, never the position.
 */
@Serializable
data class SearchForm(
    val text: String = "",
    val chipAspects: Set<RequestedAspect> = emptySet(),
    val crowd: Crowd = Crowd.ANY,
    val radiusKm: Double = DEFAULT_RADIUS_KM,
    val areaId: String? = null,
    val price: PricePreset = PricePreset.ALL,
    val useGps: Boolean = false
) {
    val requestedAspects: Set<RequestedAspect>
        get() = chipAspects + listOfNotNull(crowd.requested)

    /** Longer text is kept as typed, never cut, but cannot be searched until it is shortened. */
    val isTextTooLong: Boolean
        get() = text.length > SearchQuery.MAX_TEXT_LENGTH

    val canSubmit: Boolean
        get() = (text.isNotBlank() || requestedAspects.isNotEmpty()) && !isTextTooLong

    fun toQuery(from: GeoPoint, now: LocalDateTime): SearchQuery = SearchQuery(
        location = from,
        radiusKm = radiusKm,
        text = text,
        requestedAspects = requestedAspects,
        priceRange = price.range,
        time = now
    )

    companion object {
        const val DEFAULT_RADIUS_KM = 2.0
        const val MIN_RADIUS_KM = 0.5
        const val MAX_RADIUS_KM = 5.0
        const val RADIUS_STEP_KM = 0.5
    }
}
