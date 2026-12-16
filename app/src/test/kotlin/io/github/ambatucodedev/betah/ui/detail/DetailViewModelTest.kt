package io.github.ambatucodedev.betah.ui.detail

import io.github.ambatucodedev.betah.core.model.DataUnavailableException
import io.github.ambatucodedev.betah.core.model.GeoPoint
import io.github.ambatucodedev.betah.core.model.GetPlaceDetail
import io.github.ambatucodedev.betah.core.model.PlaceDetail
import io.github.ambatucodedev.betah.core.model.SearchNotice
import io.github.ambatucodedev.betah.core.model.SearchQuery
import io.github.ambatucodedev.betah.core.model.UserReview
import io.github.ambatucodedev.betah.core.model.UserReviews
import io.github.ambatucodedev.betah.core.model.Weather
import io.github.ambatucodedev.betah.core.model.WeatherSetting
import io.github.ambatucodedev.betah.core.model.WeatherSource
import io.github.ambatucodedev.betah.core.testing.FakeGetPlaceDetail
import io.github.ambatucodedev.betah.core.testing.FakeUserReviews
import io.github.ambatucodedev.betah.core.testing.FakeWeatherSource
import io.github.ambatucodedev.betah.core.testing.SampleData
import io.github.ambatucodedev.betah.ui.search.MainDispatcherRule
import io.github.ambatucodedev.betah.ui.simulation.SUNNY
import io.github.ambatucodedev.betah.ui.simulation.Simulation
import io.github.ambatucodedev.betah.ui.simulation.SimulationStore
import io.github.ambatucodedev.betah.ui.simulation.rainy
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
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

    private val fakeReviews = FakeUserReviews()
    private val ownReviews = FlakyUserReviews(fakeReviews)

    private val weather = FakeWeatherSource(SUNNY)

    private fun viewModel(
        id: String = placeId,
        source: GetPlaceDetail = details,
        q: suspend () -> SearchQuery? = query,
        weatherSource: WeatherSource = weather
    ) = DetailViewModel(id, source, q, store, ownReviews, weatherSource)

    private fun DetailViewModel.loaded() = uiState.value as DetailUiState.Loaded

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

    @Test
    fun liveWeatherComesFromTheSource() = runTest(mainRule.dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()
        assertEquals(SUNNY, vm.loaded().weather)
        assertEquals(listOf(SampleData.query.location), weather.locations)
        assertEquals(listOf(true), weather.allowNetwork)
    }

    @Test
    fun offlineWeatherNeverUsesTheNetwork() = runTest(mainRule.dispatcher) {
        store.apply(Simulation(offline = true))
        viewModel()
        advanceUntilIdle()
        assertEquals(listOf(false), weather.allowNetwork)
    }

    @Test
    fun simulatedWeatherIsUsedAsIs() = runTest(mainRule.dispatcher) {
        store.apply(Simulation(weather = WeatherSetting.Fixed(rainy(5))))
        val vm = viewModel()
        advanceUntilIdle()
        assertEquals(rainy(5), vm.loaded().weather)
        assertTrue(weather.locations.isEmpty())
    }

    @Test
    fun unavailableWeatherIsNotLookedUp() = runTest(mainRule.dispatcher) {
        store.apply(Simulation(weather = WeatherSetting.Unavailable))
        val vm = viewModel()
        advanceUntilIdle()
        assertNull(vm.loaded().weather)
        assertTrue(weather.locations.isEmpty())
    }

    @Test
    fun noticeMeansNoWeatherAndNoCall() = runTest(mainRule.dispatcher) {
        details.details = mapOf(
            placeId to PlaceDetail(
                SampleData.quietCafe,
                emptyMap(),
                null,
                setOf(SearchNotice.WEATHER_UNAVAILABLE)
            )
        )
        val vm = viewModel()
        advanceUntilIdle()
        assertNull(vm.loaded().weather)
        assertTrue(weather.locations.isEmpty())
    }

    @Test
    fun weatherFailureOnlyHidesTheLine() = runTest(mainRule.dispatcher) {
        val vm = viewModel(weatherSource = ThrowingWeatherSource())
        advanceUntilIdle()
        assertEquals(placeId, vm.loaded().detail.place.id)
        assertNull(vm.loaded().weather)
    }

    @Test
    fun newSimulationDropsTheWaitingWeather() = runTest(mainRule.dispatcher) {
        val vm = viewModel(weatherSource = SlowWeatherSource(SUNNY))
        runCurrent() // the place is loaded, its weather is still waiting
        assertEquals(DetailUiState.Loading, vm.uiState.value)

        store.apply(Simulation(weather = WeatherSetting.Fixed(rainy(5))))
        advanceUntilIdle()

        assertEquals(rainy(5), vm.loaded().weather)
        assertEquals(placeId, vm.loaded().detail.place.id)
    }

    @Test
    fun refreshPicksUpChangedWeather() = runTest(mainRule.dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()
        weather.weather = rainy(5)

        vm.refresh()

        assertEquals(SUNNY, vm.loaded().weather) // the page stays while it reloads
        advanceUntilIdle()
        assertEquals(rainy(5), vm.loaded().weather)
        assertEquals(2, details.requests.size)
    }

    @Test
    fun refreshRecoversMissingWeather() = runTest(mainRule.dispatcher) {
        val known = details.details
        details.details = mapOf(
            placeId to PlaceDetail(
                SampleData.quietCafe,
                emptyMap(),
                null,
                setOf(SearchNotice.WEATHER_UNAVAILABLE)
            )
        )
        val vm = viewModel()
        advanceUntilIdle()
        assertNull(vm.loaded().weather)
        details.details = known

        vm.refresh()
        advanceUntilIdle()

        assertTrue(vm.loaded().detail.notices.isEmpty())
        assertEquals(SUNNY, vm.loaded().weather)
    }

    @Test
    fun refreshWhileLoadingDoesNotStartOver() = runTest(mainRule.dispatcher) {
        val vm = viewModel(weatherSource = SlowWeatherSource(SUNNY))
        runCurrent() // the first load is still waiting
        vm.refresh()
        advanceUntilIdle()
        assertEquals(1, details.requests.size)
    }

    private class ThrowingWeatherSource : WeatherSource {
        override suspend fun current(location: GeoPoint, allowNetwork: Boolean): Weather? =
            throw IllegalStateException("weather")
    }

    private class SlowWeatherSource(private val answer: Weather) : WeatherSource {
        override suspend fun current(location: GeoPoint, allowNetwork: Boolean): Weather? {
            delay(1_000)
            return answer
        }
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

    @Test
    fun ownReviewNoneWithoutReview() = runTest(mainRule.dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()
        assertEquals(OwnReviewState.None, vm.ownReview.value)
    }

    @Test
    fun ownReviewPresent() = runTest(mainRule.dispatcher) {
        val saved = storeOwnReview()
        val vm = viewModel()
        advanceUntilIdle()
        assertEquals(OwnReviewState.Present(saved), vm.ownReview.value)
    }

    @Test
    fun ownReviewFailedWhenGetThrows() = runTest(mainRule.dispatcher) {
        storeOwnReview()
        ownReviews.failGet = true
        val vm = viewModel()
        advanceUntilIdle()
        assertEquals(OwnReviewState.Failed, vm.ownReview.value)
    }

    @Test
    fun refreshPicksUpSavedReview() = runTest(mainRule.dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()
        val saved = storeOwnReview()
        vm.refreshOwnReview()
        advanceUntilIdle()
        assertEquals(OwnReviewState.Present(saved), vm.ownReview.value)
    }

    @Test
    fun deleteOwnReviewClearsIt() = runTest(mainRule.dispatcher) {
        storeOwnReview()
        val vm = viewModel()
        advanceUntilIdle()
        vm.onDeleteOwnReview()
        advanceUntilIdle()
        assertEquals(OwnReviewState.None, vm.ownReview.value)
        assertTrue(fakeReviews.reviews.isEmpty())
    }

    @Test
    fun refreshDoesNotCancelRunningDelete() = runTest(mainRule.dispatcher) {
        storeOwnReview()
        ownReviews.deleteMillis = 1_000
        val vm = viewModel()
        advanceUntilIdle()
        vm.onDeleteOwnReview()
        runCurrent()
        vm.refreshOwnReview() // Detail resumes while the delete still runs
        advanceUntilIdle()
        assertTrue(fakeReviews.reviews.isEmpty())
        assertEquals(OwnReviewState.None, vm.ownReview.value)
    }

    @Test
    fun deleteFailureKeepsReviewAndSignals() = runTest(mainRule.dispatcher) {
        val saved = storeOwnReview()
        ownReviews.failDelete = true
        val vm = viewModel()
        val failures = mutableListOf<Unit>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            vm.reviewEvents.toList(failures)
        }
        advanceUntilIdle()
        vm.onDeleteOwnReview()
        advanceUntilIdle()
        assertEquals(OwnReviewState.Present(saved), vm.ownReview.value)
        assertEquals(1, failures.size)
    }

    private suspend fun storeOwnReview(): UserReview =
        fakeReviews.save(fakeReviews.analyze(placeId, "Wifinya kencang."))

    /** Can make get and delete fail. */
    private class FlakyUserReviews(private val inner: UserReviews) : UserReviews by inner {
        var failGet = false
        var failDelete = false
        var deleteMillis = 0L

        override suspend fun get(placeId: String): UserReview? {
            if (failGet) throw IllegalStateException("db")
            return inner.get(placeId)
        }

        override suspend fun delete(placeId: String) {
            delay(deleteMillis)
            if (failDelete) throw IllegalStateException("db")
            inner.delete(placeId)
        }
    }
}
