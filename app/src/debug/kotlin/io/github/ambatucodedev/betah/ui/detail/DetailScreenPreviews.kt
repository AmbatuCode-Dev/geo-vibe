package io.github.ambatucodedev.betah.ui.detail

import androidx.compose.runtime.Composable
import io.github.ambatucodedev.betah.core.model.Aspect
import io.github.ambatucodedev.betah.core.model.AspectCount
import io.github.ambatucodedev.betah.core.model.AspectPrediction
import io.github.ambatucodedev.betah.core.model.PlaceDetail
import io.github.ambatucodedev.betah.core.model.ReviewSentence
import io.github.ambatucodedev.betah.core.model.SearchNotice
import io.github.ambatucodedev.betah.core.model.SentimentLabel
import io.github.ambatucodedev.betah.core.model.UserReview
import io.github.ambatucodedev.betah.core.testing.SampleData
import io.github.ambatucodedev.betah.ui.component.BetahFontScalePreview
import io.github.ambatucodedev.betah.ui.component.BetahPreviews
import io.github.ambatucodedev.betah.ui.simulation.SUNNY
import io.github.ambatucodedev.betah.ui.theme.BetahTheme
import java.time.Instant
import kotlinx.coroutines.flow.emptyFlow

private val sampleDetail = PlaceDetail(
    place = SampleData.quietCafe,
    quotes = emptyMap(),
    userReview = null
)

private val realPlace = SampleData.quietCafe.copy(
    isSample = false,
    quote = null,
    priceCheckedAt = null,
    aspects = SampleData.quietCafe.aspects + (Aspect.WIFI to AspectCount(14, 6))
)

@Composable
private fun DetailPreview(state: DetailUiState, ownReview: OwnReviewState = OwnReviewState.None) {
    BetahTheme {
        DetailScreen(
            state,
            onBack = {},
            onRetry = {},
            onOpenSimulasi = {},
            onOpenRoute = { true },
            ownReview = ownReview,
            onWriteReview = {},
            onDeleteOwnReview = {},
            reviewDeleteFailed = emptyFlow()
        )
    }
}

private val previewOwnReview = UserReview(
    placeId = "kopi-teduh",
    text = "Colokan ada di tiap meja. Wifinya lambat pas sore. Tempatnya sepi, enak buat fokus.",
    sentences = listOf(
        ReviewSentence(
            "Colokan ada di tiap meja.",
            mapOf(Aspect.POWER_OUTLET to AspectPrediction(SentimentLabel.POSITIVE, 0.9f))
        ),
        ReviewSentence(
            "Wifinya lambat pas sore.",
            mapOf(Aspect.WIFI to AspectPrediction(SentimentLabel.NEGATIVE, 0.9f))
        ),
        ReviewSentence(
            "Tempatnya sepi, enak buat fokus.",
            mapOf(Aspect.CROWD to AspectPrediction(SentimentLabel.NEGATIVE, 0.6f)),
            corrected = mapOf(Aspect.CROWD to SentimentLabel.POSITIVE)
        )
    ),
    modelVersion = "preview",
    savedAt = Instant.parse("2026-12-02T03:00:00Z")
)

@BetahPreviews
@Composable
private fun DetailOwnReviewPreview() = DetailPreview(
    DetailUiState.Loaded(sampleDetail, false, SUNNY),
    OwnReviewState.Present(previewOwnReview)
)

@BetahPreviews
@Composable
private fun DetailSamplePreview() = DetailPreview(DetailUiState.Loaded(sampleDetail, false, SUNNY))

@BetahPreviews
@Composable
private fun DetailRealOnlinePreview() = DetailPreview(
    DetailUiState.Loaded(
        PlaceDetail(realPlace, mapOf(Aspect.CROWD to "Sore agak ramai."), null),
        offline = false,
        weather = SUNNY
    )
)

@BetahPreviews
@Composable
private fun DetailRealOfflinePreview() = DetailPreview(
    DetailUiState.Loaded(
        PlaceDetail(
            realPlace.copy(priceRange = null),
            emptyMap(),
            null,
            setOf(SearchNotice.WEATHER_UNAVAILABLE)
        ),
        offline = true
    )
)

@BetahPreviews
@Composable
private fun DetailLoadingPreview() = DetailPreview(DetailUiState.Loading)

@BetahPreviews
@Composable
private fun DetailNotFoundPreview() = DetailPreview(DetailUiState.NotFound)

@BetahPreviews
@Composable
private fun DetailFailedPreview() = DetailPreview(DetailUiState.Failed)

@BetahFontScalePreview
@Composable
private fun DetailFontScalePreview() =
    DetailPreview(DetailUiState.Loaded(sampleDetail, false, SUNNY))
