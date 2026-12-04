package io.github.ambatucodedev.betah.core.data.search

import io.github.ambatucodedev.betah.core.data.BundleAreaSource
import io.github.ambatucodedev.betah.core.data.TestBundles.bundle
import io.github.ambatucodedev.betah.core.data.TestBundles.place
import io.github.ambatucodedev.betah.core.data.TestBundles.query
import io.github.ambatucodedev.betah.core.data.TestBundles.repository
import io.github.ambatucodedev.betah.core.data.TestBundles.review
import io.github.ambatucodedev.betah.core.data.TestBundles.sentence
import io.github.ambatucodedev.betah.core.data.risk.RuleRiskPredictor
import io.github.ambatucodedev.betah.core.model.Aspect
import io.github.ambatucodedev.betah.core.model.RequestedAspect
import io.github.ambatucodedev.betah.core.model.SearchNotice
import io.github.ambatucodedev.betah.core.testing.FakeUserReviews
import io.github.ambatucodedev.betah.core.testing.FakeWeatherSource
import io.github.ambatucodedev.betah.core.testing.KeywordAspectClassifier
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class BundleGetPlaceDetailTest {
    private val repository = repository(
        bundle(
            place(
                "p1",
                0.4,
                review("r1", "2026-11-01", sentence("Colokan rebutan.", "colokan" to "neg")),
                review(
                    "r2",
                    "2026-11-10",
                    sentence(
                        "Wifi kenceng, colokan banyak.",
                        "wifi" to "pos",
                        "colokan" to "pos"
                    )
                )
            )
        )
    )
    private val userReviews = FakeUserReviews()

    private val detail = BundleGetPlaceDetail(
        catalogRepository = repository,
        classifier = KeywordAspectClassifier(),
        weatherSource = FakeWeatherSource(),
        riskPredictor = RuleRiskPredictor(),
        userReviews = userReviews,
        dispatcher = Dispatchers.Unconfined
    )

    @Test
    fun loadsPlaceWithQuotesPerAspectAndUserReview() = runTest {
        userReviews.save(userReviews.analyze("p1", "Sepi."))

        val result = detail("p1", query(aspects = setOf(RequestedAspect.POWER_OUTLET)))!!

        assertEquals("Wifi kenceng, colokan banyak.", result.place.quote)
        assertEquals(
            mapOf(
                Aspect.POWER_OUTLET to "Wifi kenceng, colokan banyak.",
                Aspect.WIFI to "Wifi kenceng, colokan banyak."
            ),
            result.quotes
        )
        assertEquals("Sepi.", result.userReview?.text)
        assertEquals(setOf(SearchNotice.WEATHER_UNAVAILABLE), result.notices)
    }

    @Test
    fun unknownPlaceIsNull() = runTest {
        assertNull(detail("nope", query(aspects = setOf(RequestedAspect.WIFI))))
    }

    @Test
    fun areasComeFromTheBundle() = runTest {
        assertEquals(listOf("tebet"), BundleAreaSource(repository).areas().map { it.id })
    }
}
