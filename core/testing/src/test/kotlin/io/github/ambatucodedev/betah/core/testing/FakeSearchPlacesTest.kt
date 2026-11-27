package io.github.ambatucodedev.betah.core.testing

import io.github.ambatucodedev.betah.core.model.SearchOutcome
import io.github.ambatucodedev.betah.core.model.SearchQuery
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Test

class FakeSearchPlacesTest {
    @Test
    fun returnsConfiguredOutcomeAndRecordsQuery() = runTest {
        val outcome = SearchOutcome()
        val query = SearchQuery()
        val searchPlaces = FakeSearchPlaces(outcome)

        assertSame(outcome, searchPlaces(query))
        assertEquals(listOf(query), searchPlaces.queries)
    }
}
