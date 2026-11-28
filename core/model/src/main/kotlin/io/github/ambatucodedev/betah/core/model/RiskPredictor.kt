package io.github.ambatucodedev.betah.core.model

interface RiskPredictor {
    /**
     * Returns the trip risk in `0..1`.
     *
     * @throws ModelUnavailableException when a model-based predictor cannot load its model.
     */
    suspend fun predict(input: TripInput): Float
}

data class TripInput(
    val distanceKm: Double,
    val hour: Int,
    val isHoliday: Boolean,
    val rainMmPerHour: Double,
    val temperatureC: Double
) {
    init {
        require(hour in 0..23) { "hour must be in 0..23" }
    }
}
