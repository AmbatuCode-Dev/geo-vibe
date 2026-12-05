package io.github.ambatucodedev.betah.core.model

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TokenizerTest {
    private val vocabulary = Vocabulary.parse("[PAD]\n[UNK]\nsepi\nbanyak\ncolokan\n")

    @Test
    fun normalizesCaseAndPunctuation() {
        assertEquals(
            listOf("sepi", "banyak", "colokan"),
            Tokenizer.words("SEPI,  banyak colokan!!")
        )
    }

    @Test
    fun keepsNegationAndDigits() {
        assertEquals(
            listOf("nggak", "ada", "wifi", "24", "jam"),
            Tokenizer.words("Nggak ada wifi 24 jam")
        )
    }

    @Test
    fun appliesNfkcBeforeFiltering() {
        // Fullwidth letters and the "fi" ligature become plain ASCII under NFKC.
        assertEquals(listOf("wifi"), Tokenizer.words("ｗｉﬁ"))
    }

    @Test
    fun lowercasesWithoutDeviceLocale() {
        assertEquals(listOf("wifi"), Tokenizer.words("WIFI"))
    }

    @Test
    fun encodesUnknownWordsAndPadsRight() {
        val ids = Tokenizer.encode("sepi, wifi colokan", vocabulary)

        assertArrayEquals(intArrayOf(2, 1, 4) + IntArray(29), ids)
    }

    @Test
    fun cutsToMaxTokens() {
        val text = List(40) { "sepi" }.joinToString(" ")

        assertEquals(Tokenizer.MAX_TOKENS, Tokenizer.encode(text, vocabulary).size)
        assertTrue(Tokenizer.isTooLong(text))
        assertFalse(Tokenizer.isTooLong(List(32) { "sepi" }.joinToString(" ")))
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsVocabularyWithoutSpecialTokens() {
        Vocabulary(listOf("sepi", "rame"))
    }
}
