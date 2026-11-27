package io.github.ambatucodedev.betah.core.model

interface SearchPlaces {
    suspend operator fun invoke(query: SearchQuery): SearchOutcome
}
