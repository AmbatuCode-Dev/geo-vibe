package io.github.ambatucodedev.betah.core.model

interface SearchPlaces {
    suspend operator fun invoke(query: SearchQuery): SearchOutcome
}

/** Fields and failure cases are not decided yet. */
class SearchQuery

/** Fields and failure cases are not decided yet. */
class SearchOutcome
