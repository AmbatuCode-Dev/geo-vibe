package io.github.ambatucodedev.betah.ui.format

import io.github.ambatucodedev.betah.core.model.WeatherSetting
import io.github.ambatucodedev.betah.core.testing.SampleData
import io.github.ambatucodedev.betah.ui.simulation.SUNNY
import io.github.ambatucodedev.betah.ui.simulation.Simulation
import io.github.ambatucodedev.betah.ui.simulation.rainy
import java.time.DayOfWeek
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.Month
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Test

class SimulationCopyTest {

    // 12 Dec 2026 is a Saturday.
    private val sat14 = LocalDateTime.of(2026, 12, 12, 14, 0)

    @Test
    fun fullSummary() = assertEquals(
        "Simulasi · Tebet · Sab 14.00 · hujan",
        simulationSummary(Simulation(SampleData.tebet, sat14, WeatherSetting.Fixed(rainy(8))))
    )

    @Test
    fun offlineOnly() =
        assertEquals("Simulasi · offline", simulationSummary(Simulation(offline = true)))

    @Test
    fun sunnyAndUnavailable() {
        assertEquals(
            "Simulasi · cerah",
            simulationSummary(Simulation(weather = WeatherSetting.Fixed(SUNNY)))
        )
        assertEquals(
            "Simulasi · cuaca tak ada",
            simulationSummary(Simulation(weather = WeatherSetting.Unavailable))
        )
    }

    @Test
    fun cariLocationTitles() {
        assertEquals("Lokasi", cariLocationTitle(null))
        assertEquals("Lokasi simulasi", cariLocationTitle(SampleData.tebet))
    }

    @Test
    fun clockPadsMinutes() = assertEquals("09.05", formatClock(LocalTime.of(9, 5)))

    @Test
    fun clockUsesLatinDigitsInAnyLocale() {
        val original = Locale.getDefault()
        Locale.setDefault(Locale.forLanguageTag("ar-EG"))
        try {
            assertEquals("14.30", formatClock(LocalTime.of(14, 30)))
        } finally {
            Locale.setDefault(original)
        }
    }

    @Test
    fun dayNames() {
        assertEquals("Sab", dayShort(DayOfWeek.SATURDAY))
        assertEquals("Minggu", dayLong(DayOfWeek.SUNDAY))
    }

    @Test
    fun monthNames() {
        assertEquals("Agu", monthShort(Month.AUGUST))
        assertEquals("Des", monthShort(Month.DECEMBER))
    }
}
