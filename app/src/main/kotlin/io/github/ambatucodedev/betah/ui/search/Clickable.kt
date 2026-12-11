package io.github.ambatucodedev.betah.ui.search

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role

/** Clickable with the Betah state layer instead of a ripple (see `ComponentStates.kt`). */
internal fun Modifier.clickableNoRipple(
    interactionSource: MutableInteractionSource,
    role: Role,
    onClick: () -> Unit
): Modifier = clickable(
    interactionSource = interactionSource,
    indication = null,
    role = role,
    onClick = onClick
)
