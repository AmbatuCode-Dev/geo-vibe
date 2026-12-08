package io.github.ambatucodedev.betah.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.ambatucodedev.betah.R
import io.github.ambatucodedev.betah.ui.theme.BetahSize
import io.github.ambatucodedev.betah.ui.theme.BetahSpacing
import io.github.ambatucodedev.betah.ui.theme.BetahTheme

/**
 * The ribbon shown at the top of every screen while a simulation is active ("ribbon/simulasi",
 * PRD P0-8). The screen places it below the status bar.
 *
 * @param summary For example "Simulasi · Tebet · Sab 14.00 · hujan".
 */
@Composable
fun SimulationRibbon(summary: String, onReset: () -> Unit, modifier: Modifier = Modifier) {
    val colors = BetahTheme.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(colors.amberSoft)
            .padding(start = 20.dp, end = BetahSpacing.sm),
        horizontalArrangement = Arrangement.spacedBy(BetahSpacing.sm),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_science),
            contentDescription = null,
            tint = colors.ink,
            modifier = Modifier.size(18.dp)
        )
        Text(
            text = summary,
            style = BetahTheme.typography.caption,
            color = colors.ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        ResetButton(onReset)
    }
}

@Composable
private fun ResetButton(onClick: () -> Unit) {
    val colors = BetahTheme.colors
    val shape = MaterialTheme.shapes.small
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val focused by interactionSource.collectIsFocusedAsState()
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .widthIn(min = BetahSize.minTouchTarget)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick
            )
            .focusRing(focused, colors.amber, shape)
            .pressedLayer(pressed, colors.ink, shape)
            .padding(horizontal = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(text = "Reset", style = BetahTheme.typography.label, color = colors.amberInk)
    }
}

@BetahPreviews
@Composable
private fun SimulationRibbonPreview() {
    PreviewSurface {
        SimulationRibbon("Simulasi · Tebet · Sab 14.00 · hujan", onReset = {})
        SimulationRibbon(
            summary = "Simulasi · Stasiun Manggarai, Jakarta Selatan · Minggu 23.30 · offline",
            onReset = {}
        )
    }
}

@BetahFontScalePreview
@Composable
private fun SimulationRibbonFontScalePreview() {
    PreviewSurface {
        SimulationRibbon("Simulasi · Tebet · Sab 14.00 · hujan", onReset = {})
    }
}
