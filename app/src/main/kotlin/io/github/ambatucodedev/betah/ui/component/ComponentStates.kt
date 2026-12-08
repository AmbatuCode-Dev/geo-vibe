package io.github.ambatucodedev.betah.ui.component

import androidx.compose.foundation.background
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.unit.dp

// Interaction states shared by the components, as defined in the Figma component descriptions:
// pressed = a 10% layer, disabled = 12% container and 38% content, focus = a 3dp ring 2dp away.

internal const val PRESSED_LAYER_ALPHA = 0.10f
internal const val DISABLED_CONTAINER_ALPHA = 0.12f
internal const val DISABLED_CONTENT_ALPHA = 0.38f

private val FocusRingWidth = 3.dp
private val FocusRingGap = 2.dp

/** Draws the pressed layer over the background and under the content. */
internal fun Modifier.pressedLayer(pressed: Boolean, color: Color, shape: Shape): Modifier =
    if (pressed) background(color.copy(alpha = PRESSED_LAYER_ALPHA), shape) else this

/** Draws the keyboard focus ring outside the bounds, so the layout does not move. */
internal fun Modifier.focusRing(focused: Boolean, color: Color, shape: Shape): Modifier =
    if (!focused) {
        this
    } else {
        drawWithContent {
            drawContent()
            val stroke = FocusRingWidth.toPx()
            val inset = FocusRingGap.toPx() + stroke / 2
            val outline = shape.createOutline(
                Size(size.width + inset * 2, size.height + inset * 2),
                layoutDirection,
                this
            )
            translate(left = -inset, top = -inset) {
                drawOutline(outline, color, style = Stroke(width = stroke))
            }
        }
    }
