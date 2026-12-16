package io.github.ambatucodedev.betah.ui.detail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import io.github.ambatucodedev.betah.BetahApplication
import io.github.ambatucodedev.betah.core.model.DataUnavailableException
import io.github.ambatucodedev.betah.core.model.GetPlaceDetail
import io.github.ambatucodedev.betah.core.model.PlaceDetail
import io.github.ambatucodedev.betah.core.model.SearchNotice
import io.github.ambatucodedev.betah.core.model.SearchQuery
import io.github.ambatucodedev.betah.core.model.UserReviews
import io.github.ambatucodedev.betah.core.model.Weather
import io.github.ambatucodedev.betah.core.model.WeatherSetting
import io.github.ambatucodedev.betah.core.model.WeatherSource
import io.github.ambatucodedev.betah.ui.simulation.SimulationStore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch

/**
 * Loads one place for Detail and loads it again whenever the Simulation changes, so the numbers
 * always match the conditions in the ribbon, and on [refresh].
 *
 * @param query The search to see the place from, read again on every load.
 * @param weatherSource The same cached source [getPlaceDetail] computes the trip risk with.
 */
class DetailViewModel(
    private val placeId: String,
    private val getPlaceDetail: GetPlaceDetail,
    private val query: suspend () -> SearchQuery?,
    simulation: SimulationStore,
    private val reviews: UserReviews,
    private val weatherSource: WeatherSource
) : ViewModel() {

    private val state = MutableStateFlow<DetailUiState>(DetailUiState.Loading)
    val uiState: StateFlow<DetailUiState> = state.asStateFlow()

    private var loadJob: Job? = null

    private val ownReviewState = MutableStateFlow<OwnReviewState>(OwnReviewState.Loading)

    /** The user's own review of this place, kept apart from the bundled data (PRD P1-5). */
    val ownReview: StateFlow<OwnReviewState> = ownReviewState.asStateFlow()

    private val reviewFailures = Channel<Unit>(Channel.BUFFERED)

    /** Emits once each time deleting the own review fails. */
    val reviewEvents: Flow<Unit> = reviewFailures.receiveAsFlow()

    private var reviewJob: Job? = null
    private var deleteJob: Job? = null

    init {
        viewModelScope.launch {
            // A loaded place stays on screen while it reloads, so the page keeps its scroll
            // instead of flashing skeletons on every Simulation change.
            simulation.state.collect { load(keepShown = true) }
        }
        refreshOwnReview()
    }

    fun onRetry() = load(keepShown = false)

    /**
     * Loads a shown place again, for example when the app comes back after hours: the weather, the
     * trip risk and the open state belong to now. Does nothing while a load is still running.
     */
    fun refresh() {
        if (state.value is DetailUiState.Loaded && loadJob?.isActive != true) load(keepShown = true)
    }

    /**
     * Reads the own review again, for example after Tulis Ulasan closes. A running delete is left
     * alone: it sets the state itself when it is done.
     */
    fun refreshOwnReview() {
        if (deleteJob?.isActive == true) return
        reviewJob?.cancel()
        // A shown review stays while it reloads, so the card does not blink.
        if (ownReviewState.value !is OwnReviewState.Present) {
            ownReviewState.value = OwnReviewState.Loading
        }
        reviewJob = viewModelScope.launch {
            ownReviewState.value = try {
                reviews.get(placeId)?.let { OwnReviewState.Present(it) } ?: OwnReviewState.None
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                OwnReviewState.Failed
            }
        }
    }

    fun onDeleteOwnReview() {
        if (deleteJob?.isActive == true) return
        reviewJob?.cancel()
        deleteJob = viewModelScope.launch {
            try {
                reviews.delete(placeId)
                ownReviewState.value = OwnReviewState.None
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                reviewFailures.send(Unit)
            }
        }
    }

    /** Starts a fresh load; an older one still running is dropped. */
    private fun load(keepShown: Boolean) {
        loadJob?.cancel()
        if (!keepShown || state.value !is DetailUiState.Loaded) state.value = DetailUiState.Loading
        loadJob = viewModelScope.launch {
            val q = query()
            state.value = if (q == null) {
                DetailUiState.NoQuery
            } else {
                try {
                    getPlaceDetail(placeId, q)
                        ?.let { DetailUiState.Loaded(it, q.offline, weatherFor(it, q)) }
                        ?: DetailUiState.NotFound
                } catch (_: DataUnavailableException) {
                    DetailUiState.Failed
                }
            }
        }
    }

    /** The weather behind the risk in [detail], or `null` when the risk was computed without it. */
    private suspend fun weatherFor(detail: PlaceDetail, query: SearchQuery): Weather? {
        if (SearchNotice.WEATHER_UNAVAILABLE in detail.notices) return null
        return when (val setting = query.weather) {
            is WeatherSetting.Fixed -> setting.weather

            WeatherSetting.Unavailable -> null

            WeatherSetting.Live -> try {
                weatherSource.current(query.location, allowNetwork = !query.offline)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                null
            }
        }
    }

    companion object {
        fun factory(placeId: String, query: suspend () -> SearchQuery?): ViewModelProvider.Factory =
            viewModelFactory {
                initializer {
                    val container = (this[APPLICATION_KEY] as BetahApplication).container
                    DetailViewModel(
                        placeId = placeId,
                        getPlaceDetail = container.getPlaceDetail,
                        query = query,
                        simulation = container.simulationStore,
                        reviews = container.userReviews,
                        weatherSource = container.weatherSource
                    )
                }
            }
    }
}
