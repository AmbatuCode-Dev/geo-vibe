package io.github.ambatucodedev.betah.core.model

interface WeatherSource {
    /** Returns `null` when no weather is available, for example offline without a fresh cache. */
    suspend fun current(location: GeoPoint): Weather?
}

data class Weather(val rainMmPerHour: Double, val temperatureC: Double)
