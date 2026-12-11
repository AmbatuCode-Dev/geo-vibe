package io.github.ambatucodedev.betah.ui.simulation

import io.github.ambatucodedev.betah.core.model.Area
import io.github.ambatucodedev.betah.core.model.SearchQuery
import io.github.ambatucodedev.betah.core.model.Weather
import io.github.ambatucodedev.betah.core.model.WeatherSetting
import java.time.LocalDateTime

/**
 * The demo conditions set on the Simulasi screen (PRD P0-8). Every `null` or default field keeps
 * the real value, so the default instance means Simulation is off.
 *
 * @property area Replaces the search location; `null` keeps the area chosen on Cari.
 * @property time Replaces the device time; `null` keeps the clock.
 */
data class Simulation(
    val area: Area? = null,
    val time: LocalDateTime? = null,
    val weather: WeatherSetting = WeatherSetting.Live,
    val offline: Boolean = false
) {
    val isActive: Boolean
        get() = area != null || time != null || weather != WeatherSetting.Live || offline

    /** Changes only what Simulation may change in a query (see [SearchQuery]). */
    fun applyTo(query: SearchQuery): SearchQuery = query.copy(
        location = area?.center ?: query.location,
        time = time ?: query.time,
        weather = weather,
        offline = offline
    )
}

/** "Cerah" on the Simulasi screen. */
val SUNNY = Weather(rainMmPerHour = 0.0, temperatureC = 30.0)

/** "Hujan" on the Simulasi screen, with the rain from its slider. */
fun rainy(mm: Int) = Weather(rainMmPerHour = mm.toDouble(), temperatureC = 26.0)
