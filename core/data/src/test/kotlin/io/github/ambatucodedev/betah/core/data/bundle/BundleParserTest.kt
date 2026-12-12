package io.github.ambatucodedev.betah.core.data.bundle

import io.github.ambatucodedev.betah.core.data.TestBundles
import io.github.ambatucodedev.betah.core.data.TestBundles.bundle
import io.github.ambatucodedev.betah.core.data.TestBundles.place
import io.github.ambatucodedev.betah.core.data.TestBundles.review
import io.github.ambatucodedev.betah.core.data.TestBundles.sentence
import io.github.ambatucodedev.betah.core.model.Aspect
import io.github.ambatucodedev.betah.core.model.AspectCount
import io.github.ambatucodedev.betah.core.model.DataUnavailableException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BundleParserTest {
    private fun parse(bundle: BundleJson) = BundleParser.parse(BundleParser.encode(bundle))

    @Test
    fun shippedBundleIsValid() {
        val catalog = BundleParser.parse(TestBundles.shippedBundleText())

        assertEquals(listOf("tebet", "rawamangun"), catalog.areas.map { it.id })
        assertEquals(false, catalog.place("skypasta-tebet")?.isSample)
        assertEquals(true, catalog.place("sample-menteng-tanpa-ulasan")?.isSample)
        assertNull(catalog.place("sample-tutup-permanen"))
    }

    @Test
    fun countsLabelledSentencesPerAspect() {
        val catalog = parse(
            bundle(
                place(
                    "p1",
                    0.1,
                    review("r1", "2026-11-01", sentence("a", "colokan" to "pos", "wifi" to "neg")),
                    review("r2", "2026-11-02", sentence("b", "colokan" to "pos"), sentence("c"))
                )
            )
        )

        val counts = catalog.place("p1")!!.aspectCounts

        assertEquals(AspectCount(2, 0), counts[Aspect.POWER_OUTLET])
        assertEquals(AspectCount(0, 1), counts[Aspect.WIFI])
        assertEquals(AspectCount(0, 0), counts[Aspect.PARKING])
    }

    @Test
    fun ordersSentencesNewestFirst() {
        val catalog = parse(
            bundle(
                place(
                    "p1",
                    0.1,
                    review("old", "2026-10-01", sentence("lama")),
                    review("new", "2026-11-01", sentence("baru satu"), sentence("baru dua"))
                )
            )
        )

        assertEquals(
            listOf("baru satu", "baru dua", "lama"),
            catalog.place("p1")!!.sentences.map { it.text }
        )
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsSyntheticReviewOnRealPlace() {
        parse(bundle(place("p1", 0.1, review("r1", "2026-11-01", sentence("a")), isSample = false)))
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsUnknownLabel() {
        parse(bundle(place("p1", 0.1, review("r1", "2026-11-01", sentence("a", "wifi" to "good")))))
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsDuplicatePlaceIds() {
        parse(bundle(place("p1", 0.1), place("p1", 0.2)))
    }

    @Test
    fun repositoryReportsBrokenDataAndRetries() = runTest {
        var text = "{ broken"
        val repository = CatalogRepository({ text }, Dispatchers.Unconfined)

        val failure = runCatching { repository.dataVersion() }.exceptionOrNull()
        text = BundleParser.encode(bundle(place("p1", 0.1)))

        assertTrue(failure is DataUnavailableException)
        assertEquals("test", repository.dataVersion())
    }
}
