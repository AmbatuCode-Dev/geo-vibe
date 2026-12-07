package io.github.ambatucodedev.betah.core.data

import io.github.ambatucodedev.betah.core.data.bundle.CatalogRepository
import io.github.ambatucodedev.betah.core.model.Area
import io.github.ambatucodedev.betah.core.model.AreaSource

/** The pilot areas listed in the bundle. */
class BundleAreaSource(private val catalogRepository: CatalogRepository) : AreaSource {
    override suspend fun areas(): List<Area> = catalogRepository.catalog().areas
}
