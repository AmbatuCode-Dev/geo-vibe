package io.github.ambatucodedev.betah.ui.simulation

import io.github.ambatucodedev.betah.core.model.WeatherSetting
import io.github.ambatucodedev.betah.core.testing.SampleData
import java.time.LocalDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SimulationTest {

    private val sat14 = LocalDateTime.of(2026, 12, 12, 14, 0)

    @Test
    fun defaultIsInactive() = assertFalse(Simulation().isActive)

    @Test
    fun anyFieldMakesItActive() {
        assertTrue(Simulation(area = SampleData.rawamangun).isActive)
        assertTrue(Simulation(time = sat14).isActive)
        assertTrue(Simulation(weather = WeatherSetting.Unavailable).isActive)
        assertTrue(Simulation(offline = true).isActive)
    }

    @Test
    fun applyToReplacesOnlyFourFields() {
        val sim = Simulation(
            area = SampleData.rawamangun,
            time = sat14,
            weather = WeatherSetting.Fixed(rainy(8)),
            offline = true
        )
        val out = sim.applyTo(SampleData.query)
        assertEquals(SampleData.rawamangun.center, out.location)
        assertEquals(sat14, out.time)
        assertEquals(WeatherSetting.Fixed(rainy(8)), out.weather)
        assertTrue(out.offline)
        assertEquals(
            SampleData.query.copy(
                location = out.location,
                time = out.time,
                weather = out.weather,
                offline = true
            ),
            out
        )
    }

    @Test
    fun inactiveApplyToIsIdentity() =
        assertEquals(SampleData.query, Simulation().applyTo(SampleData.query))

    @Test
    fun storeAppliesAndResets() {
        val store = SimulationStore()
        store.apply(Simulation(offline = true))
        assertTrue(store.state.value.offline)
        store.reset()
        assertEquals(Simulation(), store.state.value)
    }
}
