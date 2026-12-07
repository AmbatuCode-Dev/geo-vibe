package io.github.ambatucodedev.betah.core.data.weather

import io.github.ambatucodedev.betah.core.model.GeoPoint
import io.github.ambatucodedev.betah.core.model.Weather
import io.github.ambatucodedev.betah.core.model.WeatherSource

/**
 * The MVP weather source: live weather is not fetched yet, so only simulated weather is used
 * (PRD 7). Replaced by the Open-Meteo source in v1.0.
 */
class UnavailableWeatherSource : WeatherSource {
    override suspend fun current(location: GeoPoint, allowNetwork: Boolean): Weather? = null
}
