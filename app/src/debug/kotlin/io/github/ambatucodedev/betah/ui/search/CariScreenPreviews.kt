package io.github.ambatucodedev.betah.ui.search

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import io.github.ambatucodedev.betah.core.model.Area
import io.github.ambatucodedev.betah.core.model.RequestedAspect
import io.github.ambatucodedev.betah.core.testing.SampleData
import io.github.ambatucodedev.betah.ui.component.BetahFontScalePreview
import io.github.ambatucodedev.betah.ui.component.BetahPreviews
import io.github.ambatucodedev.betah.ui.theme.BetahTheme
import java.time.Instant

private val readyState = SearchUiState(
    form = SearchForm(areaId = "tebet"),
    areas = AreasState.Ready(SampleData.areas)
)

private val longText = "Aku mau cari tempat yang tenang buat ngerjain skripsi seharian dari pagi " +
    "sampai sore, kalau bisa ada colokan di tiap meja, wifi kencang, makanan berat, musholla, " +
    "parkir motor luas, dan nggak terlalu mahal ya"

@Composable
private fun CariPreview(state: SearchUiState, simulatedArea: Area? = null) {
    BetahTheme {
        CariScreen(
            state = state,
            onTextChange = {},
            onToggleAspect = {},
            onCrowdChange = {},
            onRadiusChange = {},
            onAreaSelect = {},
            onPriceChange = {},
            onRetryAreas = {},
            onSearch = {},
            simulatedArea = simulatedArea
        )
    }
}

@BetahPreviews
@Composable
private fun CariNormalPreview() {
    CariPreview(
        readyState.copy(
            form = readyState.form.copy(
                chipAspects = setOf(RequestedAspect.POWER_OUTLET),
                crowd = Crowd.QUIET,
                price = PricePreset.FROM_25K_TO_50K
            )
        )
    )
}

@BetahPreviews
@Composable
private fun CariAreasLoadingPreview() {
    CariPreview(SearchUiState())
}

@BetahPreviews
@Composable
private fun CariAreasFailedPreview() {
    CariPreview(SearchUiState(areas = AreasState.Failed))
}

@BetahPreviews
@Composable
private fun CariNoAspectPreview() {
    CariPreview(
        readyState.copy(
            form = readyState.form.copy(text = "pengen tempat yang enak aja deh"),
            cariError = CariError.NO_ASPECT
        )
    )
}

@BetahPreviews
@Composable
private fun CariTooLongPreview() {
    CariPreview(
        readyState.copy(
            form = readyState.form.copy(text = longText.take(196)),
            cariError = CariError.TOO_LONG
        )
    )
}

@BetahPreviews
@Composable
private fun CariOver200Preview() {
    CariPreview(readyState.copy(form = readyState.form.copy(text = longText + " banget sih")))
}

@BetahPreviews
@Composable
private fun CariClassifierPreview() {
    CariPreview(
        readyState.copy(
            form = readyState.form.copy(text = "Tempat tenang buat kerja 3 jam, butuh colokan"),
            cariError = CariError.CLASSIFIER_UNAVAILABLE
        )
    )
}

@BetahPreviews
@Composable
private fun CariSearchingPreview() {
    CariPreview(
        readyState.copy(form = readyState.form.copy(text = "sepi"), isSearchingFromCari = true)
    )
}

private val previewPosition = GpsState.Found(SampleData.tebet.center, Instant.EPOCH)

@BetahPreviews
@Composable
private fun CariLocatingPreview() {
    CariPreview(readyState.copy(gps = GpsState.Locating))
}

@BetahPreviews
@Composable
private fun CariLastKnownLocationPreview() {
    CariPreview(readyState.copy(gps = previewPosition.copy(isLastKnown = true)))
}

@BetahPreviews
@Composable
private fun CariLocationDeniedPreview() {
    CariPreview(readyState.copy(gps = GpsState.Failed(GpsFailure.DENIED_FOR_GOOD)))
}

@BetahFontScalePreview
@Composable
private fun CariLocationNotFoundFontScalePreview() {
    CariPreview(readyState.copy(gps = GpsState.Failed(GpsFailure.NOT_FOUND)))
}

@BetahFontScalePreview
@Composable
private fun CariFontScalePreview() {
    CariNormalPreview()
}

@BetahFontScalePreview
@Composable
private fun CariTooLongFontScalePreview() {
    CariTooLongPreview()
}

@Preview(name = "Layar penuh", heightDp = 1200)
@Composable
private fun CariFullHeightPreview() {
    CariNormalPreview()
}

@BetahPreviews
@Composable
private fun CariSimulatedPreview() {
    CariPreview(readyState, simulatedArea = SampleData.rawamangun)
}
