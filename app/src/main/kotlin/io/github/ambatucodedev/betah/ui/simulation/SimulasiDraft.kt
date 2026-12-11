package io.github.ambatucodedev.betah.ui.simulation

import io.github.ambatucodedev.betah.core.model.Area
import io.github.ambatucodedev.betah.core.model.WeatherSetting
import java.time.LocalDateTime
import kotlin.math.roundToInt

/** The weather options on the Simulasi screen. [LIVE] keeps the real weather source. */
enum class WeatherChoice { LIVE, SUNNY, RAIN, UNAVAILABLE }

const val MIN_RAIN_MM = 1
const val MAX_RAIN_MM = 20
private const val DEFAULT_RAIN_MM = 8

/**
 * What the Simulasi screen is editing. Nothing reaches [SimulationStore] until "Terapkan".
 *
 * @property rainMm Kept while another weather is picked, so switching back keeps the slider.
 */
data class SimulasiDraft(
    val areaId: String? = null,
    val time: LocalDateTime? = null,
    val weather: WeatherChoice = WeatherChoice.LIVE,
    val rainMm: Int = DEFAULT_RAIN_MM,
    val offline: Boolean = false
)

fun Simulation.toDraft(): SimulasiDraft {
    val fixed = (weather as? WeatherSetting.Fixed)?.weather
    return SimulasiDraft(
        areaId = area?.id,
        time = time,
        weather = when {
            weather == WeatherSetting.Unavailable -> WeatherChoice.UNAVAILABLE
            fixed == null -> WeatherChoice.LIVE
            fixed.isRaining -> WeatherChoice.RAIN
            else -> WeatherChoice.SUNNY
        },
        rainMm = fixed?.takeIf { it.isRaining }?.rainMmPerHour?.roundToInt() ?: DEFAULT_RAIN_MM,
        offline = offline
    )
}

/** An [areaId] missing from [areas] means no simulated area. */
fun SimulasiDraft.toSimulation(areas: List<Area>): Simulation = Simulation(
    area = areas.firstOrNull { it.id == areaId },
    time = time,
    weather = when (weather) {
        WeatherChoice.LIVE -> WeatherSetting.Live
        WeatherChoice.SUNNY -> WeatherSetting.Fixed(SUNNY)
        WeatherChoice.RAIN -> WeatherSetting.Fixed(rainy(rainMm.coerceIn(MIN_RAIN_MM, MAX_RAIN_MM)))
        WeatherChoice.UNAVAILABLE -> WeatherSetting.Unavailable
    },
    offline = offline
)
