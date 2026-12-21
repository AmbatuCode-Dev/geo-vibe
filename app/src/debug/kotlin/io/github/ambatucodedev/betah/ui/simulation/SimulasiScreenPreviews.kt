package io.github.ambatucodedev.betah.ui.simulation

import androidx.compose.runtime.Composable
import io.github.ambatucodedev.betah.core.testing.SampleData
import io.github.ambatucodedev.betah.ui.component.BetahFontScalePreview
import io.github.ambatucodedev.betah.ui.component.BetahPreviews
import io.github.ambatucodedev.betah.ui.search.AreasState
import io.github.ambatucodedev.betah.ui.theme.BetahTheme
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

@Composable
private fun SimulasiPreview(state: SimulasiUiState) {
    BetahTheme {
        SimulasiScreen(state, {}, {}, {}, {}, {}, {}, {}, {}, {})
    }
}

private val filled = SimulasiUiState(
    draft = SimulasiDraft(
        areaId = "tebet",
        time = LocalDateTime.of(LocalDate.of(2026, 12, 12), LocalTime.of(14, 0)),
        weather = WeatherChoice.RAIN,
        offline = true
    ),
    areas = AreasState.Ready(SampleData.areas)
)

@BetahPreviews
@Composable
private fun SimulasiDefaultPreview() =
    SimulasiPreview(SimulasiUiState(SimulasiDraft(), AreasState.Ready(SampleData.areas)))

@BetahPreviews
@Composable
private fun SimulasiFilledPreview() = SimulasiPreview(filled)

@BetahPreviews
@Composable
private fun SimulasiAreasLoadingPreview() = SimulasiPreview(SimulasiUiState(SimulasiDraft()))

@BetahPreviews
@Composable
private fun SimulasiAreasFailedPreview() =
    SimulasiPreview(SimulasiUiState(SimulasiDraft(), AreasState.Failed))

@BetahFontScalePreview
@Composable
private fun SimulasiFontScalePreview() = SimulasiPreview(filled)
