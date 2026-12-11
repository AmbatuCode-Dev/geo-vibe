package io.github.ambatucodedev.betah.ui.theme

import androidx.compose.ui.text.font.FontListFontFamily
import androidx.compose.ui.text.font.ResourceFont
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * The bundled file is a variable font. Without a "wght" setting every weight draws the file's
 * default instance, so titles and body text look the same.
 */
class PlusJakartaSansTest {

    @Test
    fun everyWeightSetsTheWghtAxis() {
        val fonts = (PlusJakartaSans as FontListFontFamily).fonts.map { it as ResourceFont }

        fonts.forEach { font ->
            val wght = font.variationSettings.settings.singleOrNull { it.axisName == "wght" }
            assertEquals(
                "wght for ${font.weight}",
                font.weight.weight.toFloat(),
                wght?.toVariationValue(null)
            )
        }
    }
}
