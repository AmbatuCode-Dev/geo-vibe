package io.github.ambatucodedev.betah.core.data.risk

import io.github.ambatucodedev.betah.core.model.RiskPredictor
import io.github.ambatucodedev.betah.core.model.TripInput

/**
 * The MVP trip risk rules (PRD 10): 0.2 dry and up to 3 km, 0.4 dry and farther, 0.5 raining and
 * up to 3 km, 0.8 raining and farther. Also the fallback when the MLP cannot be loaded (P1-6).
 */
class RuleRiskPredictor : RiskPredictor {
    override suspend fun predict(input: TripInput): Float {
        val near = input.distanceKm <= NEAR_KM
        return when {
            input.rainMmPerHour > 0 -> if (near) 0.5f else 0.8f
            else -> if (near) 0.2f else 0.4f
        }
    }

    private companion object {
        const val NEAR_KM = 3.0
    }
}
