package io.github.ambatucodedev.betah.ui.search

import androidx.lifecycle.SavedStateHandle
import io.github.ambatucodedev.betah.core.model.GeoPoint
import io.github.ambatucodedev.betah.core.testing.FakeAreaSource
import io.github.ambatucodedev.betah.core.testing.FakeSearchPlaces
import io.github.ambatucodedev.betah.core.testing.SampleData
import io.github.ambatucodedev.betah.location.FakeDeviceLocationSource
import io.github.ambatucodedev.betah.ui.simulation.SimulationStore
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** Searching from the phone's own position (PRD P1-2). */
@OptIn(ExperimentalCoroutinesApi::class)
class SearchViewModelGpsTest {

    @get:Rule
    val mainRule = MainDispatcherRule()

    private val clock = MovableClock(Instant.parse("2026-12-09T07:00:00Z"))
    private val searchPlaces = FakeSearchPlaces()
    private val store = SimulationStore()
    private val phone = FakeDeviceLocationSource(location = HERE)

    private fun viewModel(saved: SavedStateHandle = SavedStateHandle()) =
        SearchViewModel(saved, searchPlaces, FakeAreaSource(), clock, store, phone)

    private fun savedWith(form: SearchForm) =
        SavedStateHandle(mapOf(SearchViewModel.FORM_KEY to Json.encodeToString(form)))

    private val SearchViewModel.state get() = uiState.value

    @Test
    fun startsFromTheFirstArea() = runTest(mainRule.dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()
        assertEquals(GpsState.Off, vm.state.gps)
        assertFalse(vm.state.form.useGps)
        assertEquals(SampleData.tebet, vm.state.selectedArea)
        assertEquals(0, phone.calls)
    }

    @Test
    fun findsThePosition() = runTest(mainRule.dispatcher) {
        phone.delayMs = 1_000
        val vm = viewModel()
        advanceUntilIdle()
        vm.onTextChange("sepi")

        vm.onUseLocation()
        runCurrent()
        assertEquals(GpsState.Locating, vm.state.gps)
        assertFalse(vm.state.canSubmit)

        advanceUntilIdle()
        assertEquals(GpsState.Found(HERE, clock.instant()), vm.state.gps)
        assertTrue(vm.state.form.useGps)
        assertTrue(vm.state.canSubmit)
    }

    @Test
    fun fallsBackToTheLastKnownPosition() = runTest(mainRule.dispatcher) {
        phone.location = null
        phone.last = LAST
        val vm = viewModel()
        vm.onUseLocation()
        advanceUntilIdle()
        assertEquals(GpsState.Found(LAST, clock.instant(), isLastKnown = true), vm.state.gps)
        assertTrue(vm.state.form.useGps)
    }

    @Test
    fun givesUpAfterTenSeconds() = runTest(mainRule.dispatcher) {
        phone.delayMs = 60_000
        val vm = viewModel()
        advanceUntilIdle()
        vm.onUseLocation()
        advanceUntilIdle()
        assertEquals(GpsState.Failed(GpsFailure.NOT_FOUND), vm.state.gps)
        assertEquals(10_000, currentTime)
    }

    @Test
    fun keepsTheAreaWhenNothingIsFound() = runTest(mainRule.dispatcher) {
        phone.location = null
        val vm = viewModel()
        advanceUntilIdle()
        vm.onAreaSelect("rawamangun")
        vm.onUseLocation()
        advanceUntilIdle()
        assertEquals(GpsState.Failed(GpsFailure.NOT_FOUND), vm.state.gps)
        assertFalse(vm.state.form.useGps)
        assertEquals(SampleData.rawamangun, vm.state.selectedArea)
    }

    @Test
    fun retryKeepsTheHeldPosition() = runTest(mainRule.dispatcher) {
        val vm = viewModel()
        vm.onUseLocation()
        advanceUntilIdle()
        phone.location = null
        vm.onUseLocation()
        advanceUntilIdle()
        assertEquals(GpsState.Found(HERE, clock.instant(), isLastKnown = true), vm.state.gps)
    }

    @Test
    fun deniedCanAskAgain() = runTest(mainRule.dispatcher) {
        phone.allowed = false
        val vm = viewModel()
        vm.onPermissionResult(canAskAgain = true)
        advanceUntilIdle()
        assertEquals(GpsState.Failed(GpsFailure.DENIED), vm.state.gps)
        assertFalse(vm.state.form.useGps)
        assertEquals(0, phone.calls)
    }

    @Test
    fun deniedForGood() = runTest(mainRule.dispatcher) {
        phone.allowed = false
        val vm = viewModel()
        vm.onPermissionResult(canAskAgain = false)
        advanceUntilIdle()
        assertEquals(GpsState.Failed(GpsFailure.DENIED_FOR_GOOD), vm.state.gps)
    }

    @Test
    fun grantedInTheDialogLocates() = runTest(mainRule.dispatcher) {
        val vm = viewModel()
        vm.onPermissionResult(canAskAgain = false)
        advanceUntilIdle()
        assertEquals(GpsState.Found(HERE, clock.instant()), vm.state.gps)
    }

    @Test
    fun grantedInSettingsLocatesOnReturn() = runTest(mainRule.dispatcher) {
        phone.allowed = false
        val vm = viewModel()
        vm.onPermissionResult(canAskAgain = false)
        phone.allowed = true
        vm.onCariShown()
        advanceUntilIdle()
        assertEquals(GpsState.Found(HERE, clock.instant()), vm.state.gps)
    }

    @Test
    fun returningWithoutPermissionKeepsTheMessage() = runTest(mainRule.dispatcher) {
        phone.allowed = false
        val vm = viewModel()
        vm.onPermissionResult(canAskAgain = false)
        vm.onCariShown()
        advanceUntilIdle()
        assertEquals(GpsState.Failed(GpsFailure.DENIED_FOR_GOOD), vm.state.gps)
    }

    @Test
    fun returningWithoutAskingDoesNothing() = runTest(mainRule.dispatcher) {
        val vm = viewModel()
        vm.onCariShown()
        advanceUntilIdle()
        assertEquals(GpsState.Off, vm.state.gps)
        assertEquals(0, phone.calls)
    }

    @Test
    fun pickingAnAreaCancelsLocating() = runTest(mainRule.dispatcher) {
        phone.delayMs = 1_000
        val vm = viewModel()
        advanceUntilIdle()
        vm.onUseLocation()
        runCurrent()
        vm.onAreaSelect("rawamangun")
        assertEquals(GpsState.Off, vm.state.gps)
        advanceUntilIdle()
        assertEquals(GpsState.Off, vm.state.gps)
        assertFalse(vm.state.form.useGps)
        assertEquals(SampleData.rawamangun, vm.state.selectedArea)
    }

    @Test
    fun pickingAnAreaClearsTheMessage() = runTest(mainRule.dispatcher) {
        phone.location = null
        val vm = viewModel()
        vm.onUseLocation()
        advanceUntilIdle()
        vm.onAreaSelect("tebet")
        assertEquals(GpsState.Off, vm.state.gps)
    }

    @Test
    fun restoresTheChoiceWithoutThePosition() = runTest(mainRule.dispatcher) {
        val saved = SavedStateHandle()
        val vm = viewModel(saved)
        vm.onUseLocation()
        advanceUntilIdle()
        val stored = saved.get<String>(SearchViewModel.FORM_KEY)!!
        assertTrue(stored.contains("\"useGps\":true"))
        assertFalse(stored.contains(HERE.lat.toString()))

        val restored = viewModel(SavedStateHandle(mapOf(SearchViewModel.FORM_KEY to stored)))
        advanceUntilIdle()
        assertEquals(GpsState.Found(HERE, clock.instant()), restored.state.gps)
    }

    @Test
    fun restoredWithoutPermission() = runTest(mainRule.dispatcher) {
        phone.allowed = false
        val vm = viewModel(savedWith(SearchForm(text = "sepi", areaId = "tebet", useGps = true)))
        advanceUntilIdle()
        assertEquals(GpsState.Failed(GpsFailure.DENIED), vm.state.gps)
        assertFalse(vm.state.form.useGps)
    }

    /** A clock the test moves by hand. */
    private class MovableClock(private var now: Instant) : Clock() {
        fun advance(by: Duration) {
            now = now.plus(by)
        }

        override fun instant(): Instant = now
        override fun getZone(): ZoneId = ZoneId.of("Asia/Jakarta")
        override fun withZone(zone: ZoneId): Clock = this
    }

    private companion object {
        val HERE = GeoPoint(-6.2001, 106.8501)
        val LAST = GeoPoint(-6.2102, 106.8602)
    }
}
