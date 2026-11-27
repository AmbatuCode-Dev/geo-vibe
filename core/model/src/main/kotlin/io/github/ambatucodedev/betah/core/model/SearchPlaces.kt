package io.github.ambatucodedev.betah.core.model

interface SearchPlaces {
    suspend operator fun invoke(query: SearchQuery): SearchOutcome
}

/** Fields and failure cases are not decided yet (PRD 12.2). */
class SearchQuery

/** Fields and failure cases are not decided yet (PRD 12.2). */
class SearchOutcome
