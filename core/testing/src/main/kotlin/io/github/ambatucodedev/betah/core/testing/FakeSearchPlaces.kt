package io.github.ambatucodedev.betah.core.testing

import io.github.ambatucodedev.betah.core.model.SearchOutcome
import io.github.ambatucodedev.betah.core.model.SearchPlaces
import io.github.ambatucodedev.betah.core.model.SearchQuery

class FakeSearchPlaces(var outcome: SearchOutcome = SampleData.results) : SearchPlaces {
    val queries = mutableListOf<SearchQuery>()

    override suspend fun invoke(query: SearchQuery): SearchOutcome {
        queries += query
        return outcome
    }
}
