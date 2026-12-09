package io.github.ambatucodedev.betah.ui.simulation

import io.github.ambatucodedev.betah.core.model.WeatherSetting
import io.github.ambatucodedev.betah.core.testing.SampleData
import java.time.LocalDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SimulasiDraftTest {

    @Test
    fun roundTrip() {
        val sim = Simulation(
            area = SampleData.rawamangun,
            time = LocalDateTime.of(2026, 12, 12, 14, 0),
            weather = WeatherSetting.Fixed(rainy(12)),
            offline = true
        )
        assertEquals(sim, sim.toDraft().toSimulation(SampleData.areas))
    }

    @Test
    fun defaultRoundTrip() =
        assertEquals(Simulation(), Simulation().toDraft().toSimulation(emptyList()))

    @Test
    fun sunnyMapsToSunny() = assertEquals(
        WeatherChoice.SUNNY,
        Simulation(weather = WeatherSetting.Fixed(SUNNY)).toDraft().weather
    )

    @Test
    fun unavailableRoundTrip() {
        val sim = Simulation(weather = WeatherSetting.Unavailable)
        assertEquals(WeatherChoice.UNAVAILABLE, sim.toDraft().weather)
        assertEquals(sim, sim.toDraft().toSimulation(SampleData.areas))
    }

    @Test
    fun rainIsClamped() {
        assertEquals(
            WeatherSetting.Fixed(rainy(MAX_RAIN_MM)),
            SimulasiDraft(weather = WeatherChoice.RAIN, rainMm = 99)
                .toSimulation(SampleData.areas).weather
        )
        assertEquals(
            WeatherSetting.Fixed(rainy(MIN_RAIN_MM)),
            SimulasiDraft(weather = WeatherChoice.RAIN, rainMm = 0)
                .toSimulation(SampleData.areas).weather
        )
    }

    @Test
    fun unknownAreaIdBecomesNoArea() =
        assertNull(SimulasiDraft(areaId = "hilang").toSimulation(SampleData.areas).area)
}
