package io.github.ambatucodedev.betah.location

import io.github.ambatucodedev.betah.core.model.GeoPoint
import io.github.ambatucodedev.betah.core.model.LocationSource
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch

/** The phone's own position (PRD P1-2). Positions stay in memory and are never logged. */
interface DeviceLocationSource : LocationSource {
    /** Whether the user allowed the precise or the approximate location. Either is enough. */
    fun isAllowed(): Boolean

    /** The newest position the phone already had, however old; `null` when there is none. */
    suspend fun lastKnown(): GeoPoint?
}

/**
 * Runs every attempt at once and returns the first answer, then cancels the rest. `null` when all
 * of them come back empty. An attempt the system refuses counts as empty: with only the
 * approximate permission, Android 11 and older throw for the GPS provider.
 */
internal suspend fun <T : Any> firstFound(attempts: List<suspend () -> T?>): T? = channelFlow {
    attempts.forEach { attempt ->
        launch {
            val found = try {
                attempt()
            } catch (_: SecurityException) {
                null
            } catch (_: IllegalArgumentException) {
                null
            }
            if (found != null) send(found)
        }
    }
}.firstOrNull()
