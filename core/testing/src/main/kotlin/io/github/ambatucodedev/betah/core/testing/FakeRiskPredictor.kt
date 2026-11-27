package io.github.ambatucodedev.betah.core.testing

import io.github.ambatucodedev.betah.core.model.RiskPredictor
import io.github.ambatucodedev.betah.core.model.TripInput

class FakeRiskPredictor(var risk: Float) : RiskPredictor {
    val inputs = mutableListOf<TripInput>()

    override suspend fun predict(input: TripInput): Float {
        inputs += input
        return risk
    }
}
