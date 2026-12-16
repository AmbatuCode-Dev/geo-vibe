package io.github.ambatucodedev.betah.ui.search

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.ambatucodedev.betah.R
import io.github.ambatucodedev.betah.core.model.Area
import io.github.ambatucodedev.betah.core.testing.SampleData
import io.github.ambatucodedev.betah.ui.component.BetahFontScalePreview
import io.github.ambatucodedev.betah.ui.component.BetahPreviews
import io.github.ambatucodedev.betah.ui.component.PreviewSurface
import io.github.ambatucodedev.betah.ui.component.focusRing
import io.github.ambatucodedev.betah.ui.component.pressedLayer
import io.github.ambatucodedev.betah.ui.theme.BetahSize
import io.github.ambatucodedev.betah.ui.theme.BetahSpacing
import io.github.ambatucodedev.betah.ui.theme.BetahTheme

/**
 * Lets the user pick a pilot area as the search location (PRD P0-1), or their own position.
 *
 * @param location Adds the "Lokasimu sekarang" row on top (Figma 265:1332).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AreaPickerSheet(
    areas: List<Area>,
    selectedId: String?,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit,
    onOpenSimulasi: (() -> Unit)? = null,
    location: LocationChoice? = null
) {
    BetahSheet(onDismiss = onDismiss) {
        AreaPickerContent(
            areas = areas,
            selectedId = selectedId,
            onSelect = {
                onSelect(it)
                onDismiss()
            },
            onOpenSimulasi = onOpenSimulasi?.let { open ->
                {
                    onDismiss()
                    open()
                }
            },
            location = location?.copy(
                onSelect = {
                    onDismiss()
                    location.onSelect()
                }
            )
        )
    }
}

/**
 * The "Lokasimu sekarang" row.
 *
 * @property asksFirst Android will ask for the permission, and the row says so.
 */
data class LocationChoice(val selected: Boolean, val asksFirst: Boolean, val onSelect: () -> Unit)

/** @param onOpenSimulasi Adds an "Atur Simulasi" row under the areas (PRD 8: Cari → Simulasi). */
@Composable
internal fun AreaPickerContent(
    areas: List<Area>,
    selectedId: String?,
    onSelect: (String) -> Unit,
    onOpenSimulasi: (() -> Unit)? = null,
    location: LocationChoice? = null
) {
    PickerList(
        title = "Pilih area",
        footer = { if (onOpenSimulasi != null) SimulasiLinkRow(onOpenSimulasi) }
    ) {
        if (location != null) {
            PickerRow(
                label = "Lokasimu sekarang",
                selected = location.selected,
                note = if (location.asksFirst) "HP bakal minta izin lokasi dulu" else null,
                icon = R.drawable.ic_location_on,
                onClick = location.onSelect
            )
            HorizontalDivider(
                modifier = Modifier.padding(horizontal = BetahSpacing.pageMargin),
                color = BetahTheme.colors.divider
            )
        }
        areas.forEach { area ->
            PickerRow(label = area.name, selected = area.id == selectedId) { onSelect(area.id) }
        }
    }
}

@Composable
private fun SimulasiLinkRow(onClick: () -> Unit) {
    val colors = BetahTheme.colors
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val focused by interactionSource.collectIsFocusedAsState()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = PickerRowHeight)
            .clickableNoRipple(interactionSource, Role.Button, onClick)
            .focusRing(focused, colors.amber, RectangleShape)
            .pressedLayer(pressed, colors.ink, RectangleShape)
            .padding(horizontal = BetahSpacing.pageMargin, vertical = BetahSpacing.sm),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(BetahSpacing.md)
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_science),
            contentDescription = null,
            tint = colors.amberInk,
            modifier = Modifier.size(24.dp)
        )
        Text(
            text = "Atur Simulasi",
            style = BetahTheme.typography.label,
            color = colors.amberInk,
            modifier = Modifier.weight(1f)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun BetahSheet(onDismiss: () -> Unit, content: @Composable () -> Unit) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = BetahTheme.colors.card,
        contentColor = BetahTheme.colors.ink
    ) {
        content()
    }
}

@Composable
internal fun PickerList(
    title: String,
    footer: @Composable () -> Unit = {},
    rows: @Composable () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .padding(bottom = BetahSpacing.lg)
    ) {
        Text(
            text = title,
            style = BetahTheme.typography.title,
            color = BetahTheme.colors.ink,
            modifier = Modifier
                .padding(horizontal = BetahSpacing.pageMargin, vertical = BetahSpacing.sm)
                .semantics { heading() }
        )
        Column(Modifier.selectableGroup()) { rows() }
        footer()
    }
}

/** One choice in a picker sheet: 56dp tall, with a check mark (not only colour) when chosen. */
@Composable
internal fun PickerRow(
    label: String,
    selected: Boolean,
    note: String? = null,
    @DrawableRes icon: Int? = null,
    onClick: () -> Unit
) {
    val colors = BetahTheme.colors
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val focused by interactionSource.collectIsFocusedAsState()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = PickerRowHeight)
            .selectable(
                selected = selected,
                interactionSource = interactionSource,
                indication = null,
                role = Role.RadioButton,
                onClick = onClick
            )
            .focusRing(focused, colors.amber, RectangleShape)
            .background(if (selected) colors.amberSoft else colors.card)
            .pressedLayer(pressed, colors.ink, RectangleShape)
            .padding(horizontal = BetahSpacing.pageMargin, vertical = BetahSpacing.sm),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(BetahSpacing.md)
    ) {
        if (icon != null) {
            Icon(
                painter = painterResource(icon),
                contentDescription = null,
                tint = colors.amberInk,
                modifier = Modifier.size(24.dp)
            )
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(text = label, style = BetahTheme.typography.bodyLg, color = colors.ink)
            if (note != null) {
                Text(text = note, style = BetahTheme.typography.caption, color = colors.muted)
            }
        }
        if (selected) {
            Icon(
                painter = painterResource(R.drawable.ic_check),
                contentDescription = null,
                tint = colors.amberInk,
                modifier = Modifier.size(20.dp)
            )
        } else {
            Spacer(Modifier.size(20.dp))
        }
    }
}

private val PickerRowHeight = BetahSize.minTouchTarget + BetahSpacing.sm

@BetahPreviews
@Composable
private fun AreaPickerPreview() {
    PreviewSurface {
        AreaPickerContent(
            areas = SampleData.areas,
            selectedId = "tebet",
            onSelect = {},
            onOpenSimulasi = {},
            location = LocationChoice(selected = false, asksFirst = true, onSelect = {})
        )
    }
}

@BetahFontScalePreview
@Composable
private fun AreaPickerFontScalePreview() {
    PreviewSurface {
        AreaPickerContent(
            areas = SampleData.areas,
            selectedId = null,
            onSelect = {},
            location = LocationChoice(selected = true, asksFirst = false, onSelect = {})
        )
    }
}
