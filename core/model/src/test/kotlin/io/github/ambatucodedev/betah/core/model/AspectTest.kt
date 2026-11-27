package io.github.ambatucodedev.betah.core.model

import org.junit.Assert.assertEquals
import org.junit.Test

class AspectTest {
    @Test
    fun aspectOrderMatchesModelOutput() {
        assertEquals(
            listOf("colokan", "wifi", "harga", "keramaian", "parkir"),
            Aspect.entries.map { it.key }
        )
    }

    @Test
    fun labelOrderMatchesModelOutput() {
        assertEquals(listOf("none", "neg", "pos"), SentimentLabel.entries.map { it.key })
    }
}
