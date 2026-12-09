package io.github.ambatucodedev.betah.ui.simulation

import io.github.ambatucodedev.betah.core.testing.FakeAreaSource
import io.github.ambatucodedev.betah.core.testing.SampleData
import io.github.ambatucodedev.betah.ui.search.AreasState
import io.github.ambatucodedev.betah.ui.search.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SimulasiViewModelTest {

    @get:Rule
    val mainRule = MainDispatcherRule()

    private val store = SimulationStore()
    private val areaSource = FakeAreaSource()

    private fun viewModel() = SimulasiViewModel(store, areaSource)

    @Test
    fun draftStartsFromStore() = runTest(mainRule.dispatcher) {
        store.apply(Simulation(offline = true))
        val vm = viewModel()
        assertTrue(vm.uiState.value.draft.offline)
    }

    @Test
    fun editsDoNotTouchStore() = runTest(mainRule.dispatcher) {
        val vm = viewModel()
        vm.onOffline(true)
        vm.onWeather(WeatherChoice.RAIN)
        assertEquals(Simulation(), store.state.value)
    }

    @Test
    fun applyWritesStore() = runTest(mainRule.dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()
        vm.onArea("rawamangun")
        vm.onApply()
        assertEquals(SampleData.rawamangun, store.state.value.area)
    }

    @Test
    fun applyBeforeAreasLoadKeepsTheStoredArea() = runTest(mainRule.dispatcher) {
        store.apply(Simulation(area = SampleData.rawamangun))
        val vm = viewModel()
        vm.onOffline(true)
        vm.onApply()
        assertEquals(SampleData.rawamangun, store.state.value.area)
        assertTrue(store.state.value.offline)
    }

    @Test
    fun resetClearsStore() = runTest(mainRule.dispatcher) {
        store.apply(Simulation(offline = true))
        val vm = viewModel()
        vm.onReset()
        assertEquals(Simulation(), store.state.value)
    }

    @Test
    fun areasFailThenRetry() = runTest(mainRule.dispatcher) {
        areaSource.unavailable = true
        val vm = viewModel()
        advanceUntilIdle()
        assertEquals(AreasState.Failed, vm.uiState.value.areas)

        areaSource.unavailable = false
        vm.onRetryAreas()
        advanceUntilIdle()
        assertEquals(AreasState.Ready(SampleData.areas), vm.uiState.value.areas)
    }
}
