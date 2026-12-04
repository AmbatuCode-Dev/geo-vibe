package io.github.ambatucodedev.betah.core.model

interface WeatherSource {
    /**
     * Returns the current weather, or `null` when no weather is available, for example offline
     * without a fresh cache. Never throws for network failures.
     *
     * @param allowNetwork `false` when Simulation turns on offline mode. A fresh cache is still
     *   used.
     */
    suspend fun current(location: GeoPoint, allowNetwork: Boolean = true): Weather?
}

data class Weather(val rainMmPerHour: Double, val temperatureC: Double) {
    init {
        require(rainMmPerHour >= 0) { "rainMmPerHour must not be negative" }
    }

    /** Rain means precipitation above 0 mm per hour (PRD 10). */
    val isRaining: Boolean get() = rainMmPerHour > 0
}

/** Where the weather of one search comes from. Simulation picks anything but [Live]. */
sealed interface WeatherSetting {
    /** Ask the [WeatherSource]. */
    data object Live : WeatherSetting

    /** Use this weather without asking the [WeatherSource]. */
    data class Fixed(val weather: Weather) : WeatherSetting

    /** Behave as if the weather could not be fetched. */
    data object Unavailable : WeatherSetting
}
