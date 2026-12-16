package io.github.ambatucodedev.betah.ui.search

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import io.github.ambatucodedev.betah.BetahApplication
import io.github.ambatucodedev.betah.core.model.Area
import io.github.ambatucodedev.betah.core.model.AreaSource
import io.github.ambatucodedev.betah.core.model.DataUnavailableException
import io.github.ambatucodedev.betah.core.model.GeoPoint
import io.github.ambatucodedev.betah.core.model.RequestedAspect
import io.github.ambatucodedev.betah.core.model.SearchOutcome
import io.github.ambatucodedev.betah.core.model.SearchPlaces
import io.github.ambatucodedev.betah.core.model.SearchQuery
import io.github.ambatucodedev.betah.location.DeviceLocationSource
import io.github.ambatucodedev.betah.ui.simulation.SimulationStore
import java.time.Clock
import java.time.LocalDateTime
import kotlin.math.roundToInt
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.json.Json

/** Holds the Cari form and the latest search for both Cari and Hasil. */
class SearchViewModel(
    private val savedState: SavedStateHandle,
    private val searchPlaces: SearchPlaces,
    private val areaSource: AreaSource,
    private val clock: Clock,
    private val simulation: SimulationStore,
    private val locationSource: DeviceLocationSource
) : ViewModel() {

    private val state = MutableStateFlow(SearchUiState(form = restoreForm()))
    val uiState: StateFlow<SearchUiState> = state.asStateFlow()

    private val navigation = Channel<Unit>(Channel.BUFFERED)

    /** Fires once per search from Cari that should open Hasil. */
    val navigateToHasil: Flow<Unit> = navigation.receiveAsFlow()

    private var areasJob: Job? = null
    private var searchJob: Job? = null
    private var locateJob: Job? = null

    /** The form of the search in flight, from Cari or Hasil; `null` when none is running. */
    private var searchingForm: SearchForm? = null

    init {
        loadAreas()
        // After process death only the choice is back; the position is asked for again.
        if (state.value.form.useGps) onUseLocation()
        // Results on screen, or on their way, were computed for the old conditions: search again.
        viewModelScope.launch {
            simulation.state.drop(1).collect {
                val inFlight = searchingForm
                val result = state.value.result
                when {
                    state.value.isSearchingFromCari && inFlight != null -> searchFromCari(inFlight)

                    result is ResultState.Done || result == ResultState.Loading ->
                        searchFromHasil(shownForm())
                }
            }
        }
    }

    fun onTextChange(text: String) = updateForm(clearError = { true }) { copy(text = text) }

    fun onToggleAspect(aspect: RequestedAspect) = updateForm(clearError = ::isAspectError) {
        copy(
            chipAspects = if (aspect in
                chipAspects
            ) {
                chipAspects - aspect
            } else {
                chipAspects + aspect
            }
        )
    }

    fun onCrowdChange(crowd: Crowd) = updateForm(clearError = ::isAspectError) {
        copy(crowd = crowd)
    }

    fun onRadiusChange(km: Double) {
        val steps = (km / SearchForm.RADIUS_STEP_KM).roundToInt()
        val snapped = (steps * SearchForm.RADIUS_STEP_KM)
            .coerceIn(SearchForm.MIN_RADIUS_KM, SearchForm.MAX_RADIUS_KM)
        updateForm { copy(radiusKm = snapped) }
    }

    fun onAreaSelect(areaId: String) {
        locateJob?.cancel()
        setGps(GpsState.Off) { copy(areaId = areaId) }
    }

    fun isLocationAllowed(): Boolean = locationSource.isAllowed()

    /** Searches from the phone's position. The permission dialog comes first, from the screen. */
    fun onUseLocation() {
        locateJob?.cancel()
        if (!locationSource.isAllowed()) {
            setGps(GpsState.Failed(GpsFailure.DENIED))
            return
        }
        val held = (state.value.gps as? GpsState.Found)?.point
        setGps(GpsState.Locating)
        locateJob = viewModelScope.launch {
            val current = currentPosition()
            val point = current ?: locationSource.lastKnown() ?: held
            setGps(
                if (point == null) {
                    GpsState.Failed(GpsFailure.NOT_FOUND)
                } else {
                    GpsState.Found(point, clock.instant(), isLastKnown = current == null)
                }
            )
        }
    }

    /** @param canAskAgain Whether Android would still show the dialog after a refusal. */
    fun onPermissionResult(canAskAgain: Boolean) {
        if (locationSource.isAllowed()) {
            onUseLocation()
        } else {
            locateJob?.cancel()
            setGps(
                GpsState.Failed(
                    if (canAskAgain) GpsFailure.DENIED else GpsFailure.DENIED_FOR_GOOD
                )
            )
        }
    }

    /** Back from the phone's settings with the permission on: go on with what the user wanted. */
    fun onCariShown() {
        val failure = (state.value.gps as? GpsState.Failed)?.reason
        val wasDenied = failure == GpsFailure.DENIED || failure == GpsFailure.DENIED_FOR_GOOD
        if (wasDenied && locationSource.isAllowed()) onUseLocation()
    }

    fun onPriceChange(price: PricePreset) = updateForm { copy(price = price) }

    fun onRetryAreas() = loadAreas()

    fun onSearch() {
        val current = state.value
        val area = current.selectedArea
        if (!current.canSubmit || area == null) return
        searchFromCari(current.form)
    }

    private fun searchFromCari(form: SearchForm) {
        state.update { it.copy(isSearchingFromCari = true, cariError = null) }
        searchJob?.cancel()
        searchingForm = form
        searchJob = viewModelScope.launch {
            val area = awaitArea(form.areaId)
            val outcome = if (area == null) {
                SearchOutcome.DataUnavailable
            } else {
                searchPlaces(buildQuery(form, area))
            }
            searchingForm = null
            val error = outcome.toCariError()
            state.update {
                if (error != null) {
                    it.copy(isSearchingFromCari = false, cariError = error)
                } else {
                    it.copy(isSearchingFromCari = false, result = ResultState.Done(outcome, form))
                }
            }
            if (error == null) navigation.send(Unit)
        }
    }

    /** Hasil without a result (after process death) searches again from the saved form. */
    fun onHasilShown() {
        if (state.value.result == ResultState.Idle) searchFromHasil(state.value.form)
    }

    fun onSearchWithoutPrice() {
        val shown = shownForm()
        updateForm { copy(price = PricePreset.ALL) }
        searchFromHasil(shown.copy(price = PricePreset.ALL))
    }

    fun onRetrySearch() = searchFromHasil(shownForm())

    /**
     * The query for Detail: the form behind the results on screen, under the current Simulation.
     * Waits for the area list, so it also works right after process death. `null` when that form
     * cannot be searched or no area is available.
     */
    suspend fun detailQuery(): SearchQuery? {
        val form = shownForm()
        if (!form.canSubmit) return null
        val area = awaitArea(form.areaId) ?: return null
        return buildQuery(form, area)
    }

    private fun buildQuery(form: SearchForm, area: Area): SearchQuery =
        simulation.state.value.applyTo(form.toQuery(area, LocalDateTime.now(clock)))

    /**
     * The form behind the results on screen, or the one being searched for them. The live form
     * may have been edited since.
     */
    private fun shownForm(): SearchForm = when (val result = state.value.result) {
        is ResultState.Done -> result.form
        ResultState.Loading -> searchingForm ?: state.value.form
        ResultState.Idle -> state.value.form
    }

    private fun searchFromHasil(form: SearchForm) {
        searchJob?.cancel()
        state.update { it.copy(result = ResultState.Loading, isSearchingFromCari = false) }
        searchingForm = form
        searchJob = viewModelScope.launch {
            val outcome = if (!form.canSubmit) {
                // Only a restored form can get here; SearchQuery would throw on it.
                SearchOutcome.NoResults(withoutPriceFilter = false)
            } else {
                val area = awaitArea(form.areaId)
                if (area == null) {
                    SearchOutcome.DataUnavailable
                } else {
                    searchPlaces(buildQuery(form, area))
                }
            }
            searchingForm = null
            state.update { it.copy(result = ResultState.Done(outcome, form)) }
        }
    }

    /** The form's own area when it is still listed, else the current one. */
    private suspend fun awaitArea(areaId: String?): Area? {
        areasJob?.join()
        if (state.value.areas !is AreasState.Ready) {
            loadAreas()
            areasJob?.join()
        }
        val areas = (state.value.areas as? AreasState.Ready)?.areas.orEmpty()
        return areas.firstOrNull { it.id == areaId } ?: state.value.selectedArea
    }

    private fun loadAreas() {
        state.update { it.copy(areas = AreasState.Loading) }
        areasJob = viewModelScope.launch {
            val areas = try {
                AreasState.Ready(areaSource.areas())
            } catch (_: DataUnavailableException) {
                AreasState.Failed
            }
            state.update { it.copy(areas = areas) }
            if (areas is AreasState.Ready) {
                val savedId = state.value.form.areaId
                if (areas.areas.none { it.id == savedId }) {
                    areas.areas.firstOrNull()?.let { first ->
                        updateForm { copy(areaId = first.id) }
                    }
                }
            }
        }
    }

    private suspend fun currentPosition(): GeoPoint? =
        withTimeoutOrNull(LOCATE_TIMEOUT_MS) { locationSource.current() }

    /** Keeps [SearchForm.useGps] in step: on only while there is, or may soon be, a position. */
    private fun setGps(gps: GpsState, change: SearchForm.() -> SearchForm = { this }) {
        state.update { it.copy(gps = gps) }
        updateForm {
            change().copy(useGps = gps == GpsState.Locating || gps is GpsState.Found)
        }
    }

    private fun updateForm(
        clearError: (CariError) -> Boolean = { false },
        change: SearchForm.() -> SearchForm
    ) {
        state.update { current ->
            val error = current.cariError?.takeUnless(clearError)
            current.copy(form = current.form.change(), cariError = error)
        }
        savedState[FORM_KEY] = Json.encodeToString(state.value.form)
    }

    private fun restoreForm(): SearchForm = savedState.get<String>(FORM_KEY)?.let { stored ->
        runCatching { Json.decodeFromString<SearchForm>(stored) }.getOrNull()
    } ?: SearchForm()

    companion object {
        const val FORM_KEY = "form"
        private const val LOCATE_TIMEOUT_MS = 10_000L

        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val container = (this[APPLICATION_KEY] as BetahApplication).container
                SearchViewModel(
                    savedState = createSavedStateHandle(),
                    searchPlaces = container.searchPlaces,
                    areaSource = container.areaSource,
                    clock = Clock.systemDefaultZone(),
                    simulation = container.simulationStore,
                    locationSource = container.locationSource
                )
            }
        }
    }
}

private fun isAspectError(error: CariError): Boolean =
    error == CariError.NO_ASPECT || error == CariError.CLASSIFIER_UNAVAILABLE

private fun SearchOutcome.toCariError(): CariError? = when (this) {
    SearchOutcome.NoAspectDetected -> CariError.NO_ASPECT
    SearchOutcome.QueryTooLong -> CariError.TOO_LONG
    SearchOutcome.ClassifierUnavailable -> CariError.CLASSIFIER_UNAVAILABLE
    is SearchOutcome.Results, is SearchOutcome.NoResults, SearchOutcome.DataUnavailable -> null
}
