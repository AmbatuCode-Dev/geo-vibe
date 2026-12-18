package io.github.ambatucodedev.betah.ui.search

import io.github.ambatucodedev.betah.core.model.GeoPoint
import io.github.ambatucodedev.betah.core.model.SearchOutcome
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NothingNearbyTest {

    private val here = GeoPoint(-7.8, 110.4)
    private val form = SearchForm(text = "sepi", useGps = true)
    private val empty = SearchOutcome.NoResults(withoutPriceFilter = false)

    @Test
    fun noPlacesAroundThePhone() {
        assertTrue(isNothingNearby(ResultState.Done(empty, form, here), locationSimulated = false))
    }

    @Test
    fun aSimulatedLocationIsNotThePhone() {
        assertFalse(isNothingNearby(ResultState.Done(empty, form, here), locationSimulated = true))
    }

    @Test
    fun anAreaIsNotThePhone() {
        assertFalse(isNothingNearby(ResultState.Done(empty, form), locationSimulated = false))
    }

    @Test
    fun placesOutsideTheBudgetAreStillNearby() {
        val priced = SearchOutcome.NoResults(withoutPriceFilter = true)
        assertFalse(
            isNothingNearby(ResultState.Done(priced, form, here), locationSimulated = false)
        )
    }

    @Test
    fun otherProblemsSayNothingAboutPlaces() {
        listOf(SearchOutcome.NoAspectDetected, SearchOutcome.DataUnavailable).forEach {
            assertFalse(
                isNothingNearby(ResultState.Done(it, form, here), locationSimulated = false)
            )
        }
    }
}
