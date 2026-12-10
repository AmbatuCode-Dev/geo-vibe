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
import io.github.ambatucodedev.betah.core.model.SearchQuery
import io.github.ambatucodedev.betah.ui.simulation.SimulationStore
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Loads one place for Detail and loads it again whenever the Simulation changes, so the numbers
 * always match the conditions in the ribbon.
 *
 * @param query The search to see the place from, read again on every load.
 */
class DetailViewModel(
    private val placeId: String,
    private val getPlaceDetail: GetPlaceDetail,
    private val query: suspend () -> SearchQuery?,
    simulation: SimulationStore
) : ViewModel() {

    private val state = MutableStateFlow<DetailUiState>(DetailUiState.Loading)
    val uiState: StateFlow<DetailUiState> = state.asStateFlow()

    private var loadJob: Job? = null

    init {
        viewModelScope.launch {
            // A loaded place stays on screen while it reloads, so the page keeps its scroll
            // instead of flashing skeletons on every Simulation change.
            simulation.state.collect { load(keepShown = true) }
        }
    }

    fun onRetry() = load(keepShown = false)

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
                        ?.let { DetailUiState.Loaded(it, q.offline) }
                        ?: DetailUiState.NotFound
                } catch (_: DataUnavailableException) {
                    DetailUiState.Failed
                }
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
                        simulation = container.simulationStore
                    )
                }
            }
    }
}
