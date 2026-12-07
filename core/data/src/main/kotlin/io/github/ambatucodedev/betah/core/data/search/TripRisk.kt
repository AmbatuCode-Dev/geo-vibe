package io.github.ambatucodedev.betah.core.data.search

import io.github.ambatucodedev.betah.core.data.risk.RuleRiskPredictor
import io.github.ambatucodedev.betah.core.model.RiskPredictor
import io.github.ambatucodedev.betah.core.model.SearchQuery
import io.github.ambatucodedev.betah.core.model.TravelAdvice
import io.github.ambatucodedev.betah.core.model.TripInput
import io.github.ambatucodedev.betah.core.model.Weather
import io.github.ambatucodedev.betah.core.model.WeatherSetting
import io.github.ambatucodedev.betah.core.model.WeatherSource
import kotlinx.coroutines.CancellationException

/** Weather, trip risk, and travel advice for one search (PRD 10). */
internal class TripRisk(
    private val weatherSource: WeatherSource,
    private val riskPredictor: RiskPredictor,
    private val fallbackPredictor: RiskPredictor = RuleRiskPredictor()
) {
    /** The weather to use for [query], or `null` when it is unavailable. */
    suspend fun weatherFor(query: SearchQuery): Weather? = when (val setting = query.weather) {
        WeatherSetting.Live -> catching { weatherSource.current(query.location, !query.offline) }
        is WeatherSetting.Fixed -> setting.weather
        WeatherSetting.Unavailable -> null
    }

    /** The risk in `0..1`; 0.5 without weather. Falls back to the rules if the model fails. */
    suspend fun risk(distanceKm: Double, weather: Weather?, hour: Int, isHoliday: Boolean): Float {
        if (weather == null) return UNKNOWN_WEATHER_RISK
        val input = TripInput(
            distanceKm = distanceKm,
            hour = hour,
            isHoliday = isHoliday,
            rainMmPerHour = weather.rainMmPerHour,
            temperatureC = weather.temperatureC
        )
        val predicted = catching { riskPredictor.predict(input) }?.takeIf { it.isFinite() }
        return (predicted ?: fallbackPredictor.predict(input)).coerceIn(0f, 1f)
    }

    private suspend fun <T> catching(block: suspend () -> T): T? = try {
        block()
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        null
    }

    companion object {
        const val UNKNOWN_WEATHER_RISK = 0.5f

        /**
         * The travel advice table of PRD 10. Without weather the advice uses distance only: walk up
         * to 1 km, otherwise motorbike.
         */
        fun advice(risk: Float, distanceKm: Double, weatherKnown: Boolean): TravelAdvice {
            val walkable = distanceKm <= 1.0
            return when {
                !weatherKnown -> if (walkable) TravelAdvice.WALK else TravelAdvice.MOTORBIKE
                risk < 0.35f -> if (walkable) TravelAdvice.WALK else TravelAdvice.MOTORBIKE
                risk <= 0.65f -> TravelAdvice.PUBLIC_TRANSPORT
                else -> TravelAdvice.POSTPONE
            }
        }
    }
}
