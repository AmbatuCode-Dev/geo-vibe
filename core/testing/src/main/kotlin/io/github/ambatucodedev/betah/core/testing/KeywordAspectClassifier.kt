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

    private val clauseBreakers = setOf(
        "tapi",
        "tetapi",
        "namun",
        "sedangkan",
        "walau",
        "walaupun",
        "meski",
        "meskipun"
    )

    override suspend fun predict(text: String): Map<Aspect, AspectPrediction> {
        val words = Tokenizer.words(text)
        val triggerAspects = words.indices.map { i ->
            Aspect.entries.firstOrNull { isTrigger(words, i, it) }
        }
        return Aspect.entries.associateWith { aspect ->
            AspectPrediction(label(words, triggerAspects, aspect), confidence = CONFIDENCE)
        }
    }

    private fun isTrigger(words: List<String>, index: Int, aspect: Aspect): Boolean {
        val rule = rules.getValue(aspect)
        if (words[index] !in rule.triggers) return false
        val parkingTriggers = rules.getValue(Aspect.PARKING).triggers
        val prevIsParking = words.getOrNull(index - 1) in parkingTriggers
        // "parkir mahal" and "parkiran penuh" are about parking, not food prices or crowd (PRD 9.1).
        val afterParking = prevIsParking &&
            (aspect == Aspect.PRICE || (aspect == Aspect.CROWD && words[index] == "penuh"))
        return !afterParking
    }

    private fun Rule.isCue(word: String): Boolean = word in positive || word in negative

    private fun label(
        words: List<String>,
        triggerAspects: List<Aspect?>,
        aspect: Aspect
    ): SentimentLabel {
        val rule = rules.getValue(aspect)
        val trigger = words.indices.firstOrNull { isTrigger(words, it, aspect) }
            ?: return SentimentLabel.NONE

        val cue = findCue(words, triggerAspects, trigger, rule)
        val position = cue ?: trigger
        val base = when {
            cue == null -> rule.default
            words[cue] in rule.negative -> SentimentLabel.NEGATIVE
            else -> SentimentLabel.POSITIVE
        }
        return if (isNegated(words, triggerAspects, position)) base.flipped() else base
    }

    private fun findCue(
        words: List<String>,
        triggerAspects: List<Aspect?>,
        trigger: Int,
        rule: Rule
    ): Int? {
        if (rule.isCue(words[trigger])) return trigger

        val rightEnd = minOf(trigger + WINDOW, words.lastIndex)
        for (i in (trigger + 1)..rightEnd) {
            if (words[i] in clauseBreakers || triggerAspects[i] != null) break
            if (rule.isCue(words[i])) return i
        }

        val leftEnd = maxOf(trigger - WINDOW, 0)
        for (i in (trigger - 1) downTo leftEnd) {
            if (words[i] in clauseBreakers || triggerAspects[i] != null) break
            if (!rule.isCue(words[i])) continue
            val prevAspect = triggerAspects.getOrNull(i - 1)
            if (prevAspect != null && rules.getValue(prevAspect).isCue(words[i])) continue
            return i
        }

        return null
    }

    private fun isNegated(
        words: List<String>,
        triggerAspects: List<Aspect?>,
        position: Int
    ): Boolean {
        for (offset in 1..2) {
            val idx = position - offset
            if (idx < 0) break
            if (words[idx] in clauseBreakers || triggerAspects[idx] != null) break
            if (words[idx] in negations) return true
        }
        return false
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
