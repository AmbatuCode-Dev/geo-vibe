package io.github.ambatucodedev.betah.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import io.github.ambatucodedev.betah.R
import io.github.ambatucodedev.betah.ui.theme.BetahTheme

/** The two looks of [BetahSegmented] in Figma. */
enum class SegmentedStyle {
    /** "segmented/suasana": equal-width options, the selected one filled with the accent and a check. */
    Accent,

    /** "Daftar/Peta": options sized to their label, the selected one filled with ink. */
    Ink
}

private val OptionHeight = 40.dp

// The 4dp container padding is part of each option's tap area, so a 40dp option taps at 48dp.
private val ContainerPadding = 4.dp

/**
 * A single-choice control: exactly one option is selected, so choices such as "Sepi" and "Rame"
 * can never be active together (PRD P0-3).
 */
@Composable
fun <T> BetahSegmented(
    options: List<T>,
    selected: T,
    onSelect: (T) -> Unit,
    label: (T) -> String,
    modifier: Modifier = Modifier,
    style: SegmentedStyle = SegmentedStyle.Accent
) {
    val colors = BetahTheme.colors
    val border = if (style == SegmentedStyle.Accent) colors.outline else colors.divider
    Row(
        modifier = modifier
            .then(if (style == SegmentedStyle.Accent) Modifier.fillMaxWidth() else Modifier)
            .background(colors.card, CircleShape)
            .border(1.dp, border, CircleShape)
            .padding(horizontal = ContainerPadding)
            .selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(ContainerPadding)
    ) {
        options.forEach { option ->
            SegmentedOption(
                text = label(option),
                selected = option == selected,
                onClick = { onSelect(option) },
                style = style,
                modifier = if (style == SegmentedStyle.Accent) Modifier.weight(1f) else Modifier
            )
        }
    }
}

@Composable
private fun SegmentedOption(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    style: SegmentedStyle,
    modifier: Modifier = Modifier
) {
    val colors = BetahTheme.colors
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val focused by interactionSource.collectIsFocusedAsState()

    val fill = when {
        !selected -> null
        style == SegmentedStyle.Accent -> colors.amber
        else -> colors.ink
    }
    val content = when {
        style == SegmentedStyle.Accent && selected -> colors.onAmber
        style == SegmentedStyle.Accent -> colors.ink
        selected -> colors.card
        else -> colors.muted
    }

    Box(
        modifier = modifier
            .selectable(
                selected = selected,
                interactionSource = interactionSource,
                indication = null,
                role = Role.RadioButton,
                onClick = onClick
            )
            .padding(vertical = ContainerPadding),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier
                .then(if (style == SegmentedStyle.Accent) Modifier.fillMaxWidth() else Modifier)
                .heightIn(min = OptionHeight)
                .focusRing(focused, colors.amber, CircleShape)
                .then(if (fill != null) Modifier.background(fill, CircleShape) else Modifier)
                .pressedLayer(pressed, if (selected) content else colors.ink, CircleShape)
                .padding(horizontal = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (selected && style == SegmentedStyle.Accent) {
                Icon(
                    painter = painterResource(R.drawable.ic_check),
                    contentDescription = null,
                    tint = content,
                    modifier = Modifier.size(16.dp)
                )
            }
            Text(text = text, style = BetahTheme.typography.label, color = content)
        }
    }
}

private enum class PreviewMood { Sepi, Bebas, Rame }

@BetahPreviews
@Composable
private fun BetahSegmentedPreview() {
    PreviewSurface {
        var mood by remember { mutableStateOf(PreviewMood.Sepi) }
        BetahSegmented(PreviewMood.entries, mood, { mood = it }, { it.name })
        var view by remember { mutableStateOf("Daftar") }
        BetahSegmented(
            options = listOf("Daftar", "Peta"),
            selected = view,
            onSelect = { view = it },
            label = { it },
            style = SegmentedStyle.Ink
        )
    }
}

@BetahFontScalePreview
@Composable
private fun BetahSegmentedFontScalePreview() {
    PreviewSurface {
        BetahSegmented(PreviewMood.entries, PreviewMood.Bebas, {}, { it.name })
    }
}
