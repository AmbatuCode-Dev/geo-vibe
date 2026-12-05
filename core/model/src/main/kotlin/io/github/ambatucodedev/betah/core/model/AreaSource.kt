package io.github.ambatucodedev.betah.core.model

interface AreaSource {
    /**
     * Returns the pilot areas offered as quick location choices (PRD 12.1), in display order. An
     * area is not a search boundary: searches always use a location and a radius.
     *
     * @throws DataUnavailableException when the bundled data cannot be read.
     */
    suspend fun areas(): List<Area>
}

data class Area(val id: String, val name: String, val center: GeoPoint)
