package io.github.ambatucodedev.betah.core.data.bundle

import io.github.ambatucodedev.betah.core.model.Area
import io.github.ambatucodedev.betah.core.model.Aspect
import io.github.ambatucodedev.betah.core.model.GeoPoint
import io.github.ambatucodedev.betah.core.model.PriceRange
import io.github.ambatucodedev.betah.core.model.SentimentLabel
import java.time.LocalDate
import kotlinx.serialization.json.Json

/**
 * Turns `bundle.json` into a [Catalog]. Throws [IllegalArgumentException] or a serialization
 * exception when the file is broken or breaks a data rule.
 */
internal object BundleParser {
    private val json = Json { ignoreUnknownKeys = true }

    private val aspectsByKey = Aspect.entries.associateBy { it.key }
    private val labelsByKey = SentimentLabel.entries.associateBy { it.key }
    private val statuses = setOf(PlaceStatus.ACTIVE, PlaceStatus.CLOSED_PERMANENTLY)

    fun parse(text: String): Catalog =
        toCatalog(json.decodeFromString(BundleJson.serializer(), text))

    fun encode(bundle: BundleJson): String = json.encodeToString(BundleJson.serializer(), bundle)

    private fun toCatalog(bundle: BundleJson): Catalog {
        require(bundle.dataVersion.isNotBlank()) { "data_version is blank" }
        requireUnique(bundle.areas.map { it.id }, "area id")
        requireUnique(bundle.places.map { it.id }, "place id")
        requireUnique(bundle.places.flatMap { place -> place.reviews.map { it.id } }, "review id")
        for (place in bundle.places) {
            require(place.status in statuses) {
                "place ${place.id}: unknown status ${place.status}"
            }
        }

        return Catalog(
            dataVersion = bundle.dataVersion,
            areas = bundle.areas.map { Area(it.id, it.name, point(it.lat, it.lon, it.id)) },
            places = bundle.places.filter { it.status == PlaceStatus.ACTIVE }.map(::toPlace),
            holidays = bundle.holidays.map(LocalDate::parse).toSet()
        )
    }

    private fun toPlace(place: PlaceJson): CatalogPlace {
        require((place.priceMin == null) == (place.priceMax == null)) {
            "place ${place.id}: price_min and price_max must be set together"
        }
        return CatalogPlace(
            id = place.id,
            name = place.name,
            location = point(place.lat, place.lon, place.id),
            priceRange = place.priceMin?.let { PriceRange(it, place.priceMax!!) },
            priceCheckedAt = place.priceCheckedAt?.let(LocalDate::parse),
            openingHours = place.openingHours?.takeIf { it.isNotBlank() },
            isSample = place.isSample,
            sentences = place.reviews.flatMap { review -> toSentences(place, review) }
        )
    }

    private fun toSentences(place: PlaceJson, review: ReviewJson): List<CatalogSentence> {
        require(!review.synthetic || place.isSample) {
            "review ${review.id}: synthetic reviews may only belong to sample places (PRD 9.2)"
        }
        require(review.sentences.isNotEmpty()) { "review ${review.id} has no sentences" }
        val createdAt = LocalDate.parse(review.createdAt)
        return review.sentences.map { sentence ->
            require(sentence.text.isNotBlank()) { "review ${review.id} has a blank sentence" }
            CatalogSentence(
                reviewId = review.id,
                text = sentence.text.trim(),
                createdAt = createdAt,
                labels = sentence.labels.map { (aspectKey, labelKey) ->
                    val aspect = requireNotNull(aspectsByKey[aspectKey]) {
                        "review ${review.id}: unknown aspect $aspectKey"
                    }
                    val label = requireNotNull(labelsByKey[labelKey]) {
                        "review ${review.id}: unknown label $labelKey"
                    }
                    aspect to label
                }.toMap()
            )
        }
    }

    private fun point(lat: Double, lon: Double, owner: String): GeoPoint {
        require(lat in -90.0..90.0 && lon in -180.0..180.0) { "$owner: invalid coordinates" }
        return GeoPoint(lat, lon)
    }

    private fun requireUnique(ids: List<String>, what: String) {
        val duplicates = ids.groupingBy { it }.eachCount().filterValues { it > 1 }.keys
        require(duplicates.isEmpty()) { "duplicate $what: $duplicates" }
    }
}
