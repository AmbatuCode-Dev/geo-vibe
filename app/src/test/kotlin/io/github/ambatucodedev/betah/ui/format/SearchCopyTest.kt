package io.github.ambatucodedev.betah.ui.format

import io.github.ambatucodedev.betah.core.model.PlaceResult
import io.github.ambatucodedev.betah.core.model.RequestedAspect
import io.github.ambatucodedev.betah.core.model.SearchNotice
import io.github.ambatucodedev.betah.core.testing.SampleData
import io.github.ambatucodedev.betah.ui.search.Crowd
import io.github.ambatucodedev.betah.ui.search.PricePreset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SearchCopyTest {

    private fun place(weak: Boolean): PlaceResult = SampleData.quietCafe.copy(isWeakMatch = weak)

    @Test
    fun radius() {
        assertEquals("2 km", formatRadius(2.0))
        assertEquals("0,5 km", formatRadius(0.5))
        assertEquals("1,5 km", formatRadius(1.5))
    }

    @Test
    fun chipLabels() {
        assertEquals("Colokan", chipLabel(RequestedAspect.POWER_OUTLET))
        assertEquals("Wifi kencang", chipLabel(RequestedAspect.WIFI))
        assertEquals("Parkir", chipLabel(RequestedAspect.PARKING))
        assertEquals("Murah menurut ulasan", chipLabel(RequestedAspect.PRICE))
    }

    @Test
    fun budgetHelperNamesThePriceChip() {
        assertEquals(
            "Terpisah dari chip \"Murah menurut ulasan\": budget = angka harga, " +
                "chip = apa kata ulasan.",
            budgetHelperText()
        )
    }

    @Test
    fun aspectLabels() {
        assertEquals(
            listOf("Colokan", "Wifi", "Sepi", "Rame", "Parkir", "Harga"),
            listOf(
                RequestedAspect.POWER_OUTLET,
                RequestedAspect.WIFI,
                RequestedAspect.QUIET,
                RequestedAspect.LIVELY,
                RequestedAspect.PARKING,
                RequestedAspect.PRICE
            ).map(::requestedAspectLabel)
        )
    }

    @Test
    fun crowdLabels() {
        assertEquals(listOf("Sepi", "Bebas", "Rame"), Crowd.entries.map(::crowdLabel))
    }

    @Test
    fun priceLabels() {
        assertEquals(
            listOf(
                "Semua harga",
                "Di bawah Rp25.000",
                "Rp25.000–Rp50.000",
                "Rp50.000–Rp100.000",
                "Di atas Rp100.000"
            ),
            PricePreset.entries.map(::priceFieldLabel)
        )
        assertEquals(
            listOf(null, "di bawah Rp25 rb", "Rp25–50 rb", "Rp50–100 rb", "di atas Rp100 rb"),
            PricePreset.entries.map(::priceShortLabel)
        )
    }

    @Test
    fun summaryLine() {
        val aspects = setOf(RequestedAspect.QUIET, RequestedAspect.POWER_OUTLET)
        assertEquals(
            "Colokan · Sepi · ± 2 km · Rp25–50 rb",
            querySummaryLine(aspects, 2.0, PricePreset.FROM_25K_TO_50K)
        )
        assertEquals("Colokan · Sepi · ± 2 km", querySummaryLine(aspects, 2.0, PricePreset.ALL))
    }

    @Test
    fun headlineMixed() {
        assertEquals(
            "2 tempat cocok, 1 kurang cocok",
            resultsHeadline(listOf(place(false), place(false), place(true)), emptySet())
        )
    }

    @Test
    fun headlineAllStrong() {
        assertEquals("3 tempat cocok", resultsHeadline(List(3) { place(false) }, emptySet()))
    }

    @Test
    fun headlineAllWeak() {
        assertEquals("3 tempat kurang cocok", resultsHeadline(List(3) { place(true) }, emptySet()))
    }

    @Test
    fun headlineNoReviews() {
        assertEquals(
            "3 tempat terdekat",
            resultsHeadline(List(3) { place(false) }, setOf(SearchNotice.NO_REVIEWS_NEARBY))
        )
    }

    @Test
    fun noResultsWithPrice() {
        assertEquals(
            "Di radius 2 km belum ada tempat dengan harga Rp25.000–Rp50.000. Coba tanpa filter " +
                "harga; tempat yang muncul akan ditandai kurang cocok.",
            noResultsBody(2.0, PricePreset.FROM_25K_TO_50K, withoutPriceFilter = true)
        )
    }

    @Test
    fun noResultsWithoutPrice() {
        assertEquals(
            "Di radius 2 km belum ada tempat yang cocok. Coba perbesar radius atau pilih " +
                "kebutuhan lain.",
            noResultsBody(2.0, PricePreset.ALL, withoutPriceFilter = false)
        )
    }

    @Test
    fun noResultsUnder() {
        assertTrue(
            noResultsBody(1.0, PricePreset.UNDER_25K, withoutPriceFilter = true)
                .startsWith("Di radius 1 km belum ada tempat dengan harga di bawah Rp25.000.")
        )
    }

    @Test
    fun allPriceShortLabelIsNull() {
        assertNull(priceShortLabel(PricePreset.ALL))
    }
}
