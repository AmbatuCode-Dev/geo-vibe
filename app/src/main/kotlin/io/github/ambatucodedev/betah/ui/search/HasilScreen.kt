package io.github.ambatucodedev.betah.ui.search

import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.ambatucodedev.betah.R
import io.github.ambatucodedev.betah.core.model.GeoPoint
import io.github.ambatucodedev.betah.core.model.PlaceResult
import io.github.ambatucodedev.betah.core.model.RequestedAspect
import io.github.ambatucodedev.betah.core.model.SearchNotice
import io.github.ambatucodedev.betah.core.model.SearchOutcome
import io.github.ambatucodedev.betah.core.testing.SampleData
import io.github.ambatucodedev.betah.ui.component.BetahFontScalePreview
import io.github.ambatucodedev.betah.ui.component.BetahPreviews
import io.github.ambatucodedev.betah.ui.component.ResultCard
import io.github.ambatucodedev.betah.ui.component.focusRing
import io.github.ambatucodedev.betah.ui.component.pressedLayer
import io.github.ambatucodedev.betah.ui.format.resultsHeadline
import io.github.ambatucodedev.betah.ui.theme.BetahSpacing
import io.github.ambatucodedev.betah.ui.theme.BetahTheme

/** The results screen (Figma 98:182), list only. Stateless, like [CariScreen]. */
@Composable
fun HasilScreen(
    form: SearchForm,
    result: ResultState,
    areas: AreasState,
    selectedAreaId: String?,
    onBack: () -> Unit,
    onOpenPlace: (String) -> Unit,
    onSearchWithoutPrice: () -> Unit,
    onRetrySearch: () -> Unit,
    onSwitchArea: (String) -> Unit,
    modifier: Modifier = Modifier,
    offline: Boolean = false,
    locationSimulated: Boolean = false,
    onOpenSimulasi: () -> Unit = {},
    areaInsteadNote: String? = null
) {
    var showAreas by rememberSaveable { mutableStateOf(false) }
    // While Simulasi picks the location, an area pick would only be overridden.
    val changeArea = { if (locationSimulated) onOpenSimulasi() else showAreas = true }
    val areaNames = (areas as? AreasState.Ready)?.areas.orEmpty().map { it.name }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(BetahTheme.colors.paper)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        HasilTopBar(onBack = onBack)
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = BetahSpacing.pageMargin,
                end = BetahSpacing.pageMargin,
                top = BetahSpacing.sm,
                bottom = BetahSpacing.xl
            ),
            verticalArrangement = Arrangement.spacedBy(BetahSpacing.md)
        ) {
            if (offline) item { OfflineBanner() }
            if (areaInsteadNote != null) item { AreaInsteadBanner(areaInsteadNote) }
            when (result) {
                ResultState.Idle, ResultState.Loading -> loadingContent(form, onBack)

                is ResultState.Done -> when (val outcome = result.outcome) {
                    is SearchOutcome.Results -> resultsContent(
                        outcome = outcome,
                        form = result.form,
                        onEdit = onBack,
                        onOpenPlace = onOpenPlace,
                        onSwitchArea = changeArea
                    )

                    is SearchOutcome.NoResults ->
                        if (isNothingNearby(result, locationSimulated) && areaNames.isNotEmpty()) {
                            item {
                                QuerySummaryCard(result.form, result.form.requestedAspects, onBack)
                            }
                            item { NothingNearbyState(areaNames, changeArea, onBack) }
                        } else {
                            noResultsContent(
                                form = result.form,
                                withoutPriceFilter = outcome.withoutPriceFilter,
                                onSearchWithoutPrice = onSearchWithoutPrice,
                                onEdit = onBack
                            )
                        }

                    SearchOutcome.DataUnavailable -> item {
                        DataUnavailableState(onRetry = onRetrySearch, onBack = onBack)
                    }

                    // Only reachable when Hasil searched by itself after process death.
                    SearchOutcome.NoAspectDetected,
                    SearchOutcome.QueryTooLong,
                    SearchOutcome.ClassifierUnavailable -> noResultsContent(
                        form = result.form,
                        withoutPriceFilter = false,
                        onSearchWithoutPrice = onSearchWithoutPrice,
                        onEdit = onBack
                    )
                }
            }
        }
    }

    if (showAreas && areas is AreasState.Ready) {
        AreaPickerSheet(
            areas = areas.areas,
            selectedId = selectedAreaId,
            onSelect = onSwitchArea,
            onDismiss = { showAreas = false },
            onOpenSimulasi = onOpenSimulasi
        )
    }
}

private fun LazyListScope.loadingContent(form: SearchForm, onEdit: () -> Unit) {
    item { QuerySummaryCard(form, form.requestedAspects, onEdit) }
    item { LoadingMessage() }
    items(SKELETON_COUNT) { SkeletonCard() }
}

private fun LazyListScope.noResultsContent(
    form: SearchForm,
    withoutPriceFilter: Boolean,
    onSearchWithoutPrice: () -> Unit,
    onEdit: () -> Unit
) {
    item { QuerySummaryCard(form, form.requestedAspects, onEdit) }
    item { NoResultsState(form, withoutPriceFilter, onSearchWithoutPrice, onEdit) }
}

private fun LazyListScope.resultsContent(
    outcome: SearchOutcome.Results,
    form: SearchForm,
    onEdit: () -> Unit,
    onOpenPlace: (String) -> Unit,
    onSwitchArea: () -> Unit
) {
    val noReviews = SearchNotice.NO_REVIEWS_NEARBY in outcome.notices
    item { QuerySummaryCard(form, outcome.searchedAspects, onEdit) }
    if (noReviews) item { NoReviewsIntro(onSwitchArea) }
    item {
        Text(
            text = resultsHeadline(outcome.places, outcome.notices),
            style = BetahTheme.typography.headline,
            color = BetahTheme.colors.ink,
            modifier = Modifier
                .padding(top = BetahSpacing.sm)
                .semantics { heading() }
        )
    }
    if (!noReviews) {
        item {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(BetahSpacing.sm),
                contentPadding = PaddingValues(vertical = BetahSpacing.xs)
            ) {
                items(outcome.searchedAspects.sortedBy { it.ordinal }) { AspectPill(it) }
            }
        }
    }

    val ranked = outcome.places.mapIndexed { index, place -> index + 1 to place }
    val (strong, weak) = if (noReviews) {
        ranked to emptyList()
    } else {
        ranked.partition { (_, place) -> !place.isWeakMatch }
    }
    placeCards(strong, outcome, onOpenPlace)
    if (weak.isNotEmpty()) {
        item { WeakMatchDivider() }
        placeCards(weak, outcome, onOpenPlace)
    }
    if (noReviews) item { NoReviewsFootnote() }
    outcome.notices
        .filter { it != SearchNotice.NO_REVIEWS_NEARBY }
        .sortedBy { it.ordinal }
        .forEach { notice -> item { NoticeBanner(notice) } }
}

private fun LazyListScope.placeCards(
    places: List<Pair<Int, PlaceResult>>,
    outcome: SearchOutcome.Results,
    onOpenPlace: (String) -> Unit
) {
    itemsIndexed(places, key = { _, (_, place) -> place.id }) { _, (rank, place) ->
        ResultCard(
            rank = rank,
            place = place,
            searchedAspects = outcome.searchedAspects,
            onClick = { onOpenPlace(place.id) }
        )
    }
}

@Composable
private fun HasilTopBar(onBack: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = BetahSpacing.xs, vertical = BetahSpacing.xs),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(BetahSpacing.xs)
    ) {
        BackButton(onBack)
        Text(
            text = "Hasil",
            style = BetahTheme.typography.title,
            color = BetahTheme.colors.ink,
            modifier = Modifier.semantics { heading() }
        )
    }
}

/** Back arrow with a 48dp tap area. Also used by the placeholder Detail screen. */
@Composable
internal fun BackButton(onBack: () -> Unit) {
    val colors = BetahTheme.colors
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val focused by interactionSource.collectIsFocusedAsState()
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clickableNoRipple(interactionSource, Role.Button, onBack)
            .focusRing(focused, colors.amber, CircleShape)
            .pressedLayer(pressed, colors.ink, CircleShape)
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_arrow_back),
            contentDescription = "Kembali",
            tint = colors.ink,
            modifier = Modifier.size(24.dp)
        )
    }
}

private const val SKELETON_COUNT = 3

// Previews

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
