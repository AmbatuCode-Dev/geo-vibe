package io.github.ambatucodedev.betah.core.data.search

import io.github.ambatucodedev.betah.core.data.TestBundles.bundle
import io.github.ambatucodedev.betah.core.data.TestBundles.place
import io.github.ambatucodedev.betah.core.data.TestBundles.query
import io.github.ambatucodedev.betah.core.data.TestBundles.repository
import io.github.ambatucodedev.betah.core.data.TestBundles.review
import io.github.ambatucodedev.betah.core.data.TestBundles.sentence
import io.github.ambatucodedev.betah.core.data.bundle.BundleJson
import io.github.ambatucodedev.betah.core.data.bundle.CatalogRepository
import io.github.ambatucodedev.betah.core.data.risk.RuleRiskPredictor
import io.github.ambatucodedev.betah.core.model.AspectClassifier
import io.github.ambatucodedev.betah.core.model.OpenState
import io.github.ambatucodedev.betah.core.model.PriceRange
import io.github.ambatucodedev.betah.core.model.RequestedAspect
import io.github.ambatucodedev.betah.core.model.SearchNotice
import io.github.ambatucodedev.betah.core.model.SearchOutcome
import io.github.ambatucodedev.betah.core.model.SearchQuery
import io.github.ambatucodedev.betah.core.model.TravelAdvice
import io.github.ambatucodedev.betah.core.model.Weather
import io.github.ambatucodedev.betah.core.model.WeatherSetting
import io.github.ambatucodedev.betah.core.testing.FakeAspectClassifier
import io.github.ambatucodedev.betah.core.testing.FakeWeatherSource
import io.github.ambatucodedev.betah.core.testing.KeywordAspectClassifier
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** The MVP rules (PRD 5.1 and 11), with TF-IDF switched off. See [HybridRetrievalTest]. */
class BundleSearchPlacesTest {
    private val weatherSource = FakeWeatherSource()

    private fun search(
        bundle: BundleJson,
        classifier: AspectClassifier = KeywordAspectClassifier()
    ) = search(repository(bundle), classifier)

    private fun search(repository: CatalogRepository, classifier: AspectClassifier) =
        BundleSearchPlaces(
            catalogRepository = repository,
            classifier = classifier,
            weatherSource = weatherSource,
            riskPredictor = RuleRiskPredictor(),
            hybridRetrieval = false,
            dispatcher = Dispatchers.Unconfined
        )

    private suspend fun results(bundle: BundleJson, query: SearchQuery): SearchOutcome.Results =
        search(bundle)(query) as SearchOutcome.Results

    private val wifiGood = review("good", "2026-11-10", sentence("Wifi kenceng.", "wifi" to "pos"))
    private val wifiBad = review("bad", "2026-11-11", sentence("Wifi lemot.", "wifi" to "neg"))

    @Test
    fun ranksByScoreAndKeepsAtMostThree() = runTest {
        val bundle = bundle(
            place(
                "weak",
                0.2,
                review("w1", "2026-11-01", sentence("Wifi putus.", "wifi" to "neg"))
            ),
            place(
                "best",
                0.9,
                review("b1", "2026-11-01", sentence("Wifi kenceng.", "wifi" to "pos")),
                review("b2", "2026-11-02", sentence("Wifi stabil.", "wifi" to "pos"))
            ),
            place(
                "mid-near",
                0.3,
                review("m1", "2026-11-01", sentence("Wifi ok.", "wifi" to "pos"))
            ),
            place("mid-far", 0.6, review("m2", "2026-11-01", sentence("Wifi ok.", "wifi" to "pos")))
        )

        val outcome = results(bundle, query(aspects = setOf(RequestedAspect.WIFI)))

        // Equal scores are ordered by distance.
        assertEquals(listOf("best", "mid-near", "mid-far"), outcome.places.map { it.id })
        assertEquals(setOf(RequestedAspect.WIFI), outcome.searchedAspects)
    }

    @Test
    fun leavesOutPlacesOutsideTheRadiusAndClosedForGood() = runTest {
        val bundle = bundle(
            place("near", 0.5, wifiGood),
            place("far", 2.5, wifiBad),
            place(
                "closed",
                0.1,
                review("c1", "2026-11-01", sentence("a")),
                status = "closed_permanently"
            )
        )

        val outcome = results(bundle, query(aspects = setOf(RequestedAspect.WIFI)))

        assertEquals(listOf("near"), outcome.places.map { it.id })
    }

    @Test
    fun priceFilterKeepsOverlappingRangesOnly() = runTest {
        val bundle = bundle(
            place("cheap", 0.2, wifiGood, price = 10_000..20_000),
            place("pricey", 0.3, wifiBad, price = 50_000..80_000),
            place("unknown", 0.4, review("u1", "2026-11-01", sentence("x")), price = null)
        )

        val outcome = results(
            bundle,
            query(aspects = setOf(RequestedAspect.WIFI), priceRange = PriceRange(15_000, 30_000))
        )

        assertEquals(listOf("cheap"), outcome.places.map { it.id })
    }

    @Test
    fun noResultsSaysWhetherThePriceFilterIsTheCause() = runTest {
        val bundle = bundle(place("pricey", 0.3, wifiGood, price = 50_000..80_000))
        val wifi = setOf(RequestedAspect.WIFI)

        assertEquals(
            SearchOutcome.NoResults(withoutPriceFilter = true),
            search(bundle)(query(aspects = wifi, priceRange = PriceRange(10_000, 20_000)))
        )
        assertEquals(
            SearchOutcome.NoResults(withoutPriceFilter = false),
            search(bundle)(query(aspects = wifi, radiusKm = 0.1))
        )
    }

    @Test
    fun readsAspectsFromTextAndQuotesTheNewestMatchingSentence() = runTest {
        val bundle = bundle(
            place(
                "p1",
                0.2,
                review("old", "2026-10-01", sentence("Sepi banget dulu.", "keramaian" to "pos")),
                review(
                    "new",
                    "2026-11-01",
                    sentence("Masih sepi dan tenang.", "keramaian" to "pos")
                ),
                review("newest", "2026-11-20", sentence("Wifi kenceng.", "wifi" to "pos"))
            )
        )

        val outcome = results(bundle, query(text = "cari yang sepi"))
        val place = outcome.places.single()

        assertEquals(setOf(RequestedAspect.QUIET), outcome.searchedAspects)
        assertEquals("Masih sepi dan tenang.", place.quote)
        assertFalse(place.isWeakMatch)
    }

    @Test
    fun livelyQuotesNegativeCrowdSentencesAndMarksQuietPlacesWeak() = runTest {
        val bundle = bundle(
            place("quiet", 0.2, review("q", "2026-11-01", sentence("Sepi.", "keramaian" to "pos"))),
            place(
                "busy",
                0.4,
                review(
                    "b",
                    "2026-11-01",
                    sentence(
                        "Rame banget.",
                        "keramaian" to "neg"
                    )
                )
            )
        )

        val outcome = results(bundle, query(aspects = setOf(RequestedAspect.LIVELY)))

        assertEquals(listOf("busy", "quiet"), outcome.places.map { it.id })
        assertEquals("Rame banget.", outcome.places[0].quote)
        assertNull(outcome.places[1].quote)
        assertTrue(outcome.places[1].isWeakMatch)
    }

    @Test
    fun stoppingOutcomes() = runTest {
        val bundle = bundle(place("p1", 0.2, wifiGood))

        assertEquals(SearchOutcome.NoAspectDetected, search(bundle)(query(text = "tempat enak")))
        assertEquals(
            SearchOutcome.QueryTooLong,
            search(bundle)(query(text = List(40) { "sepi" }.joinToString(" ")))
        )
        assertEquals(
            SearchOutcome.ClassifierUnavailable,
            search(bundle, FakeAspectClassifier(unavailable = true))(query(text = "sepi"))
        )
        val broken = CatalogRepository({ "not json" }, Dispatchers.Unconfined)
        assertEquals(
            SearchOutcome.DataUnavailable,
            search(broken, KeywordAspectClassifier())(query(text = "sepi"))
        )
    }

    @Test
    fun classifierFailureWithButtonsStillSearches() = runTest {
        val outcome = search(
            bundle(place("p1", 0.2, wifiGood)),
            FakeAspectClassifier(unavailable = true)
        )(
            query(text = "sepi", aspects = setOf(RequestedAspect.WIFI))
        ) as SearchOutcome.Results

        assertTrue(SearchNotice.CLASSIFIER_UNAVAILABLE in outcome.notices)
    }

    @Test
    fun withoutReviewsNearbyShowsNearestPlacesWithoutScores() = runTest {
        val bundle = bundle(
            place("osm-far", 1.0, openingHours = null),
            place("osm-near", 0.5),
            place("reviewed-elsewhere", 5.0, wifiGood)
        )

        val outcome = results(bundle, query(aspects = setOf(RequestedAspect.WIFI)))

        assertEquals(listOf("osm-near", "osm-far"), outcome.places.map { it.id })
        assertTrue(
            outcome.places.all {
                it.score == null && it.aspects.isEmpty() && it.quote == null
            }
        )
        assertTrue(SearchNotice.NO_REVIEWS_NEARBY in outcome.notices)
        assertEquals(OpenState.UNKNOWN, outcome.places[1].openState)
    }

    @Test
    fun liveWeatherWithoutDataUsesHalfRiskAndDistanceAdvice() = runTest {
        val outcome =
            results(
                bundle(place("p1", 0.5, wifiGood)),
                query(aspects = setOf(RequestedAspect.WIFI))
            )
        val place = outcome.places.single()

        assertTrue(SearchNotice.WEATHER_UNAVAILABLE in outcome.notices)
        assertEquals(0.5f, place.risk, 0f)
        assertEquals(TravelAdvice.WALK, place.travelAdvice)
    }

    @Test
    fun simulatedRainRaisesTheRisk() = runTest {
        val rainy = query(aspects = setOf(RequestedAspect.WIFI))
            .copy(weather = WeatherSetting.Fixed(Weather(rainMmPerHour = 4.0, temperatureC = 26.0)))

        val outcome = results(bundle(place("p1", 0.5, wifiGood)), rainy)
        val place = outcome.places.single()

        assertTrue(outcome.notices.isEmpty())
        assertEquals(0.5f, place.risk, 0f)
        assertEquals(TravelAdvice.PUBLIC_TRANSPORT, place.travelAdvice)
        // Fixed weather never asks the weather source.
        assertTrue(weatherSource.locations.isEmpty())
    }

    @Test
    fun offlineModeKeepsTheNetworkOff() = runTest {
        weatherSource.weather = Weather(rainMmPerHour = 0.0, temperatureC = 30.0)
        val offline = query(aspects = setOf(RequestedAspect.WIFI)).copy(offline = true)

        val place = results(bundle(place("p1", 0.5, wifiGood)), offline).places.single()

        assertEquals(listOf(false), weatherSource.allowNetwork)
        assertEquals(0.2f, place.risk, 0f)
        assertEquals(0.7f * (2f / 3f) + 0.3f * 0.8f, place.score!!, 1e-6f)
    }
}
