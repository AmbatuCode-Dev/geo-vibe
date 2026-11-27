package io.github.ambatucodedev.betah.core.testing

import io.github.ambatucodedev.betah.core.model.GeoPoint
import io.github.ambatucodedev.betah.core.model.LocationSource

class FakeLocationSource(var location: GeoPoint? = null) : LocationSource {
    override suspend fun current(): GeoPoint? = location
}
