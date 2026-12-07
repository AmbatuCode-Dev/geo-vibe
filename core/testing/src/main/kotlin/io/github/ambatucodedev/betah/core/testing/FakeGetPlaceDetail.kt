package io.github.ambatucodedev.betah.core.testing

import io.github.ambatucodedev.betah.core.model.GetPlaceDetail
import io.github.ambatucodedev.betah.core.model.PlaceDetail
import io.github.ambatucodedev.betah.core.model.SearchQuery

/** Builds a detail from the sample places, with no quotes beyond each place's own quote. */
class FakeGetPlaceDetail(
    var details: Map<String, PlaceDetail> =
        SampleData.results.places.associate { it.id to PlaceDetail(it, emptyMap(), null) }
) : GetPlaceDetail {
    val requests = mutableListOf<Pair<String, SearchQuery>>()

    override suspend fun invoke(placeId: String, query: SearchQuery): PlaceDetail? {
        requests += placeId to query
        return details[placeId]
    }
}
