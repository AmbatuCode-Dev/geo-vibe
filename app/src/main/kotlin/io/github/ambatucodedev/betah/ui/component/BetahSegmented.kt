package io.github.ambatucodedev.betah.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.rememberTextMeasurer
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

private val OptionPadding = 14.dp
private val CheckSize = 16.dp
private val CheckGap = 6.dp
private val BorderWidth = 1.dp

/**
 * A single-choice control: exactly one option is selected, so choices such as "Sepi" and "Rame"
 * can never be active together (PRD P0-3).
 *
 * In the [SegmentedStyle.Accent] style the options share the width equally. When a label does not
 * fit its share (large font scale on a small phone), the options stack vertically instead, so a
 * word is never broken in the middle.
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
    val option: @Composable (T, Modifier) -> Unit = { value, optionModifier ->
        SegmentedOption(
            text = label(value),
            selected = value == selected,
            onClick = { onSelect(value) },
            style = style,
            modifier = optionModifier
        )
    }

    if (style == SegmentedStyle.Ink) {
        Row(
            modifier = modifier
                .container(colors.card, colors.divider, CircleShape)
                .selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(ContainerPadding)
        ) {
            options.forEach { option(it, Modifier) }
        }
        return
    }

    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val textMeasurer = rememberTextMeasurer()
        val labelStyle = BetahTheme.typography.label
        val density = LocalDensity.current
        val labels = options.map(label)
        val oneRow = remember(labels, labelStyle, density, constraints.maxWidth) {
            // Every option reserves room for the check, so selecting one never changes the layout.
            val extra = with(density) { (OptionPadding * 2 + CheckSize + CheckGap).roundToPx() }
            val widths = labels.map { text ->
                textMeasurer.measure(text, labelStyle, softWrap = false, maxLines = 1).size.width +
                    extra
            }
            val inset = with(density) { ((ContainerPadding + BorderWidth) * 2).roundToPx() }
            fitsInOneRow(
                optionWidths = widths,
                availableWidth = constraints.maxWidth - inset,
                spacing = with(density) { ContainerPadding.roundToPx() }
            )
        }
        if (oneRow) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .container(colors.card, colors.outline, CircleShape)
                    .selectableGroup(),
                horizontalArrangement = Arrangement.spacedBy(ContainerPadding)
            ) {
                options.forEach { option(it, Modifier.weight(1f)) }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .container(colors.card, colors.outline, MaterialTheme.shapes.large)
                    .selectableGroup()
            ) {
                options.forEach { option(it, Modifier.fillMaxWidth()) }
            }
        }
    }
}

/**
 * `true` when every option fits an equal share of [availableWidth], with [spacing] between the
 * options. All values are in pixels.
 */
internal fun fitsInOneRow(optionWidths: List<Int>, availableWidth: Int, spacing: Int): Boolean {
    if (optionWidths.isEmpty()) return true
    val share = (availableWidth - spacing * (optionWidths.size - 1)) / optionWidths.size
    return optionWidths.max() <= share
}

private fun Modifier.container(fill: Color, border: Color, shape: Shape): Modifier = this
    .background(fill, shape)
    .border(BorderWidth, border, shape)
    .padding(horizontal = ContainerPadding)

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
                .padding(horizontal = OptionPadding),
            horizontalArrangement = Arrangement.spacedBy(CheckGap, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (selected && style == SegmentedStyle.Accent) {
                Icon(
                    painter = painterResource(R.drawable.ic_check),
                    contentDescription = null,
                    tint = content,
                    modifier = Modifier.size(CheckSize)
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
