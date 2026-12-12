package io.github.ambatucodedev.betah.ui.format

import io.github.ambatucodedev.betah.core.model.Aspect
import io.github.ambatucodedev.betah.core.model.AspectCount
import io.github.ambatucodedev.betah.core.model.PriceRange
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DetailCopyTest {

    @Test
    fun titles() {
        assertEquals(
            listOf("Colokan", "Suasana sepi", "Wifi", "Parkir", "Harga"),
            DETAIL_ASPECTS.map(::detailAspectTitle)
        )
    }

    @Test
    fun sentences() {
        assertEquals(
            "8 dari 10 ulasan bilang gampang dapat colokan",
            detailAspectSentence(Aspect.POWER_OUTLET, AspectCount(8, 2))
        )
        assertEquals(
            "7 dari 9 ulasan bilang tenang buat kerja",
            detailAspectSentence(Aspect.CROWD, AspectCount(7, 2))
        )
        assertEquals(
            "6 dari 9 ulasan bilang lancar",
            detailAspectSentence(Aspect.WIFI, AspectCount(6, 3))
        )
        assertEquals(
            "4 dari 5 ulasan bilang gampang parkir",
            detailAspectSentence(Aspect.PARKING, AspectCount(4, 1))
        )
        assertEquals(
            "3 dari 4 ulasan bilang harganya terjangkau",
            detailAspectSentence(Aspect.PRICE, AspectCount(3, 1))
        )
    }

    @Test
    fun littleData() {
        assertEquals(
            "1 dari 2 ulasan bilang gampang parkir",
            detailAspectSentence(Aspect.PARKING, AspectCount(1, 1))
        )
        assertEquals(
            "1 dari 1 ulasan bilang lancar",
            detailAspectSentence(Aspect.WIFI, AspectCount(1, 0))
        )
        assertEquals("Baru 2 ulasan, belum banyak", littleDataNote(AspectCount(1, 1)))
        assertEquals("Baru 1 ulasan, belum banyak", littleDataNote(AspectCount(0, 1)))
        assertNull(littleDataNote(AspectCount(2, 1)))
        assertEquals(
            "Belum ada yang bahas",
            detailAspectSentence(Aspect.PARKING, AspectCount(0, 0))
        )
        assertNull(littleDataNote(AspectCount(0, 0)))
        assertNull(littleDataNote(AspectCount(5, 2)))
    }

    @Test
    fun segmentsUpToTen() =
        assertEquals(List(8) { true } + List(2) { false }, segmentFill(AspectCount(8, 2)))

    @Test
    fun segmentsScaleAboveTen() =
        assertEquals(List(7) { true } + List(3) { false }, segmentFill(AspectCount(14, 6)))

    @Test
    fun segmentsEmpty() = assertEquals(emptyList<Boolean>(), segmentFill(AspectCount(0, 0)))

    @Test
    fun price() {
        assertEquals("Rp25.000–Rp40.000 per orang", formatPriceLong(PriceRange(25_000, 40_000)))
        assertEquals("Rp25.000 per orang", formatPriceLong(PriceRange(25_000, 25_000)))
        assertEquals("Harga dicek 20 Nov 2026", priceCheckedLine(LocalDate.of(2026, 11, 20)))
    }

    @Test
    fun distance() = assertEquals("± 0,6 km dari lokasimu", distanceFromYou(0.6))
}
