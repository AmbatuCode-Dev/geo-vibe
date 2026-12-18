package io.github.ambatucodedev.betah.location

import io.github.ambatucodedev.betah.core.model.GeoPoint
import kotlinx.coroutines.delay

class FakeDeviceLocationSource(
    var location: GeoPoint? = null,
    var last: GeoPoint? = null,
    var allowed: Boolean = true,
    var delayMs: Long = 0
) : DeviceLocationSource {
    /** How many times the current position was asked for. */
    var calls = 0
        private set

    override fun isAllowed(): Boolean = allowed

    override suspend fun current(): GeoPoint? {
        calls++
        delay(delayMs)
        return location
    }

    override suspend fun lastKnown(): GeoPoint? = last
}
