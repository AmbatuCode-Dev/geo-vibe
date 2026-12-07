package io.github.ambatucodedev.betah.core.data.search

import io.github.ambatucodedev.betah.core.data.bundle.CatalogSentence
import io.github.ambatucodedev.betah.core.model.Tokenizer
import kotlin.math.ln
import kotlin.math.sqrt

/**
 * TF-IDF over every bundled sentence (PRD 11). A document is one sentence, because quotes and
 * labels are per sentence.
 *
 * Matches the defaults of scikit-learn's `TfidfVectorizer` with the shared [Tokenizer]: raw term
 * counts, `idf = ln((1 + N) / (1 + df)) + 1`, and L2-normalised vectors, so the ML notebook can
 * reproduce the scores.
 */
internal class TfIdfIndex(sentences: List<CatalogSentence>) {
    private val idf: Map<String, Double>
    private val vectors: Map<CatalogSentence, Map<String, Double>>

    init {
        val terms = sentences.associateWith { Tokenizer.words(it.text) }
        val documentFrequency = HashMap<String, Int>()
        for (words in terms.values) {
            for (word in words.toSet()) documentFrequency.merge(word, 1, Int::plus)
        }
        val n = sentences.size
        idf = documentFrequency.mapValues { (_, df) -> ln((1.0 + n) / (1.0 + df)) + 1.0 }
        vectors = terms.mapValues { (_, words) -> vector(words) }
    }

    /** Weight of [word], or `null` when no bundled sentence contains it. */
    fun idf(word: String): Double? = idf[word]

    /** Cosine similarity of [text] and [sentence], in `0..1`. */
    fun cosine(text: String, sentence: CatalogSentence): Double =
        dot(vector(Tokenizer.words(text)), vectors[sentence].orEmpty())

    /**
     * The sentence most similar to [text] among [candidates], with its cosine. `null` when no
     * candidate shares a word with the text. Ties keep the first candidate.
     */
    fun bestMatch(text: String, candidates: List<CatalogSentence>): Pair<CatalogSentence, Double>? {
        val query = vector(Tokenizer.words(text))
        if (query.isEmpty()) return null
        return candidates
            .map { it to dot(query, vectors[it].orEmpty()) }
            .filter { (_, cosine) -> cosine > 0 }
            .maxByOrNull { (_, cosine) -> cosine }
    }

    /** Words unknown to the bundle are left out, as scikit-learn does. */
    private fun vector(words: List<String>): Map<String, Double> {
        val weights = words.filter { it in idf }
            .groupingBy { it }
            .eachCount()
            .mapValues { (word, count) -> count * idf.getValue(word) }
        val norm = sqrt(weights.values.sumOf { it * it })
        return if (norm == 0.0) emptyMap() else weights.mapValues { it.value / norm }
    }

    private fun dot(a: Map<String, Double>, b: Map<String, Double>): Double {
        val (small, large) = if (a.size <= b.size) a to b else b to a
        return small.entries.sumOf { (word, weight) -> weight * (large[word] ?: 0.0) }
    }
}
