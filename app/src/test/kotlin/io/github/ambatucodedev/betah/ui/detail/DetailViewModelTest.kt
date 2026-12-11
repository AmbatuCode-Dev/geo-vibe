package io.github.ambatucodedev.betah.ui.detail

import io.github.ambatucodedev.betah.core.model.DataUnavailableException
import io.github.ambatucodedev.betah.core.model.GetPlaceDetail
import io.github.ambatucodedev.betah.core.model.PlaceDetail
import io.github.ambatucodedev.betah.core.model.SearchQuery
import io.github.ambatucodedev.betah.core.testing.FakeGetPlaceDetail
import io.github.ambatucodedev.betah.core.testing.SampleData
import io.github.ambatucodedev.betah.ui.search.MainDispatcherRule
import io.github.ambatucodedev.betah.ui.simulation.Simulation
import io.github.ambatucodedev.betah.ui.simulation.SimulationStore
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class DetailViewModelTest {

    @get:Rule
    val mainRule = MainDispatcherRule()

    private val store = SimulationStore()
    private val details = FakeGetPlaceDetail()
    private val placeId = SampleData.quietCafe.id

    /** The Detail query the way SearchViewModel builds it: the shown query under the store. */
    private val query: suspend () -> SearchQuery? = { store.state.value.applyTo(SampleData.query) }

    private fun viewModel(
        id: String = placeId,
        source: GetPlaceDetail = details,
        q: suspend () -> SearchQuery? = query
    ) = DetailViewModel(id, source, q, store)

    @Test
    fun loads() = runTest(mainRule.dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()
        val loaded = vm.uiState.value as DetailUiState.Loaded
        assertEquals(placeId, loaded.detail.place.id)
        assertFalse(loaded.offline)
    }

    @Test
    fun notFound() = runTest(mainRule.dispatcher) {
        val vm = viewModel(id = "hilang")
        advanceUntilIdle()
        assertEquals(DetailUiState.NotFound, vm.uiState.value)
    }

    @Test
    fun failedThenRetry() = runTest(mainRule.dispatcher) {
        val flaky = FlakyGetPlaceDetail(details)
        val vm = viewModel(source = flaky)
        advanceUntilIdle()
        assertEquals(DetailUiState.Failed, vm.uiState.value)

        flaky.broken = false
        vm.onRetry()
        advanceUntilIdle()
        assertTrue(vm.uiState.value is DetailUiState.Loaded)
    }

    @Test
    fun noQuery() = runTest(mainRule.dispatcher) {
        val vm = viewModel(q = { null })
        advanceUntilIdle()
        assertEquals(DetailUiState.NoQuery, vm.uiState.value)
    }

    @Test
    fun offlineFromQuery() = runTest(mainRule.dispatcher) {
        store.apply(Simulation(offline = true))
        val vm = viewModel()
        advanceUntilIdle()
        assertTrue((vm.uiState.value as DetailUiState.Loaded).offline)
    }

    @Test
    fun reloadsOnEveryStoreChangeIncludingReset() = runTest(mainRule.dispatcher) {
        viewModel()
        advanceUntilIdle()
        store.apply(Simulation(area = SampleData.rawamangun))
        advanceUntilIdle()
        store.reset()
        advanceUntilIdle()

        assertEquals(3, details.requests.size)
        assertEquals(SampleData.rawamangun.center, details.requests[1].second.location)
        assertEquals(SampleData.query.location, details.requests.last().second.location)
    }

    @Test
    fun latestSimulationWins() = runTest(mainRule.dispatcher) {
        val slow = SlowGetPlaceDetail(details)
        val vm = viewModel(source = slow)
        advanceUntilIdle()

        store.apply(Simulation(area = SampleData.rawamangun))
        runCurrent() // the load for Rawamangun is now waiting
        store.apply(Simulation(offline = true))
        advanceUntilIdle()

        val loaded = vm.uiState.value as DetailUiState.Loaded
        assertTrue(loaded.offline)
        assertEquals(SampleData.query.location, slow.completed.last().location)
        assertFalse(slow.completed.any { it.location == SampleData.rawamangun.center })
    }

    @Test
    fun storeChangeKeepsShownDetailWhileReloading() = runTest(mainRule.dispatcher) {
        val slow = SlowGetPlaceDetail(details)
        val vm = viewModel(source = slow)
        advanceUntilIdle()

        store.apply(Simulation(offline = true))
        runCurrent() // the reload is now waiting

        val shown = vm.uiState.value as DetailUiState.Loaded
        assertFalse(shown.offline)
        advanceUntilIdle()
        assertTrue((vm.uiState.value as DetailUiState.Loaded).offline)
    }

    @Test
    fun retryAfterFailureShowsLoading() = runTest(mainRule.dispatcher) {
        val flaky = FlakyGetPlaceDetail(details)
        val vm = viewModel(source = flaky)
        advanceUntilIdle()
        flaky.broken = false

        vm.onRetry()

        assertEquals(DetailUiState.Loading, vm.uiState.value)
    }

    private class FlakyGetPlaceDetail(private val real: GetPlaceDetail) : GetPlaceDetail {
        var broken = true

        override suspend fun invoke(placeId: String, query: SearchQuery): PlaceDetail? {
            if (broken) throw DataUnavailableException("bundle unreadable")
            return real(placeId, query)
        }
    }

    /** Waits before answering and records the queries it finished. */
    private class SlowGetPlaceDetail(private val real: GetPlaceDetail) : GetPlaceDetail {
        val completed = mutableListOf<SearchQuery>()

        override suspend fun invoke(placeId: String, query: SearchQuery): PlaceDetail? {
            delay(1_000)
            completed += query
            return real(placeId, query)
        }
    }
}
