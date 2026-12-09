package io.github.ambatucodedev.betah.ui.search

import io.github.ambatucodedev.betah.ui.theme.DarkBetahColors
import io.github.ambatucodedev.betah.ui.theme.LightBetahColors
import org.junit.Assert.assertEquals
import org.junit.Test

/** The Hasil aspect pills use the primary pair, as in Figma 98:182 ("Filter" > Colokan, Sepi). */
class AspectPillColorsTest {

    @Test
    fun lightPillIsAmberWithOnAmberContent() {
        val pill = aspectPillColors(LightBetahColors)
        assertEquals(LightBetahColors.amber, pill.container)
        assertEquals(LightBetahColors.onAmber, pill.content)
    }

    @Test
    fun darkPillIsAmberWithOnAmberContent() {
        val pill = aspectPillColors(DarkBetahColors)
        assertEquals(DarkBetahColors.amber, pill.container)
        assertEquals(DarkBetahColors.onAmber, pill.content)
    }
}
