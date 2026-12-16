package io.github.ambatucodedev.betah.ui.detail

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import io.github.ambatucodedev.betah.R
import io.github.ambatucodedev.betah.core.model.Aspect
import io.github.ambatucodedev.betah.core.model.AspectCount
import io.github.ambatucodedev.betah.core.model.AspectPrediction
import io.github.ambatucodedev.betah.core.model.OpenState
import io.github.ambatucodedev.betah.core.model.PlaceDetail
import io.github.ambatucodedev.betah.core.model.PlaceResult
import io.github.ambatucodedev.betah.core.model.ReviewSentence
import io.github.ambatucodedev.betah.core.model.SearchNotice
import io.github.ambatucodedev.betah.core.model.SentimentLabel
import io.github.ambatucodedev.betah.core.model.UserReview
import io.github.ambatucodedev.betah.core.model.Weather
import io.github.ambatucodedev.betah.core.testing.SampleData
import io.github.ambatucodedev.betah.ui.component.BetahFontScalePreview
import io.github.ambatucodedev.betah.ui.component.BetahPreviews
import io.github.ambatucodedev.betah.ui.component.BetahPrimaryButton
import io.github.ambatucodedev.betah.ui.component.SampleTag
import io.github.ambatucodedev.betah.ui.format.DETAIL_ASPECTS
import io.github.ambatucodedev.betah.ui.format.distanceFromYou
import io.github.ambatucodedev.betah.ui.format.openStateLabel
import io.github.ambatucodedev.betah.ui.search.AreaInsteadBanner
import io.github.ambatucodedev.betah.ui.search.BackButton
import io.github.ambatucodedev.betah.ui.search.NoticeBanner
import io.github.ambatucodedev.betah.ui.search.SecondaryButton
import io.github.ambatucodedev.betah.ui.search.SkeletonCard
import io.github.ambatucodedev.betah.ui.search.StateMessage
import io.github.ambatucodedev.betah.ui.simulation.SUNNY
import io.github.ambatucodedev.betah.ui.theme.BetahSpacing
import io.github.ambatucodedev.betah.ui.theme.BetahTheme
import java.time.Instant
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.launch

/**
 * The Detail screen (Figma "Detail", PRD P0-7): five aspects with their review counts, a real
 * quote, and the route button.
 *
 * @param onOpenRoute Opens Maps; returns `false` when nothing could open it.
 */
@Composable
fun DetailScreen(
    state: DetailUiState,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onOpenSimulasi: () -> Unit,
    onOpenRoute: (PlaceResult) -> Boolean,
    ownReview: OwnReviewState,
    onWriteReview: () -> Unit,
    onDeleteOwnReview: () -> Unit,
    reviewDeleteFailed: Flow<Unit>,
    modifier: Modifier = Modifier,
    areaInsteadNote: String? = null
) {
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val say: (String) -> Unit = { message -> scope.launch { snackbar.showSnackbar(message) } }
    LaunchedEffect(reviewDeleteFailed) {
        reviewDeleteFailed.collect { snackbar.showSnackbar("Ulasan belum terhapus. Coba lagi.") }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(BetahTheme.colors.paper)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        Column(Modifier.fillMaxSize()) {
            Row(Modifier.padding(BetahSpacing.xs)) { BackButton(onBack) }
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(
                        start = BetahSpacing.pageMargin,
                        end = BetahSpacing.pageMargin,
                        bottom = BetahSpacing.xl
                    ),
                verticalArrangement = Arrangement.spacedBy(BetahSpacing.lg)
            ) {
                when (state) {
                    DetailUiState.Loading, DetailUiState.NoQuery ->
                        repeat(SKELETON_COUNT) { SkeletonCard() }

                    DetailUiState.NotFound -> StateMessage(
                        title = "Tempat ini sudah tidak ada di data",
                        body = "Mungkin datanya sudah diperbarui. Kembali dan pilih tempat lain."
                    ) {
                        SecondaryButton(text = "Kembali", onClick = onBack)
                    }

                    DetailUiState.Failed -> StateMessage(
                        eyebrow = "Data rusak",
                        title = "Data tempat gagal dimuat",
                        body = "Data di dalam aplikasi tidak bisa dibaca. Muat ulang dulu."
                    ) {
                        BetahPrimaryButton(
                            text = "Muat ulang",
                            onClick = onRetry,
                            modifier = Modifier.fillMaxWidth()
                        )
                        SecondaryButton(text = "Kembali", onClick = onBack)
                    }

                    is DetailUiState.Loaded -> LoadedContent(
                        detail = state.detail,
                        areaInsteadNote = areaInsteadNote,
                        offline = state.offline,
                        weather = state.weather,
                        onOpenSimulasi = onOpenSimulasi,
                        ownReview = ownReview,
                        onWriteReview = onWriteReview,
                        onDeleteOwnReview = onDeleteOwnReview,
                        onRoute = { place ->
                            when (routeState(place.isSample, state.offline)) {
                                RouteState.SAMPLE -> Unit

                                RouteState.OFFLINE ->
                                    say("Rute belum bisa dibuka. Sambungkan internet dulu.")

                                RouteState.ENABLED ->
                                    if (!onOpenRoute(place)) say("Rute belum bisa dibuka.")
                            }
                        }
                    )
                }
            }
        }
        SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter))
    }
}

@Composable
private fun LoadedContent(
    detail: PlaceDetail,
    areaInsteadNote: String?,
    offline: Boolean,
    weather: Weather?,
    onOpenSimulasi: () -> Unit,
    onRoute: (PlaceResult) -> Unit,
    ownReview: OwnReviewState,
    onWriteReview: () -> Unit,
    onDeleteOwnReview: () -> Unit
) {
    val place = detail.place
    val colors = BetahTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(BetahSpacing.xs)) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(BetahSpacing.sm),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (place.isSample) SampleTag()
            Text(
                text = openStateLabel(place.openState),
                style = BetahTheme.typography.caption,
                color = if (place.openState == OpenState.OPEN) colors.positive else colors.muted
            )
        }
        Text(
            text = place.name,
            style = BetahTheme.typography.display,
            color = colors.ink,
            modifier = Modifier.semantics { heading() }
        )
        Text(
            text = distanceFromYou(place.distanceKm),
            style = BetahTheme.typography.body,
            color = colors.muted
        )
    }
    // Right below the distance: that is measured from the area now.
    if (areaInsteadNote != null) AreaInsteadBanner(areaInsteadNote)
    PriceCard(place.priceRange, place.priceCheckedAt)
    TravelAdviceCard(
        place = place,
        weather = weather,
        weatherKnown = SearchNotice.WEATHER_UNAVAILABLE !in detail.notices
    )
    detailBanners(detail.notices).forEach { NoticeBanner(it) }

    Column(
        modifier = Modifier.padding(top = BetahSpacing.sm),
        verticalArrangement = Arrangement.spacedBy(BetahSpacing.xs)
    ) {
        Text(
            text = "Kata ulasan",
            style = BetahTheme.typography.headline,
            color = colors.ink,
            modifier = Modifier.semantics { heading() }
        )
        Text(
            text = "Hijau terisi = ulasan positif · kotak kosong merah = ulasan negatif. " +
                "Bentuknya beda, jadi tetap terbaca tanpa warna.",
            style = BetahTheme.typography.caption,
            color = colors.muted
        )
    }
    DETAIL_ASPECTS.forEach { aspect ->
        AspectCard(aspect, place.aspects[aspect] ?: AspectCount(0, 0))
    }

    bigQuoteOf(place, detail.quotes, DETAIL_ASPECTS)?.let { quote ->
        Box(Modifier.padding(vertical = BetahSpacing.sm)) { BigQuote(quote, place.isSample) }
    }
    OwnReviewSection(ownReview, onWriteReview = onWriteReview, onDelete = onDeleteOwnReview)

    when (routeState(place.isSample, offline)) {
        RouteState.SAMPLE -> {
            SampleRouteNote()
            OutlineIconButton(
                text = "Buka rute di Maps",
                icon = R.drawable.ic_directions,
                onClick = null
            )
        }

        RouteState.OFFLINE -> OutlineIconButton(
            text = "Buka rute di Maps",
            icon = R.drawable.ic_directions,
            onClick = { onRoute(place) },
            looksDisabled = true,
            stateText = "Butuh internet"
        )

        RouteState.ENABLED -> OutlineIconButton(
            text = "Buka rute di Maps",
            icon = R.drawable.ic_directions,
            onClick = { onRoute(place) }
        )
    }
    OutlineIconButton(
        text = "Coba di Simulasi",
        icon = R.drawable.ic_science,
        onClick = onOpenSimulasi
    )
}

private const val SKELETON_COUNT = 3

// Previews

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
