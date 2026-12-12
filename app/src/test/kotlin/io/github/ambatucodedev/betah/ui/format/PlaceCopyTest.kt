package io.github.ambatucodedev.betah.ui.format

import io.github.ambatucodedev.betah.core.model.Aspect
import io.github.ambatucodedev.betah.core.model.AspectCount
import io.github.ambatucodedev.betah.core.model.GeoPoint
import io.github.ambatucodedev.betah.core.model.OpenState
import io.github.ambatucodedev.betah.core.model.PlaceResult
import io.github.ambatucodedev.betah.core.model.PriceRange
import io.github.ambatucodedev.betah.core.model.RequestedAspect
import io.github.ambatucodedev.betah.core.model.TravelAdvice
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PlaceCopyTest {

    @Test
    fun distanceUsesOneDecimalWithComma() {
        assertEquals("± 0,6 km", formatDistance(0.6))
        assertEquals("± 12,0 km", formatDistance(12.0))
    }

    @Test
    fun distanceRoundsHalfUpWithoutDoubleError() {
        assertEquals("± 0,7 km", formatDistance(0.65))
    }

    @Test
    fun distanceNeverShowsZero() {
        assertEquals("± 0,1 km", formatDistance(0.01))
    }

    @Test
    fun openStateLabels() {
        assertEquals("Buka sekarang", openStateLabel(OpenState.OPEN))
        assertEquals("Sedang tutup", openStateLabel(OpenState.CLOSED_NOW))
        assertEquals("Belum tahu buka", openStateLabel(OpenState.UNKNOWN))
    }

    @Test
    fun priceShortRange() {
        assertEquals("Rp25–40 rb", formatPriceShort(PriceRange(25_000, 40_000)))
    }

    @Test
    fun priceSingleValueWhenMinEqualsMax() {
        assertEquals("Rp25 rb", formatPriceShort(PriceRange(25_000, 25_000)))
    }

    @Test
    fun priceKeepsOneDecimalAndThousandsDot() {
        assertEquals("Rp25,5–40 rb", formatPriceShort(PriceRange(25_500, 40_000)))
        assertEquals("Rp1.200–1.500 rb", formatPriceShort(PriceRange(1_200_000, 1_500_000)))
    }

    @Test
    fun aspectNames() {
        assertEquals(
            listOf("Colokan", "Wifi", "Harga", "Suasana", "Parkir"),
            Aspect.entries.map(::aspectName)
        )
    }

    @Test
    fun evidenceCountsMatchingReviews() {
        val p = place(
            aspects = mapOf(
                Aspect.POWER_OUTLET to AspectCount(8, 2),
                Aspect.CROWD to AspectCount(7, 2)
            )
        )
        assertEquals(
            "Colokan: 8 dari 10 ulasan positif",
            evidenceLine(p, RequestedAspect.POWER_OUTLET)
        )
        assertEquals("Suasana: 7 dari 9 bilang sepi", evidenceLine(p, RequestedAspect.QUIET))
        assertEquals("Suasana: 2 dari 9 bilang rame", evidenceLine(p, RequestedAspect.LIVELY))
    }

    @Test
    fun evidenceWithLittleData() {
        val p = place(aspects = mapOf(Aspect.POWER_OUTLET to AspectCount(2, 0)))
        assertEquals(
            "Colokan: 2 dari 2 ulasan positif · belum banyak",
            evidenceLine(p, RequestedAspect.POWER_OUTLET)
        )
    }

    @Test
    fun evidenceWithZeroReviewsForTheAspect() {
        val p = place(aspects = mapOf(Aspect.WIFI to AspectCount(0, 0)))
        assertEquals("Wifi: belum ada ulasan", evidenceLine(p, RequestedAspect.WIFI))
    }

    @Test
    fun evidenceIsNullForAPlaceWithoutReviews() {
        assertNull(evidenceLine(place(aspects = emptyMap()), RequestedAspect.POWER_OUTLET))
    }

    @Test
    fun metaLineJoinsDistanceOpenStateAndPrice() {
        val p =
            place(
                distanceKm = 0.6,
                openState = OpenState.OPEN,
                priceRange = PriceRange(25_000, 40_000)
            )
        assertEquals("± 0,6 km · Buka sekarang · Rp25–40 rb", placeMetaLine(p))
    }

    @Test
    fun metaLineSkipsMissingPrice() {
        val p = place(distanceKm = 1.8, openState = OpenState.UNKNOWN, priceRange = null)
        assertEquals("± 1,8 km · Belum tahu buka", placeMetaLine(p))
    }

    private fun place(
        aspects: Map<Aspect, AspectCount> = emptyMap(),
        distanceKm: Double = 1.0,
        openState: OpenState = OpenState.OPEN,
        priceRange: PriceRange? = null
    ) = PlaceResult(
        id = "p1",
        name = "Kopi Teduh",
        location = GeoPoint(-6.2, 106.8),
        distanceKm = distanceKm,
        score = if (aspects.isEmpty()) null else 0.8f,
        isWeakMatch = false,
        aspects = aspects,
        quote = null,
        priceRange = priceRange,
        priceCheckedAt = null,
        openState = openState,
        isSample = false,
        risk = 0.5f,
        travelAdvice = TravelAdvice.WALK
    )
}
