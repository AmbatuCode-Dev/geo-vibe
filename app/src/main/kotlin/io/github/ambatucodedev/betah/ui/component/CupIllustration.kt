package io.github.ambatucodedev.betah.ui.component

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.ambatucodedev.betah.ui.theme.BetahColors
import io.github.ambatucodedev.betah.ui.theme.BetahTheme

/** Colors of the [CupIllustration], from the theme tokens. */
internal data class CupColors(val circle: Color, val cup: Color, val line: Color)

/** Amber circle, card-colored cup, ink lines (Figma 98:135 "ilustrasi/cangkir"). */
internal fun cupColors(colors: BetahColors): CupColors =
    CupColors(circle = colors.amber, cup = colors.card, line = colors.ink)

/**
 * The line-art coffee cup beside the Cari greeting (Figma 98:135). Decorative: the greeting
 * next to it says the same thing, so it has no content description.
 */
@Composable
fun CupIllustration(modifier: Modifier = Modifier, size: Dp = CupSize) {
    val colors = cupColors(BetahTheme.colors)
    val image = remember(colors) { cupImage(colors) }
    Image(
        painter = rememberVectorPainter(image),
        contentDescription = null,
        modifier = modifier.size(size)
    )
}

private val CupSize = 76.8.dp

// Paths as exported from Figma, on its 77 × 77 viewport.
private const val CIRCLE = "M70.4 43.2A25.6 25.6 0 1 1 19.2 43.2A25.6 25.6 0 1 1 70.4 43.2Z"
private const val CUP =
    "M46.4 30.4H11.2L14.4 60.8C14.9333 64 16.8 65.6 20 65.6H37.6C40.8 65.6 42.6667 64 " +
        "43.2 60.8L46.4 30.4Z"
private const val HANDLE =
    "M46.4 36.8C53.8667 36.8 57.6 39.7333 57.6 45.6C57.6 51.4667 53.3333 54.4 44.8 54.4"
private val STEAM = listOf(21.6f, 29.6f, 37.6f).map { x ->
    "M$x 24C${x - 3.2f} 20.8 ${x - 3.2f} 17.6 $x 14.4C${x + 3.2f} 11.2 ${x + 3.2f} 9.06667 $x 8"
}
private const val SAUCER = "M4.8 68.8H52.8"

private fun cupImage(colors: CupColors): ImageVector {
    fun ImageVector.Builder.line(d: String, fill: Color? = null) = addPath(
        pathData = PathParser().parsePathString(d).toNodes(),
        fill = fill?.let(::SolidColor),
        stroke = SolidColor(colors.line),
        strokeLineWidth = 2f,
        strokeLineCap = StrokeCap.Round,
        strokeLineJoin = StrokeJoin.Round
    )
    return ImageVector.Builder(
        name = "Cangkir",
        defaultWidth = CupSize,
        defaultHeight = CupSize,
        viewportWidth = 77f,
        viewportHeight = 77f
    ).apply {
        addPath(
            pathData = PathParser().parsePathString(CIRCLE).toNodes(),
            fill = SolidColor(colors.circle)
        )
        line(CUP, fill = colors.cup)
        line(HANDLE)
        STEAM.forEach { line(it) }
        line(SAUCER)
    }.build()
}
