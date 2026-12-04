package io.github.ambatucodedev.betah.core.model

import java.text.Normalizer
import java.util.Locale

/**
 * The tokenizer shared by the classifier input and TF-IDF (PRD 9.3). The Python training code must
 * produce the same tokens; the parity samples check this.
 */
object Tokenizer {
    /** The classifier reads this many tokens. */
    const val MAX_TOKENS = 32

    const val PAD_ID = 0
    const val UNK_ID = 1

    private val nonAlphanumeric = Regex("[^a-z0-9]+")

    /** Steps 1 to 3: NFKC, lower case without the device locale, a-z and 0-9 only, split. */
    fun words(text: String): List<String> {
        val normalized = Normalizer.normalize(text, Normalizer.Form.NFKC).lowercase(Locale.ROOT)
        return normalized.replace(nonAlphanumeric, " ").trim().split(' ').filter { it.isNotEmpty() }
    }

    /** `true` when [text] has more words than the classifier reads (PRD 6). */
    fun isTooLong(text: String): Boolean = words(text).size > MAX_TOKENS

    /** Steps 4 and 5: look up ids, then cut to [MAX_TOKENS] or pad the right side with [PAD_ID]. */
    fun encode(text: String, vocabulary: Vocabulary): IntArray {
        val ids = IntArray(MAX_TOKENS) { PAD_ID }
        for ((index, word) in words(text).take(MAX_TOKENS).withIndex()) {
            ids[index] = vocabulary.id(word)
        }
        return ids
    }
}

/** The words of `vocab.txt`; the line number is the id. Line 0 is `[PAD]`, line 1 is `[UNK]`. */
class Vocabulary(words: List<String>) {
    private val ids: Map<String, Int> = words.withIndex().associate { (index, word) ->
        word to index
    }

    val size: Int = words.size

    init {
        require(words.size >= 2 && words[0] == PAD && words[1] == UNK) {
            "vocabulary must start with $PAD and $UNK"
        }
        require(ids.size == words.size) { "vocabulary must not repeat a word" }
    }

    fun id(word: String): Int = ids[word] ?: Tokenizer.UNK_ID

    companion object {
        const val PAD = "[PAD]"
        const val UNK = "[UNK]"

        /** Reads `vocab.txt`: one word per line, ignoring a trailing empty line. */
        fun parse(text: String): Vocabulary =
            Vocabulary(text.lines().dropLastWhile { it.isEmpty() })
    }
}
