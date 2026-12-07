package io.github.ambatucodedev.betah.core.data.search

import io.github.ambatucodedev.betah.core.data.TestBundles.bundle
import io.github.ambatucodedev.betah.core.data.TestBundles.place
import io.github.ambatucodedev.betah.core.data.TestBundles.query
import io.github.ambatucodedev.betah.core.data.TestBundles.repository
import io.github.ambatucodedev.betah.core.data.TestBundles.review
import io.github.ambatucodedev.betah.core.data.TestBundles.sentence
import io.github.ambatucodedev.betah.core.data.bundle.BundleJson
import io.github.ambatucodedev.betah.core.data.bundle.BundleParser
import io.github.ambatucodedev.betah.core.data.risk.RuleRiskPredictor
import io.github.ambatucodedev.betah.core.model.RequestedAspect
import io.github.ambatucodedev.betah.core.model.SearchOutcome
import io.github.ambatucodedev.betah.core.model.SearchQuery
import io.github.ambatucodedev.betah.core.testing.FakeWeatherSource
import io.github.ambatucodedev.betah.core.testing.KeywordAspectClassifier
import kotlin.math.ln
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** TF-IDF similarity and quotes (PRD 11, P1-1). */
class HybridRetrievalTest {
    private suspend fun results(bundle: BundleJson, query: SearchQuery) = BundleSearchPlaces(
        catalogRepository = repository(bundle),
        classifier = KeywordAspectClassifier(),
        weatherSource = FakeWeatherSource(),
        riskPredictor = RuleRiskPredictor(),
        dispatcher = Dispatchers.Unconfined
    )(query) as SearchOutcome.Results

    @Test
    fun idfFollowsThePrdFormula() {
        val catalog = BundleParser.parse(
            BundleParser.encode(
                bundle(
                    place(
                        "p1",
                        0.1,
                        review(
                            "r1",
                            "2026-11-01",
                            sentence("wifi kenceng"),
                            sentence("wifi lemot")
                        ),
                        review("r2", "2026-11-02", sentence("sepi"))
                    )
                )
            )
        )

        assertEquals(ln(4.0 / 3.0) + 1, catalog.tfIdf.idf("wifi")!!, 1e-9)
        assertEquals(ln(4.0 / 2.0) + 1, catalog.tfIdf.idf("sepi")!!, 1e-9)
        assertNull(catalog.tfIdf.idf("parkir"))
    }

    @Test
    fun quoteIsTheMostSimilarMatchingSentence() = runTest {
        val bundle = bundle(
            place(
                "p1",
                0.2,
                review("new", "2026-11-20", sentence("Sepi banget.", "keramaian" to "pos")),
                review(
                    "old",
                    "2026-10-01",
                    sentence("Sepi, buat skripsian.", "keramaian" to "pos")
                ),
                // Shares "skripsian" but its label does not match, so it is never the quote.
                review("other", "2026-11-25", sentence("Skripsian? Wifi lemot.", "wifi" to "neg"))
            )
        )

        val place = results(bundle, query(text = "tempat sepi buat skripsian")).places.single()

        assertEquals("Sepi, buat skripsian.", place.quote)
    }

    @Test
    fun similarityLiftsThePlaceWhoseReviewsSoundLikeTheQuery() = runTest {
        fun sepi(id: String, text: String) =
            review(id, "2026-11-01", sentence(text, "keramaian" to "pos"))
        val bundle = bundle(
            place("near", 0.2, sepi("a", "Sepi.")),
            place("echo", 0.6, sepi("b", "Sepi, cocok buat skripsian."))
        )

        val outcome = results(bundle, query(text = "sepi buat skripsian"))

        // Same aspect score; the nearer place would win without similarity.
        assertEquals(listOf("echo", "near"), outcome.places.map { it.id })
    }

    @Test
    fun withoutTextSimilarityIsZeroAndTheNewestMatchIsQuoted() = runTest {
        val bundle = bundle(
            place(
                "p1",
                0.2,
                review("old", "2026-10-01", sentence("Wifi kenceng banget.", "wifi" to "pos")),
                review("new", "2026-11-01", sentence("Wifi stabil.", "wifi" to "pos"))
            )
        )

        val place = results(bundle, query(aspects = setOf(RequestedAspect.WIFI))).places.single()

        // 0.5 × aspect (3/4) + 0.2 × 0 + 0.3 × (1 − 0.5)
        assertEquals(0.5f * 0.75f + 0.3f * 0.5f, place.score!!, 1e-6f)
        assertEquals("Wifi stabil.", place.quote)
    }

    @Test
    fun prdWorkedExample() {
        assertEquals(0.69f, Scoring.finalScore(0.7f, 0.5f, 0.2f), 1e-6f)
    }
}
