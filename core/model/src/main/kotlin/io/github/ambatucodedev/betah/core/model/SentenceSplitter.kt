package io.github.ambatucodedev.betah.core.model

/**
 * Splits a review into sentences before prediction (PRD P1-5). The classifier reads one sentence,
 * and a quote is one sentence.
 *
 * A sentence ends at a line break, or at `.`, `!`, `?`, or `;` followed by a space. A period inside
 * a number such as `Rp15.000` does not end a sentence, and commas never do, so "sepi, banyak
 * colokan" stays one sentence. Pieces without a letter or digit are dropped.
 */
object SentenceSplitter {
    private val boundary = Regex("(?<=[.!?;])\\s+|\\R+")
    private val hasWord = Regex("[\\p{L}\\p{N}]")

    fun split(text: String): List<String> =
        text.split(boundary).map { it.trim() }.filter { hasWord.containsMatchIn(it) }
}
