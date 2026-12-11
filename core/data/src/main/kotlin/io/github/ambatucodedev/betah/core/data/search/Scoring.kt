package io.github.ambatucodedev.betah.core.data.search

import io.github.ambatucodedev.betah.core.data.bundle.CatalogPlace
import io.github.ambatucodedev.betah.core.data.bundle.CatalogSentence
import io.github.ambatucodedev.betah.core.model.Aspect
import io.github.ambatucodedev.betah.core.model.AspectCount
import io.github.ambatucodedev.betah.core.model.RequestedAspect
import io.github.ambatucodedev.betah.core.model.SentimentLabel

/** Score formulas of PRD 11. */
internal object Scoring {
    /** Below this aspect score a place is shown as "kurang cocok" (PRD 6). */
    const val WEAK_MATCH_THRESHOLD = 0.5f

    private const val ASPECT_WEIGHT = 0.7f
    private const val SAFETY_WEIGHT = 0.3f

    private const val HYBRID_ASPECT_WEIGHT = 0.5f
    private const val HYBRID_SIMILARITY_WEIGHT = 0.2f

    /**
     * `(positive + 1) / (positive + negative + 2)`, or one minus that for [RequestedAspect.LIVELY].
     * Without evidence the score is 0.5.
     */
    fun aspectScore(count: AspectCount?, requested: RequestedAspect): Float {
        val positive = count?.positive ?: 0
        val negative = count?.negative ?: 0
        val score = (positive + 1f) / (positive + negative + 2f)
        return if (requested.wantedLabel == SentimentLabel.NEGATIVE) 1f - score else score
    }

    /** The mean aspect score over the searched aspects. */
    fun aspectScore(place: CatalogPlace, searched: Set<RequestedAspect>): Float =
        searched.map { aspectScore(place.aspectCounts[it.aspect], it) }.average().toFloat()

    /** MVP: `0.7 × aspect + 0.3 × (1 − risk)`. */
    fun finalScore(aspectScore: Float, risk: Float): Float =
        ASPECT_WEIGHT * aspectScore + SAFETY_WEIGHT * (1f - risk)

    /** v1.0: `0.5 × aspect + 0.2 × similarity + 0.3 × (1 − risk)`. */
    fun finalScore(aspectScore: Float, similarity: Float, risk: Float): Float =
        HYBRID_ASPECT_WEIGHT * aspectScore + HYBRID_SIMILARITY_WEIGHT * similarity +
            SAFETY_WEIGHT * (1f - risk)
}

/** Picks real sentences as quotes. Quotes are never written or changed (PRD P0-6). */
internal object Quotes {
    /**
     * The sentences whose label matches at least one searched aspect, newest first. For Rame that
     * is a negative crowd label.
     */
    fun matching(place: CatalogPlace, searched: Set<RequestedAspect>): List<CatalogSentence> =
        place.sentences.filter { matchCount(it, searched) > 0 }

    /**
     * The newest sentence whose label matches the most searched aspects, or `null` when no
     * sentence matches any of them (P0-6).
     */
    fun forSearch(place: CatalogPlace, searched: Set<RequestedAspect>): String? =
        // maxByOrNull keeps the first of equal maxima, and sentences are newest first.
        matching(place, searched).maxByOrNull { matchCount(it, searched) }?.text

    private fun matchCount(sentence: CatalogSentence, searched: Set<RequestedAspect>) =
        searched.count { sentence.label(it.aspect) == it.wantedLabel }

    /** The newest sentence about each aspect, whatever its label. */
    fun perAspect(place: CatalogPlace): Map<Aspect, String> = buildMap {
        for (aspect in Aspect.entries) {
            val sentence = place.sentences.firstOrNull { it.label(aspect) != SentimentLabel.NONE }
            if (sentence != null) put(aspect, sentence.text)
        }
    }
}
