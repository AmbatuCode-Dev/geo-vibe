package io.github.ambatucodedev.betah.core.model

interface LocationSource {
    /** Returns `null` when the location is unavailable, for example when permission is denied. */
    suspend fun current(): GeoPoint?
}
