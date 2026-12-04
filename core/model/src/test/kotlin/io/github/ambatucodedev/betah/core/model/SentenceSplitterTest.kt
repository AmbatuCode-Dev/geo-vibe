package io.github.ambatucodedev.betah.core.model

import org.junit.Assert.assertEquals
import org.junit.Test

class SentenceSplitterTest {
    @Test
    fun splitsAtSentenceEndsAndLineBreaks() {
        assertEquals(
            listOf("Wifi kenceng.", "Colokan rebutan!", "Parkir motor luas", "Mahal?"),
            SentenceSplitter.split("Wifi kenceng. Colokan rebutan!\nParkir motor luas\n\nMahal?")
        )
    }

    @Test
    fun keepsCommasAndNumbersInOneSentence() {
        assertEquals(
            listOf("Sepi, banyak colokan, kopi Rp15.000 aja."),
            SentenceSplitter.split("Sepi, banyak colokan, kopi Rp15.000 aja.")
        )
    }

    @Test
    fun dropsPiecesWithoutWords() {
        assertEquals(listOf("Enak..."), SentenceSplitter.split("Enak... !!! "))
    }
}
