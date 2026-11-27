package io.github.ambatucodedev.betah.core.model

interface RiskPredictor {
    /** Returns the trip risk in `0..1` (PRD 10). */
    suspend fun predict(input: TripInput): Float
}

/** Fields and failure cases are not decided yet (PRD 12.2). */
class TripInput
