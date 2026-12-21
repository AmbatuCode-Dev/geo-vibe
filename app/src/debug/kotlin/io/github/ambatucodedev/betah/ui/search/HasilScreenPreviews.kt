package io.github.ambatucodedev.betah.ui.search

import androidx.compose.runtime.Composable
import io.github.ambatucodedev.betah.core.model.GeoPoint
import io.github.ambatucodedev.betah.core.model.RequestedAspect
import io.github.ambatucodedev.betah.core.model.SearchNotice
import io.github.ambatucodedev.betah.core.model.SearchOutcome
import io.github.ambatucodedev.betah.core.testing.SampleData
import io.github.ambatucodedev.betah.ui.component.BetahFontScalePreview
import io.github.ambatucodedev.betah.ui.component.BetahPreviews
import io.github.ambatucodedev.betah.ui.theme.BetahTheme

private val previewForm = SearchForm(
    text = "Tempat tenang buat kerja 3 jam, butuh colokan",
    chipAspects = setOf(RequestedAspect.POWER_OUTLET),
    crowd = Crowd.QUIET,
    price = PricePreset.FROM_25K_TO_50K,
    areaId = "tebet"
)

private val mixedResults = SampleData.results.copy(
    notices = setOf(SearchNotice.WEATHER_UNAVAILABLE)
)

private val noReviewResults = SearchOutcome.Results(
    places = SampleData.results.places.map {
        it.copy(score = null, isWeakMatch = false, aspects = emptyMap(), quote = null)
    },
    searchedAspects = SampleData.results.searchedAspects,
    notices = setOf(SearchNotice.NO_REVIEWS_NEARBY, SearchNotice.WEATHER_UNAVAILABLE)
)

@Composable
private fun HasilPreview(result: ResultState, offline: Boolean = false) {
    BetahTheme {
        HasilScreen(
            form = previewForm,
            result = result,
            areas = AreasState.Ready(SampleData.areas),
            selectedAreaId = "tebet",
            onBack = {},
            onOpenPlace = {},
            onSearchWithoutPrice = {},
            onRetrySearch = {},
            onSwitchArea = {},
            offline = offline
        )
    }
}

@BetahPreviews
@Composable
private fun HasilResultsPreview() {
    HasilPreview(ResultState.Done(mixedResults, previewForm))
}

@BetahPreviews
@Composable
private fun HasilClassifierNoticePreview() {
    HasilPreview(
        ResultState.Done(
            mixedResults.copy(
                notices = setOf(
                    SearchNotice.WEATHER_UNAVAILABLE,
                    SearchNotice.CLASSIFIER_UNAVAILABLE
                )
            ),
            previewForm
        )
    )
}

@BetahPreviews
@Composable
private fun HasilNoReviewsPreview() {
    HasilPreview(ResultState.Done(noReviewResults, previewForm))
}

@BetahPreviews
@Composable
private fun HasilNoResultsPricePreview() {
    HasilPreview(ResultState.Done(SearchOutcome.NoResults(withoutPriceFilter = true), previewForm))
}

@BetahPreviews
@Composable
private fun HasilNoResultsPreview() {
    HasilPreview(
        ResultState.Done(
            SearchOutcome.NoResults(withoutPriceFilter = false),
            previewForm.copy(price = PricePreset.ALL)
        )
    )
}

@BetahPreviews
@Composable
private fun HasilNothingNearbyPreview() {
    HasilPreview(
        ResultState.Done(
            SearchOutcome.NoResults(withoutPriceFilter = false),
            previewForm.copy(price = PricePreset.ALL, useGps = true),
            position = GeoPoint(lat = -7.8, lon = 110.4)
        )
    )
}

@BetahPreviews
@Composable
private fun HasilDataUnavailablePreview() {
    HasilPreview(ResultState.Done(SearchOutcome.DataUnavailable, previewForm))
}

@BetahPreviews
@Composable
private fun HasilLoadingPreview() {
    HasilPreview(ResultState.Loading)
}

@BetahFontScalePreview
@Composable
private fun HasilResultsFontScalePreview() {
    HasilResultsPreview()
}

@BetahFontScalePreview
@Composable
private fun HasilNoResultsFontScalePreview() {
    HasilNoResultsPricePreview()
}

@BetahPreviews
@Composable
private fun HasilOfflinePreview() {
    HasilPreview(ResultState.Done(mixedResults, previewForm), offline = true)
}
