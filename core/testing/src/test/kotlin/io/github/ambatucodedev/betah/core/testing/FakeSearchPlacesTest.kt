package io.github.ambatucodedev.betah.core.testing

import io.github.ambatucodedev.betah.core.model.SearchOutcome
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Test

class FakeSearchPlacesTest {
    @Test
    fun returnsConfiguredOutcomeAndRecordsQuery() = runTest {
        val outcome = SearchOutcome.NoResults(withoutPriceFilter = true)
        val searchPlaces = FakeSearchPlaces(outcome)

        assertSame(outcome, searchPlaces(SampleData.query))
        assertEquals(listOf(SampleData.query), searchPlaces.queries)
    }

    @Test
    fun returnsSampleResultsByDefault() = runTest {
        assertSame(SampleData.results, FakeSearchPlaces()(SampleData.query))
    }
}
