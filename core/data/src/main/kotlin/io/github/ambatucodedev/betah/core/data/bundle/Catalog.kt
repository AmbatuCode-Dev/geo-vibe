package io.github.ambatucodedev.betah.core.data.bundle

import io.github.ambatucodedev.betah.core.data.search.TfIdfIndex
import io.github.ambatucodedev.betah.core.model.Area
import io.github.ambatucodedev.betah.core.model.Aspect
import io.github.ambatucodedev.betah.core.model.AspectCount
import io.github.ambatucodedev.betah.core.model.GeoPoint
import io.github.ambatucodedev.betah.core.model.PriceRange
import io.github.ambatucodedev.betah.core.model.SentimentLabel
import java.time.LocalDate

/** The bundled data, validated and held in memory. Permanently closed places are left out. */
internal class Catalog(
    val dataVersion: String,
    val areas: List<Area>,
    val places: List<CatalogPlace>,
    val holidays: Set<LocalDate>
) {
    private val placesById = places.associateBy { it.id }

    /** Built on first use from every bundled sentence. */
    val tfIdf: TfIdfIndex by lazy { TfIdfIndex(places.flatMap { it.sentences }) }

    fun place(id: String): CatalogPlace? = placesById[id]
}

internal class CatalogPlace(
    val id: String,
    val name: String,
    val location: GeoPoint,
    val priceRange: PriceRange?,
    val priceCheckedAt: LocalDate?,
    /** OpenStreetMap `opening_hours` syntax, or `null` when unknown. */
    val openingHours: String?,
    val isSample: Boolean,
    sentences: List<CatalogSentence>
) {
    /** Newest review first; sentences of one review keep their order. */
    val sentences: List<CatalogSentence> =
        sentences.sortedWith(compareByDescending<CatalogSentence> { it.createdAt })

    val hasReviews: Boolean get() = sentences.isNotEmpty()

    /** Counts of labelled reviews for all five aspects; empty for a place without reviews. */
    val aspectCounts: Map<Aspect, AspectCount> =
        if (sentences.isEmpty()) {
            emptyMap()
        } else {
            Aspect.entries.associateWith { aspect ->
                AspectCount(
                    positive = sentences
                        .filter { it.label(aspect) == SentimentLabel.POSITIVE }
                        .mapTo(mutableSetOf()) { it.reviewId }
                        .size,
                    negative = sentences
                        .filter { it.label(aspect) == SentimentLabel.NEGATIVE }
                        .mapTo(mutableSetOf()) { it.reviewId }
                        .size
                )
            }
        }
}

internal class CatalogSentence(
    val reviewId: String,
    val text: String,
    val createdAt: LocalDate,
    private val labels: Map<Aspect, SentimentLabel>
) {
    fun label(aspect: Aspect): SentimentLabel = labels[aspect] ?: SentimentLabel.NONE
}
