package io.github.ambatucodedev.betah.core.testing

import io.github.ambatucodedev.betah.core.model.Aspect
import io.github.ambatucodedev.betah.core.model.AspectClassifier
import io.github.ambatucodedev.betah.core.model.AspectPrediction
import io.github.ambatucodedev.betah.core.model.SentimentLabel
import io.github.ambatucodedev.betah.core.model.Tokenizer

/**
 * A keyword stand-in for the aspect classifier, so text search can be tried before the real model
 * lands in `core:ml`. It is not Model 1 and must not ship in a release (PRD 15).
 *
 * An aspect is found by its trigger words. Cue words near the trigger set the label, a negation
 * word right before a cue or trigger flips it, and a trigger without a cue gets the aspect's
 * default label.
 */
class KeywordAspectClassifier : AspectClassifier {
    override val modelVersion: String = "keyword-stand-in"

    private class Rule(
        val triggers: Set<String>,
        val positive: Set<String>,
        val negative: Set<String>,
        val default: SentimentLabel = SentimentLabel.POSITIVE
    )

    private val rules = mapOf(
        Aspect.POWER_OUTLET to Rule(
            triggers = setOf("colokan", "colok", "stopkontak", "stop", "charger", "listrik"),
            positive = setOf("banyak", "ada", "tiap", "lengkap", "melimpah"),
            negative = setOf("rebutan", "dikit", "sedikit", "jarang", "susah", "kurang", "mati")
        ),
        Aspect.WIFI to Rule(
            triggers = setOf("wifi", "internet", "sinyal", "inet"),
            positive = setOf("kenceng", "kencang", "cepat", "lancar", "stabil", "ngebut", "ada"),
            negative = setOf("lemot", "lelet", "putus", "lambat", "jelek", "mati", "susah")
        ),
        Aspect.PRICE to Rule(
            triggers = setOf(
                "harga",
                "murah",
                "mahal",
                "kemahalan",
                "terjangkau",
                "budget",
                "pricey"
            ),
            positive = setOf("murah", "terjangkau", "mahasiswa", "pas", "worth", "ramah"),
            negative = setOf("mahal", "kemahalan", "pricey", "overprice", "overpriced")
        ),
        Aspect.CROWD to Rule(
            triggers = setOf(
                "sepi", "tenang", "hening", "kondusif", "rame", "ramai", "berisik", "bising",
                "penuh", "crowded"
            ),
            positive = setOf("sepi", "tenang", "hening", "kondusif"),
            negative = setOf("rame", "ramai", "berisik", "bising", "penuh", "crowded")
        ),
        Aspect.PARKING to Rule(
            triggers = setOf("parkir", "parkiran"),
            positive = setOf("luas", "gampang", "mudah", "lega", "aman", "gratis"),
            negative = setOf("sempit", "susah", "mahal", "penuh", "sulit")
        )
    )

    private val negations = setOf(
        "nggak", "ngga", "gak", "ga", "enggak", "engga", "tidak", "tak", "bukan", "kurang", "no"
    )

    override suspend fun predict(text: String): Map<Aspect, AspectPrediction> {
        val words = Tokenizer.words(text)
        return Aspect.entries.associateWith { aspect ->
            AspectPrediction(label(words, aspect), confidence = CONFIDENCE)
        }
    }

    private fun label(words: List<String>, aspect: Aspect): SentimentLabel {
        val rule = rules.getValue(aspect)
        val parkingTriggers = rules.getValue(Aspect.PARKING).triggers
        val trigger = words.indices.firstOrNull { i ->
            // "parkir mahal" is about parking, not food prices (PRD 9.1).
            val afterParking = aspect == Aspect.PRICE && words.getOrNull(i - 1) in parkingTriggers
            words[i] in rule.triggers && !afterParking
        } ?: return SentimentLabel.NONE

        val window = maxOf(trigger - WINDOW, 0)..minOf(trigger + WINDOW, words.lastIndex)
        val cue = window.firstOrNull { words[it] in rule.positive || words[it] in rule.negative }
        val position = cue ?: trigger
        val base = when {
            cue == null -> rule.default
            words[cue] in rule.negative -> SentimentLabel.NEGATIVE
            else -> SentimentLabel.POSITIVE
        }
        val negated = words.getOrNull(position - 1) in negations ||
            words.getOrNull(position - 2) in negations
        return if (negated) base.flipped() else base
    }

    private fun SentimentLabel.flipped() = when (this) {
        SentimentLabel.POSITIVE -> SentimentLabel.NEGATIVE
        SentimentLabel.NEGATIVE -> SentimentLabel.POSITIVE
        SentimentLabel.NONE -> SentimentLabel.NONE
    }

    private companion object {
        const val WINDOW = 3
        const val CONFIDENCE = 0.9f
    }
}
