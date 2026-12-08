package io.github.ambatucodedev.betah.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

/** Spacing scale. Matches the "spacing/…" variables in Figma "Warm & Cozy / Ukuran". */
object BetahSpacing {
    val xs = 4.dp
    val sm = 8.dp
    val md = 12.dp
    val lg = 16.dp
    val xl = 24.dp
    val section = 32.dp

    /** Horizontal screen margin. The screens in Figma use 16. */
    val pageMargin = 16.dp
}

/** Touch targets from the design direction. */
object BetahSize {
    /** Minimum touch target for anything tappable. A chip may look 40dp if it taps at 48dp. */
    val minTouchTarget = 48.dp

    /** Height of the primary button. */
    val primaryButtonHeight = 56.dp
}

/**
 * Corner radii: 6 tag, 8 small, 12 input, 16 card, 24 sheet. Buttons and chips are pills
 * ([androidx.compose.foundation.shape.CircleShape]).
 */
internal val BetahShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(24.dp)
)
