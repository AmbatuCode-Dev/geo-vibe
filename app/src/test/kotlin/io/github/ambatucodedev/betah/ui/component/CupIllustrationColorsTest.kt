package io.github.ambatucodedev.betah.ui.component

import io.github.ambatucodedev.betah.ui.theme.DarkBetahColors
import io.github.ambatucodedev.betah.ui.theme.LightBetahColors
import org.junit.Assert.assertEquals
import org.junit.Test

/** The Cari cup follows the theme tokens bound in Figma 98:135 (amber, card, ink). */
class CupIllustrationColorsTest {

    @Test
    fun lightCupUsesTheThemeTokens() {
        val cup = cupColors(LightBetahColors)
        assertEquals(LightBetahColors.amber, cup.circle)
        assertEquals(LightBetahColors.card, cup.cup)
        assertEquals(LightBetahColors.ink, cup.line)
    }

    @Test
    fun darkCupUsesTheThemeTokens() {
        val cup = cupColors(DarkBetahColors)
        assertEquals(DarkBetahColors.amber, cup.circle)
        assertEquals(DarkBetahColors.card, cup.cup)
        assertEquals(DarkBetahColors.ink, cup.line)
    }
}
