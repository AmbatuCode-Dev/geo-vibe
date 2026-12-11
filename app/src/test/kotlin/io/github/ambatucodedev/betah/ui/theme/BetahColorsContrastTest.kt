package io.github.ambatucodedev.betah.ui.theme

import androidx.compose.ui.graphics.Color
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Guards the WCAG pairs checked in Figma on 7 Dec 2026: text at least 4.5:1, control borders and
 * meaningful icons at least 3:1. A failing case means a palette change broke a pair the screens use.
 */
class BetahColorsContrastTest {

    private fun pairs(c: BetahColors) = listOf(
        Triple("ink on paper", c.ink to c.paper, TEXT),
        Triple("ink on card", c.ink to c.card, TEXT),
        Triple("muted on paper", c.muted to c.paper, TEXT),
        Triple("muted on card", c.muted to c.card, TEXT),
        Triple("onAmber on amber", c.onAmber to c.amber, TEXT),
        Triple("amberInk on amberSoft", c.amberInk to c.amberSoft, TEXT),
        Triple("ink on amberSoft", c.ink to c.amberSoft, TEXT),
        Triple("amberInk on card", c.amberInk to c.card, TEXT),
        Triple("card on inkRaised", c.card to c.inkRaised, TEXT),
        Triple("onInkMuted on inkRaised", c.onInkMuted to c.inkRaised, TEXT),
        Triple("positive on card", c.positive to c.card, TEXT),
        Triple("positive on paper", c.positive to c.paper, TEXT),
        Triple("negative on card", c.negative to c.card, TEXT),
        Triple(
            "onWarningContainer on warningContainer",
            c.onWarningContainer to c.warningContainer,
            TEXT
        ),
        Triple("onWarning on warning", c.onWarning to c.warning, TEXT),
        Triple("accentOnDark on inkRaised", c.accentOnDark to c.inkRaised, NON_TEXT),
        Triple("ink on accentOnDark", c.ink to c.accentOnDark, NON_TEXT),
        Triple("outline on card", c.outline to c.card, NON_TEXT),
        Triple("amber on paper", c.amber to c.paper, NON_TEXT),
        Triple("warning on paper", c.warning to c.paper, NON_TEXT)
    )

    @Test
    fun lightPairsMeetWcag() = assertPairs("light", LightBetahColors)

    @Test
    fun darkPairsMeetWcag() = assertPairs("dark", DarkBetahColors)

    private fun assertPairs(mode: String, colors: BetahColors) {
        val failures = pairs(colors).mapNotNull { (name, pair, min) ->
            val ratio = contrast(pair.first, pair.second)
            if (ratio < min) "$mode: $name = ${"%.2f".format(ratio)} (min $min)" else null
        }
        assertTrue(failures.joinToString("\n"), failures.isEmpty())
    }

    private fun contrast(a: Color, b: Color): Double {
        val la = luminance(a)
        val lb = luminance(b)
        return (max(la, lb) + 0.05) / (min(la, lb) + 0.05)
    }

    private fun luminance(c: Color): Double {
        fun channel(v: Float): Double {
            val x = v.toDouble()
            return if (x <= 0.03928) x / 12.92 else ((x + 0.055) / 1.055).pow(2.4)
        }
        return 0.2126 * channel(c.red) + 0.7152 * channel(c.green) + 0.0722 * channel(c.blue)
    }

    private companion object {
        const val TEXT = 4.5
        const val NON_TEXT = 3.0
    }
}
