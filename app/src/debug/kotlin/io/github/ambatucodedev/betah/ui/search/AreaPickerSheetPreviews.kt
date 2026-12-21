package io.github.ambatucodedev.betah.ui.search

import androidx.compose.runtime.Composable
import io.github.ambatucodedev.betah.core.testing.SampleData
import io.github.ambatucodedev.betah.ui.component.BetahFontScalePreview
import io.github.ambatucodedev.betah.ui.component.BetahPreviews
import io.github.ambatucodedev.betah.ui.component.PreviewSurface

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
