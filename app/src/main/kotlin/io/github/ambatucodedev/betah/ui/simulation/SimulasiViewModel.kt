package io.github.ambatucodedev.betah.ui.simulation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import io.github.ambatucodedev.betah.BetahApplication
import io.github.ambatucodedev.betah.core.model.AreaSource
import io.github.ambatucodedev.betah.core.model.DataUnavailableException
import io.github.ambatucodedev.betah.ui.search.AreasState
import java.time.LocalDateTime
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SimulasiUiState(val draft: SimulasiDraft, val areas: AreasState = AreasState.Loading)

/**
 * Edits a draft of the Simulation. Created per visit to the screen, so leaving without "Terapkan"
 * drops the draft.
 */
class SimulasiViewModel(private val store: SimulationStore, private val areaSource: AreaSource) :
    ViewModel() {

    private val state = MutableStateFlow(SimulasiUiState(store.state.value.toDraft()))
    val uiState: StateFlow<SimulasiUiState> = state.asStateFlow()

    init {
        loadAreas()
    }

    fun onArea(id: String?) = edit { copy(areaId = id) }

    fun onTime(time: LocalDateTime?) = edit { copy(time = time) }

    fun onWeather(choice: WeatherChoice) = edit { copy(weather = choice) }

    fun onRain(mm: Int) = edit { copy(rainMm = mm.coerceIn(MIN_RAIN_MM, MAX_RAIN_MM)) }

    fun onOffline(offline: Boolean) = edit { copy(offline = offline) }

    fun onRetryAreas() = loadAreas()

    /** Writes the draft right away, so the screen can close in the same tap. */
    fun onApply() {
        val known = (state.value.areas as? AreasState.Ready)?.areas
            ?: listOfNotNull(store.state.value.area)
        store.apply(state.value.draft.toSimulation(known))
    }

    fun onReset() = store.reset()

    private fun edit(change: SimulasiDraft.() -> SimulasiDraft) =
        state.update { it.copy(draft = it.draft.change()) }

    private fun loadAreas() {
        state.update { it.copy(areas = AreasState.Loading) }
        viewModelScope.launch {
            val areas = try {
                AreasState.Ready(areaSource.areas())
            } catch (_: DataUnavailableException) {
                AreasState.Failed
            }
            state.update { it.copy(areas = areas) }
        }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val container = (this[APPLICATION_KEY] as BetahApplication).container
                SimulasiViewModel(container.simulationStore, container.areaSource)
            }
        }
    }
}
