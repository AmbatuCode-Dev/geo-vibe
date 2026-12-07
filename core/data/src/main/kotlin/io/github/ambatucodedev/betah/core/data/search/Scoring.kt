package io.github.ambatucodedev.betah.core.data.search

import io.github.ambatucodedev.betah.core.data.bundle.CatalogPlace
import io.github.ambatucodedev.betah.core.data.bundle.CatalogSentence
import io.github.ambatucodedev.betah.core.model.Aspect
import io.github.ambatucodedev.betah.core.model.AspectCount
import io.github.ambatucodedev.betah.core.model.RequestedAspect
import io.github.ambatucodedev.betah.core.model.SentimentLabel

/** Score formulas of PRD 11 (MVP). */
internal object Scoring {
    /** Below this aspect score a place is shown as "kurang cocok" (PRD 6). */
    const val WEAK_MATCH_THRESHOLD = 0.5f

    private const val ASPECT_WEIGHT = 0.7f
    private const val SAFETY_WEIGHT = 0.3f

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

    fun finalScore(aspectScore: Float, risk: Float): Float =
        ASPECT_WEIGHT * aspectScore + SAFETY_WEIGHT * (1f - risk)
}

/** Picks real sentences as quotes. Quotes are never written or changed (PRD P0-6). */
internal object Quotes {
    /**
     * The newest sentence whose label matches the most searched aspects, or `null` when no
     * sentence matches any of them.
     */
    fun forSearch(place: CatalogPlace, searched: Set<RequestedAspect>): String? {
        fun matches(sentence: CatalogSentence) =
            searched.count { sentence.label(it.aspect) == it.wantedLabel }
        // maxByOrNull keeps the first of equal maxima, and sentences are newest first.
        return place.sentences.filter { matches(it) > 0 }.maxByOrNull(::matches)?.text
    }

    /** The newest sentence about each aspect, whatever its label. */
    fun perAspect(place: CatalogPlace): Map<Aspect, String> = buildMap {
        for (aspect in Aspect.entries) {
            val sentence = place.sentences.firstOrNull { it.label(aspect) != SentimentLabel.NONE }
            if (sentence != null) put(aspect, sentence.text)
        }
    }
}
