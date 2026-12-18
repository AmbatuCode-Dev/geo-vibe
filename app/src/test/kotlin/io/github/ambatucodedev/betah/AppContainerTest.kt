package io.github.ambatucodedev.betah

import io.github.ambatucodedev.betah.core.model.RequestedAspect
import io.github.ambatucodedev.betah.core.model.SearchOutcome
import io.github.ambatucodedev.betah.core.model.SearchQuery
import io.github.ambatucodedev.betah.core.model.Weather
import io.github.ambatucodedev.betah.core.testing.FakeUserReviews
import io.github.ambatucodedev.betah.core.testing.FakeWeatherSource
import io.github.ambatucodedev.betah.core.testing.KeywordAspectClassifier
import io.github.ambatucodedev.betah.location.FakeDeviceLocationSource
import java.io.File
import java.time.LocalDateTime
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AppContainerTest {
    private val weather = FakeWeatherSource(Weather(rainMmPerHour = 0.0, temperatureC = 30.0))
    private val classifier = KeywordAspectClassifier()
    private val reviews = FakeUserReviews(classifier)
    private val container = AppContainer(
        bundleReader = { File("../core/data/src/main/assets/bundle/bundle.json").readText() },
        aspectClassifier = classifier,
        weatherSource = weather,
        userReviews = reviews,
        locationSource = FakeDeviceLocationSource()
    )

    @Test
    fun searchesTheShippedData() = runTest {
        val tebet = container.areaSource.areas().first { it.id == "tebet" }
        val query = SearchQuery(
            location = tebet.center,
            radiusKm = 2.0,
            text = "sepi, banyak colokan",
            requestedAspects = emptySet(),
            priceRange = null,
            time = LocalDateTime.of(2026, 12, 7, 10, 0)
        )

        val outcome = container.searchPlaces(query) as SearchOutcome.Results

        assertEquals(
            setOf(RequestedAspect.QUIET, RequestedAspect.POWER_OUTLET),
            outcome.searchedAspects
        )
        assertTrue(outcome.places.any { !it.isSample })
        assertEquals(listOf(true), weather.allowNetwork.distinct())
        assertNotNull(container.getPlaceDetail(outcome.places.first().id, query))
    }

    @Test
    fun detailShowsTheUserReview() = runTest {
        val tebet = container.areaSource.areas().first { it.id == "tebet" }
        val query = SearchQuery(
            location = tebet.center,
            radiusKm = 2.0,
            text = "",
            requestedAspects = setOf(RequestedAspect.WIFI),
            priceRange = null,
            time = LocalDateTime.of(2026, 12, 7, 10, 0)
        )
        val placeId = (container.searchPlaces(query) as SearchOutcome.Results).places.first().id

        container.userReviews.save(container.userReviews.analyze(placeId, "Wifi kencang"))

        assertEquals("Wifi kencang", container.getPlaceDetail(placeId, query)?.userReview?.text)
    }
}
