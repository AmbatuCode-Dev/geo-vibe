package io.github.ambatucodedev.betah.core.testing

import io.github.ambatucodedev.betah.core.model.GeoPoint
import io.github.ambatucodedev.betah.core.model.Weather
import io.github.ambatucodedev.betah.core.model.WeatherSource

class FakeWeatherSource(var weather: Weather? = null) : WeatherSource {
    val locations = mutableListOf<GeoPoint>()
    val allowNetwork = mutableListOf<Boolean>()

    override suspend fun current(location: GeoPoint, allowNetwork: Boolean): Weather? {
        locations += location
        this.allowNetwork += allowNetwork
        return weather
    }
}
