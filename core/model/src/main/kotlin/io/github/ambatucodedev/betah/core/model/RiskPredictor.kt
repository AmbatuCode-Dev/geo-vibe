package io.github.ambatucodedev.betah.core.model

interface RiskPredictor {
    /**
     * Returns the trip risk in `0..1`.
     *
     * Only called when the weather is known. Without weather the caller uses a risk of 0.5 (PRD
     * P1-4) and does not call the predictor.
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
        require(distanceKm >= 0) { "distanceKm must not be negative" }
        require(hour in 0..23) { "hour must be in 0..23" }
        require(rainMmPerHour >= 0) { "rainMmPerHour must not be negative" }
    }
}
