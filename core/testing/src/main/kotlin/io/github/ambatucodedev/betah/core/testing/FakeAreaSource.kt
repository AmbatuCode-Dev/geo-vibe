package io.github.ambatucodedev.betah.core.testing

import io.github.ambatucodedev.betah.core.model.Area
import io.github.ambatucodedev.betah.core.model.AreaSource
import io.github.ambatucodedev.betah.core.model.DataUnavailableException

class FakeAreaSource(var areas: List<Area> = SampleData.areas, var unavailable: Boolean = false) :
    AreaSource {
    override suspend fun areas(): List<Area> {
        if (unavailable) throw DataUnavailableException("fake data is unavailable")
        return areas
    }
}
