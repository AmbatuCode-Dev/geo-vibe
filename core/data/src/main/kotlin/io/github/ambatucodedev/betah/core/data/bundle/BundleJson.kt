package io.github.ambatucodedev.betah.core.data.bundle

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** The file format of `bundle/bundle.json`. Documented in `core/data/README.md`. */
@Serializable
internal data class BundleJson(
    @SerialName("data_version") val dataVersion: String,
    val areas: List<AreaJson>,
    val holidays: List<String> = emptyList(),
    val places: List<PlaceJson>
)

@Serializable
internal data class AreaJson(val id: String, val name: String, val lat: Double, val lon: Double)

@Serializable
internal data class PlaceJson(
    val id: String,
    val name: String,
    val area: String? = null,
    val lat: Double,
    val lon: Double,
    @SerialName("price_min") val priceMin: Int? = null,
    @SerialName("price_max") val priceMax: Int? = null,
    @SerialName("price_checked_at") val priceCheckedAt: String? = null,
    @SerialName("opening_hours") val openingHours: String? = null,
    val status: String = PlaceStatus.ACTIVE,
    @SerialName("is_sample") val isSample: Boolean = false,
    val source: String,
    val reviews: List<ReviewJson> = emptyList()
)

@Serializable
internal data class ReviewJson(
    val id: String,
    @SerialName("created_at") val createdAt: String,
    val source: String,
    val license: String,
    val synthetic: Boolean = false,
    val sentences: List<SentenceJson>
)

/** [labels] maps an aspect key to `pos` or `neg`; a missing aspect is `none`. */
@Serializable
internal data class SentenceJson(val text: String, val labels: Map<String, String> = emptyMap())

internal object PlaceStatus {
    const val ACTIVE = "active"
    const val CLOSED_PERMANENTLY = "closed_permanently"
}
