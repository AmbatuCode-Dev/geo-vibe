package io.github.ambatucodedev.betah.ui.search

import androidx.lifecycle.SavedStateHandle
import io.github.ambatucodedev.betah.core.model.RequestedAspect
import io.github.ambatucodedev.betah.core.model.SearchOutcome
import io.github.ambatucodedev.betah.core.model.SearchPlaces
import io.github.ambatucodedev.betah.core.model.SearchQuery
import io.github.ambatucodedev.betah.core.testing.FakeAreaSource
import io.github.ambatucodedev.betah.core.testing.FakeSearchPlaces
import io.github.ambatucodedev.betah.core.testing.SampleData
import io.github.ambatucodedev.betah.location.FakeDeviceLocationSource
import io.github.ambatucodedev.betah.ui.simulation.Simulation
import io.github.ambatucodedev.betah.ui.simulation.SimulationStore
import java.time.Clock
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SearchViewModelTest {

    @get:Rule
    val mainRule = MainDispatcherRule()

    private val clock = Clock.fixed(
        Instant.parse("2026-12-09T07:00:00Z"),
        ZoneId.of("Asia/Jakarta")
    )
    private val searchPlaces = FakeSearchPlaces()
    private val areaSource = FakeAreaSource()

    private fun savedWith(form: SearchForm) =
        SavedStateHandle(mapOf(SearchViewModel.FORM_KEY to Json.encodeToString(form)))

    private val store = SimulationStore()
    private val phone = FakeDeviceLocationSource()

    private fun viewModel(saved: SavedStateHandle = SavedStateHandle()) =
        SearchViewModel(saved, searchPlaces, areaSource, clock, store, phone)

    /** Collects navigation events for the rest of the test. */
    private fun TestScope.events(vm: SearchViewModel): List<Unit> {
        val received = mutableListOf<Unit>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            vm.navigateToHasil.collect { received += it }
        }
        return received
    }

    private val SearchViewModel.state get() = uiState.value

    @Test
    fun defaultsToFirstArea() = runTest(mainRule.dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()
        assertEquals(SampleData.tebet, vm.state.selectedArea)
        assertEquals("tebet", vm.state.form.areaId)
    }

    @Test
    fun unknownSavedAreaFallsBackToFirst() = runTest(mainRule.dispatcher) {
        val vm = viewModel(savedWith(SearchForm(areaId = "hilang")))
        advanceUntilIdle()
        assertEquals(SampleData.tebet, vm.state.selectedArea)
    }

    @Test
    fun areasFailed() = runTest(mainRule.dispatcher) {
        areaSource.unavailable = true
        val vm = viewModel()
        vm.onTextChange("sepi")
        advanceUntilIdle()
        assertEquals(AreasState.Failed, vm.state.areas)
        assertFalse(vm.state.canSubmit)

        areaSource.unavailable = false
        vm.onRetryAreas()
        advanceUntilIdle()
        assertEquals(AreasState.Ready(SampleData.areas), vm.state.areas)
        assertTrue(vm.state.canSubmit)
    }

    @Test
    fun searchSendsMappedQuery() = runTest(mainRule.dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()
        vm.onTextChange("sepi colokan")
        vm.onCrowdChange(Crowd.QUIET)
        vm.onRadiusChange(1.4)
        vm.onSearch()
        advanceUntilIdle()

        val query = searchPlaces.queries.single()
        assertEquals(1.5, query.radiusKm, 0.0)
        assertEquals(setOf(RequestedAspect.QUIET), query.requestedAspects)
        assertEquals(LocalDateTime.of(2026, 12, 9, 14, 0), query.time)
        assertEquals(SampleData.tebet.center, query.location)
    }

    @Test
    fun radiusIsClamped() = runTest(mainRule.dispatcher) {
        val vm = viewModel()
        vm.onRadiusChange(9.0)
        assertEquals(5.0, vm.state.form.radiusKm, 0.0)
        vm.onRadiusChange(0.1)
        assertEquals(0.5, vm.state.form.radiusKm, 0.0)
    }

    @Test
    fun resultsNavigate() = runTest(mainRule.dispatcher) {
        val vm = viewModel()
        val events = events(vm)
        advanceUntilIdle()
        vm.onTextChange("sepi")
        vm.onSearch()
        advanceUntilIdle()

        assertEquals(1, events.size)
        assertEquals(SampleData.results, (vm.state.result as ResultState.Done).outcome)
        assertFalse(vm.state.isSearchingFromCari)
    }

    @Test
    fun noResultsAndDataUnavailableNavigate() = runTest(mainRule.dispatcher) {
        val vm = viewModel()
        val events = events(vm)
        advanceUntilIdle()
        vm.onTextChange("sepi")

        searchPlaces.outcome = SearchOutcome.NoResults(withoutPriceFilter = false)
        vm.onSearch()
        advanceUntilIdle()
        searchPlaces.outcome = SearchOutcome.DataUnavailable
        vm.onSearch()
        advanceUntilIdle()

        assertEquals(2, events.size)
        assertEquals(SearchOutcome.DataUnavailable, (vm.state.result as ResultState.Done).outcome)
    }

    @Test
    fun textErrorsStayOnCari() = runTest(mainRule.dispatcher) {
        val vm = viewModel()
        val events = events(vm)
        advanceUntilIdle()
        vm.onTextChange("pengen tempat yang enak aja deh")

        val expected = mapOf(
            SearchOutcome.NoAspectDetected to CariError.NO_ASPECT,
            SearchOutcome.QueryTooLong to CariError.TOO_LONG,
            SearchOutcome.ClassifierUnavailable to CariError.CLASSIFIER_UNAVAILABLE
        )
        for ((outcome, error) in expected) {
            searchPlaces.outcome = outcome
            vm.onSearch()
            advanceUntilIdle()
            assertEquals(error, vm.state.cariError)
        }
        assertTrue(events.isEmpty())
        assertEquals("pengen tempat yang enak aja deh", vm.state.form.text)
    }

    @Test
    fun editingClearsErrors() = runTest(mainRule.dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()
        vm.onTextChange("enak aja")

        searchPlaces.outcome = SearchOutcome.NoAspectDetected
        vm.onSearch()
        advanceUntilIdle()
        vm.onToggleAspect(RequestedAspect.WIFI)
        assertNull(vm.state.cariError)

        searchPlaces.outcome = SearchOutcome.QueryTooLong
        vm.onSearch()
        advanceUntilIdle()
        vm.onToggleAspect(RequestedAspect.PARKING)
        assertEquals(CariError.TOO_LONG, vm.state.cariError)
        vm.onTextChange("x")
        assertNull(vm.state.cariError)
    }

    @Test
    fun doubleTapSearchesOnce() = runTest(mainRule.dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()
        vm.onTextChange("sepi")
        vm.onSearch()
        vm.onSearch()
        advanceUntilIdle()
        assertEquals(1, searchPlaces.queries.size)
    }

    @Test
    fun cannotSearchWithBlankText() = runTest(mainRule.dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()
        vm.onTextChange("   ")
        vm.onSearch()
        advanceUntilIdle()
        assertTrue(searchPlaces.queries.isEmpty())
    }

    @Test
    fun restoresAfterProcessDeath() = runTest(mainRule.dispatcher) {
        val vm = viewModel(savedWith(SearchForm(text = "sepi", areaId = "rawamangun")))
        vm.onHasilShown()
        assertEquals(ResultState.Loading, vm.state.result)
        advanceUntilIdle()

        assertEquals(SampleData.rawamangun.center, searchPlaces.queries.single().location)
        assertTrue(vm.state.result is ResultState.Done)
    }

    @Test
    fun hasilShownWithFailedAreasShowsDataUnavailable() = runTest(mainRule.dispatcher) {
        areaSource.unavailable = true
        val vm = viewModel(savedWith(SearchForm(text = "sepi")))
        vm.onHasilShown()
        advanceUntilIdle()
        assertEquals(SearchOutcome.DataUnavailable, (vm.state.result as ResultState.Done).outcome)
    }

    @Test
    fun hasilShownDoesNotRepeat() = runTest(mainRule.dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()
        vm.onTextChange("sepi")
        vm.onSearch()
        advanceUntilIdle()
        vm.onHasilShown()
        advanceUntilIdle()
        assertEquals(1, searchPlaces.queries.size)
    }

    @Test
    fun searchWithoutPrice() = runTest(mainRule.dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()
        vm.onTextChange("sepi")
        vm.onPriceChange(PricePreset.FROM_25K_TO_50K)
        searchPlaces.outcome = SearchOutcome.NoResults(withoutPriceFilter = true)
        vm.onSearch()
        advanceUntilIdle()

        searchPlaces.outcome = SampleData.results
        vm.onSearchWithoutPrice()
        advanceUntilIdle()

        assertNull(searchPlaces.queries.last().priceRange)
        assertEquals(PricePreset.ALL, vm.state.form.price)
        assertEquals(SampleData.results, (vm.state.result as ResultState.Done).outcome)
    }

    @Test
    fun retrySearchUsesSameForm() = runTest(mainRule.dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()
        vm.onTextChange("sepi")
        searchPlaces.outcome = SearchOutcome.DataUnavailable
        vm.onSearch()
        advanceUntilIdle()

        searchPlaces.outcome = SampleData.results
        vm.onRetrySearch()
        advanceUntilIdle()
        assertEquals(2, searchPlaces.queries.size)
        assertEquals(searchPlaces.queries[0], searchPlaces.queries[1])
        assertEquals(SampleData.results, (vm.state.result as ResultState.Done).outcome)
    }

    @Test
    fun formIsSaved() = runTest(mainRule.dispatcher) {
        val saved = SavedStateHandle()
        val vm = viewModel(saved)
        vm.onTextChange("wifi")
        val stored = saved.get<String>(SearchViewModel.FORM_KEY)!!
        assertEquals("wifi", Json.decodeFromString<SearchForm>(stored).text)
    }

    @Test
    fun retryAfterClearingTextUsesShownForm() = runTest(mainRule.dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()
        vm.onTextChange("sepi")
        searchPlaces.outcome = SearchOutcome.DataUnavailable
        vm.onSearch()
        advanceUntilIdle()

        vm.onTextChange("")
        vm.onRetrySearch()
        advanceUntilIdle()

        assertEquals(2, searchPlaces.queries.size)
        assertEquals("sepi", searchPlaces.queries.last().text)
        assertEquals("sepi", (vm.state.result as ResultState.Done).form.text)
    }

    @Test
    fun searchWithoutPriceAfterClearingTextUsesShownForm() = runTest(mainRule.dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()
        vm.onTextChange("sepi")
        vm.onPriceChange(PricePreset.FROM_25K_TO_50K)
        searchPlaces.outcome = SearchOutcome.NoResults(withoutPriceFilter = true)
        vm.onSearch()
        advanceUntilIdle()

        vm.onTextChange("")
        vm.onSearchWithoutPrice()
        advanceUntilIdle()

        assertEquals("sepi", searchPlaces.queries.last().text)
        assertNull(searchPlaces.queries.last().priceRange)
    }

    @Test
    fun restoredFormThatCannotSubmitShowsNoResults() = runTest(mainRule.dispatcher) {
        val vm = viewModel(savedWith(SearchForm(text = "  ")))
        vm.onHasilShown()
        advanceUntilIdle()

        assertTrue(searchPlaces.queries.isEmpty())
        assertEquals(
            SearchOutcome.NoResults(withoutPriceFilter = false),
            (vm.state.result as ResultState.Done).outcome
        )
    }

    @Test
    fun newSearchFromCariCancelsSlowerHasilSearch() = runTest(mainRule.dispatcher) {
        val slow = SearchOutcome.NoResults(withoutPriceFilter = false)
        val delayed = DelayedSearchPlaces(listOf(1_000L to slow, 100L to SampleData.results))
        val vm =
            SearchViewModel(
                savedWith(SearchForm(text = "sepi")),
                delayed,
                areaSource,
                clock,
                store,
                phone
            )
        advanceUntilIdle()

        vm.onHasilShown()
        runCurrent() // the Hasil search is now waiting on its slow answer
        vm.onSearch()
        advanceUntilIdle()

        assertEquals(SampleData.results, (vm.state.result as ResultState.Done).outcome)
        assertFalse(vm.state.isSearchingFromCari)
    }

    @Test
    fun queryUsesSimulation() = runTest(mainRule.dispatcher) {
        store.apply(Simulation(area = SampleData.rawamangun, offline = true))
        val vm = viewModel()
        advanceUntilIdle()
        vm.onTextChange("sepi")
        vm.onSearch()
        advanceUntilIdle()

        val query = searchPlaces.queries.last()
        assertEquals(SampleData.rawamangun.center, query.location)
        assertTrue(query.offline)
    }

    @Test
    fun simulationChangeResearchesShownForm() = runTest(mainRule.dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()
        vm.onTextChange("sepi")
        vm.onSearch()
        advanceUntilIdle()
        vm.onTextChange("rame")

        store.apply(Simulation(offline = true))
        advanceUntilIdle()

        assertEquals(2, searchPlaces.queries.size)
        assertEquals("sepi", searchPlaces.queries.last().text)
        assertTrue(searchPlaces.queries.last().offline)
        assertTrue(vm.state.result is ResultState.Done)
    }

    @Test
    fun simulationChangeWithoutResultsDoesNotSearch() = runTest(mainRule.dispatcher) {
        viewModel()
        advanceUntilIdle()
        store.apply(Simulation(offline = true))
        advanceUntilIdle()
        assertTrue(searchPlaces.queries.isEmpty())
    }

    @Test
    fun detailQueryUsesShownFormAndSimulation() = runTest(mainRule.dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()
        vm.onTextChange("sepi")
        vm.onSearch()
        advanceUntilIdle()
        store.apply(Simulation(area = SampleData.rawamangun))
        advanceUntilIdle()

        val query = vm.detailQuery()!!
        assertEquals("sepi", query.text)
        assertEquals(SampleData.rawamangun.center, query.location)
    }

    @Test
    fun detailQueryWaitsForAreas() = runTest(mainRule.dispatcher) {
        val vm = viewModel(savedWith(SearchForm(text = "sepi", areaId = "tebet")))
        val query = vm.detailQuery()
        assertEquals(SampleData.tebet.center, query?.location)
    }

    @Test
    fun detailQueryNullWhenFormCannotSubmit() = runTest(mainRule.dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()
        assertNull(vm.detailQuery())
    }

    @Test
    fun simulationChangeDuringCariSearchRedoesItAndOpensHasil() = runTest(mainRule.dispatcher) {
        val delayed =
            DelayedSearchPlaces(listOf(1_000L to SampleData.results, 100L to SampleData.results))
        val vm = SearchViewModel(SavedStateHandle(), delayed, areaSource, clock, store, phone)
        val events = events(vm)
        advanceUntilIdle()
        vm.onTextChange("sepi")
        vm.onSearch()
        runCurrent() // the Cari search is waiting on its answer

        store.apply(Simulation(offline = true))
        advanceUntilIdle()

        assertEquals(2, delayed.queries.size)
        assertTrue(delayed.queries.last().offline)
        assertEquals(1, events.size)
        assertFalse(vm.state.isSearchingFromCari)
        assertTrue(vm.state.result is ResultState.Done)
    }

    @Test
    fun simulationChangeDuringCariSearchKeepsItOverOldResults() = runTest(mainRule.dispatcher) {
        val delayed = DelayedSearchPlaces(
            listOf(
                100L to SampleData.results,
                1_000L to SampleData.results,
                100L to SampleData.results
            )
        )
        val vm = SearchViewModel(SavedStateHandle(), delayed, areaSource, clock, store, phone)
        val events = events(vm)
        advanceUntilIdle()
        vm.onTextChange("sepi")
        vm.onSearch()
        advanceUntilIdle()
        vm.onTextChange("rame")
        vm.onSearch()
        runCurrent() // the second Cari search is waiting on its answer

        store.apply(Simulation(offline = true))
        advanceUntilIdle()

        assertEquals("rame", delayed.queries.last().text)
        assertTrue(delayed.queries.last().offline)
        assertEquals(2, events.size)
        assertEquals("rame", (vm.state.result as ResultState.Done).form.text)
    }

    @Test
    fun simulationChangeDuringHasilSearchRedoesSearchedForm() = runTest(mainRule.dispatcher) {
        val delayed =
            DelayedSearchPlaces(listOf(1_000L to SampleData.results, 100L to SampleData.results))
        val vm =
            SearchViewModel(
                savedWith(SearchForm(text = "sepi")),
                delayed,
                areaSource,
                clock,
                store,
                phone
            )
        advanceUntilIdle()
        vm.onHasilShown()
        runCurrent() // the Hasil search is waiting on its answer
        vm.onTextChange("rame")

        store.apply(Simulation(offline = true))
        advanceUntilIdle()

        assertEquals(2, delayed.queries.size)
        assertEquals("sepi", delayed.queries.last().text)
        assertTrue(delayed.queries.last().offline)
        assertEquals("sepi", (vm.state.result as ResultState.Done).form.text)
    }

    /** Answers each call in order after its own delay, to make two searches overlap. */
    private class DelayedSearchPlaces(private val answers: List<Pair<Long, SearchOutcome>>) :
        SearchPlaces {
        private var calls = 0
        val queries = mutableListOf<SearchQuery>()

        override suspend fun invoke(query: SearchQuery): SearchOutcome {
            queries += query
            val (wait, outcome) = answers[calls++]
            delay(wait)
            return outcome
        }
    }
}
