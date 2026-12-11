package io.github.ambatucodedev.betah.ui.search

import androidx.compose.runtime.Composable
import io.github.ambatucodedev.betah.ui.component.BetahFontScalePreview
import io.github.ambatucodedev.betah.ui.component.BetahPreviews
import io.github.ambatucodedev.betah.ui.component.PreviewSurface
import io.github.ambatucodedev.betah.ui.format.priceFieldLabel

/** Quick budget choices. The budget filters by price; it says nothing about reviews. */
@Composable
fun PricePickerSheet(
    selected: PricePreset,
    onSelect: (PricePreset) -> Unit,
    onDismiss: () -> Unit
) {
    BetahSheet(onDismiss = onDismiss) {
        PricePickerContent(selected, onSelect = {
            onSelect(it)
            onDismiss()
        })
    }
}

@Composable
internal fun PricePickerContent(selected: PricePreset, onSelect: (PricePreset) -> Unit) {
    PickerList(title = "Budget per orang") {
        PricePreset.entries.forEach { price ->
            PickerRow(label = priceFieldLabel(price), selected = price == selected) {
                onSelect(price)
            }
        }
    }
}

@BetahPreviews
@Composable
private fun PricePickerPreview() {
    PreviewSurface { PricePickerContent(PricePreset.ALL, onSelect = {}) }
}

@BetahFontScalePreview
@Composable
private fun PricePickerFontScalePreview() {
    PreviewSurface { PricePickerContent(PricePreset.FROM_25K_TO_50K, onSelect = {}) }
}
