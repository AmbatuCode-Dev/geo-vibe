package io.github.ambatucodedev.betah.core.testing

import io.github.ambatucodedev.betah.core.model.GeoPoint
import io.github.ambatucodedev.betah.core.model.Weather
import io.github.ambatucodedev.betah.core.model.WeatherSource

class FakeWeatherSource(var weather: Weather? = null) : WeatherSource {
    val locations = mutableListOf<GeoPoint>()

    override suspend fun current(location: GeoPoint): Weather? {
        locations += location
        return weather
    }
}
