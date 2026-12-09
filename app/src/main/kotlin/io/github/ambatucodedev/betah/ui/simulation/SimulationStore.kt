package io.github.ambatucodedev.betah.ui.simulation

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * The one Simulation every screen reads. It lives in memory only, so it is off again after the
 * process ends; PRD P0-8 wants Simulation off by default.
 */
class SimulationStore {
    private val current = MutableStateFlow(Simulation())
    val state: StateFlow<Simulation> = current.asStateFlow()

    fun apply(simulation: Simulation) {
        current.value = simulation
    }

    fun reset() {
        current.value = Simulation()
    }
}
