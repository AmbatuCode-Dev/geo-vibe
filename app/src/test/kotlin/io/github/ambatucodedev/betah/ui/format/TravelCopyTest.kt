package io.github.ambatucodedev.betah.ui.format

import io.github.ambatucodedev.betah.core.model.TravelAdvice
import io.github.ambatucodedev.betah.core.model.Weather
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TravelCopyTest {

    private val dry = Weather(rainMmPerHour = 0.0, temperatureC = 30.0)
    private val rain = Weather(rainMmPerHour = 0.1, temperatureC = 26.0)

    @Test
    fun titles() {
        assertEquals("Jalan kaki aja", travelAdviceTitle(TravelAdvice.WALK))
        assertEquals("Naik motor", travelAdviceTitle(TravelAdvice.MOTORBIKE))
        assertEquals("Naik transport umum", travelAdviceTitle(TravelAdvice.PUBLIC_TRANSPORT))
        assertEquals(
            "Tunda dulu, atau pilih yang lebih dekat",
            travelAdviceTitle(TravelAdvice.POSTPONE)
        )
    }

    @Test
    fun rainWinsOverDistance() {
        TravelAdvice.entries.forEach {
            assertEquals("Di sekitarmu lagi hujan", weatherLine(rain, it, 4.2))
        }
    }

    @Test
    fun dryLine() {
        assertEquals("Di sekitarmu nggak hujan", weatherLine(dry, TravelAdvice.WALK, 0.5))
        assertEquals("Di sekitarmu nggak hujan", weatherLine(dry, TravelAdvice.MOTORBIKE, 4.2))
    }

    @Test
    fun distanceReasonOnlyBeyondThreeKm() {
        listOf(TravelAdvice.PUBLIC_TRANSPORT, TravelAdvice.POSTPONE).forEach {
            assertEquals("Nggak hujan, tapi jaraknya ± 4,2 km", weatherLine(dry, it, 4.2))
            assertEquals("Di sekitarmu nggak hujan", weatherLine(dry, it, 3.0))
            assertEquals("Di sekitarmu nggak hujan", weatherLine(dry, it, 0.8))
        }
    }

    @Test
    fun unknownWeatherHasNoLine() {
        assertNull(weatherLine(null, TravelAdvice.MOTORBIKE, 4.2))
    }

    @Test
    fun riskLevels() {
        assertEquals("Risiko perjalanan rendah", riskLine(0.34f, weatherKnown = true))
        assertEquals("Risiko perjalanan sedang", riskLine(0.35f, weatherKnown = true))
        assertEquals("Risiko perjalanan sedang", riskLine(0.65f, weatherKnown = true))
        assertEquals("Risiko perjalanan tinggi", riskLine(0.66f, weatherKnown = true))
    }

    @Test
    fun riskWithoutWeatherIsUncertain() {
        assertEquals(
            "Risiko belum pasti, cuaca belum bisa dicek",
            riskLine(0.5f, weatherKnown = false)
        )
    }
}
