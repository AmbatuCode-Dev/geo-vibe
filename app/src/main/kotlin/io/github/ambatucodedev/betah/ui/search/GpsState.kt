package io.github.ambatucodedev.betah.ui.search

import io.github.ambatucodedev.betah.core.model.GeoPoint
import java.time.Instant

/** The "Lokasimu sekarang" choice on Cari (PRD P1-2). It lives in memory only. */
sealed interface GpsState {
    /** An area is the search location. */
    data object Off : GpsState

    data object Locating : GpsState

    /**
     * @property at When the app last asked the phone, not when the phone measured the position.
     * @property isLastKnown The phone had no new position, so this is an older one.
     */
    data class Found(val point: GeoPoint, val at: Instant, val isLastKnown: Boolean = false) :
        GpsState

    /** The search location is the area again; Cari says why. */
    data class Failed(val reason: GpsFailure) : GpsState
}

enum class GpsFailure {
    NOT_FOUND,
    DENIED,

    /** Android no longer shows the dialog; only its settings can allow it. */
    DENIED_FOR_GOOD
}
