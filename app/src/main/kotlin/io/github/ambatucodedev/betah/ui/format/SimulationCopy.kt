package io.github.ambatucodedev.betah.ui.format

import io.github.ambatucodedev.betah.core.model.Area
import io.github.ambatucodedev.betah.core.model.WeatherSetting
import io.github.ambatucodedev.betah.ui.simulation.Simulation
import java.time.DayOfWeek
import java.time.LocalTime
import java.time.Month
import java.util.Locale

/**
 * The ribbon text, for example "Simulasi · Tebet · Sab 14.00 · hujan". Parts that keep the real
 * value are left out.
 */
fun simulationSummary(simulation: Simulation): String = listOfNotNull(
    "Simulasi",
    simulation.area?.name,
    simulation.time?.let { "${dayShort(it.dayOfWeek)} ${formatClock(it.toLocalTime())}" },
    weatherShort(simulation.weather),
    "offline".takeIf { simulation.offline }
).joinToString(" · ")

/** The label of the location card on Cari; it says so while Simulasi picks the location. */
fun cariLocationTitle(simulatedArea: Area?): String =
    if (simulatedArea == null) "Lokasi" else "Lokasi simulasi"

/** "14.00": Indonesian writes the time with a dot. */
fun formatClock(time: LocalTime): String =
    String.format(Locale.ROOT, "%02d.%02d", time.hour, time.minute)

// Fixed tables, so the copy does not depend on the device's locale data.
fun dayShort(day: DayOfWeek): String = DAYS_SHORT[day.ordinal]

fun dayLong(day: DayOfWeek): String = DAYS_LONG[day.ordinal]

fun monthShort(month: Month): String = MONTHS_SHORT[month.ordinal]

private fun weatherShort(weather: WeatherSetting): String? = when (weather) {
    WeatherSetting.Live -> null
    WeatherSetting.Unavailable -> "cuaca tak ada"
    is WeatherSetting.Fixed -> if (weather.weather.isRaining) "hujan" else "cerah"
}

private val DAYS_SHORT = listOf("Sen", "Sel", "Rab", "Kam", "Jum", "Sab", "Min")
private val DAYS_LONG = listOf("Senin", "Selasa", "Rabu", "Kamis", "Jumat", "Sabtu", "Minggu")
private val MONTHS_SHORT =
    listOf("Jan", "Feb", "Mar", "Apr", "Mei", "Jun", "Jul", "Agu", "Sep", "Okt", "Nov", "Des")
