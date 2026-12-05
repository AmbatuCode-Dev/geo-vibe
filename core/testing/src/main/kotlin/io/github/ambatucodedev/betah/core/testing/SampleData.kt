package io.github.ambatucodedev.betah.core.testing

import io.github.ambatucodedev.betah.core.model.Area
import io.github.ambatucodedev.betah.core.model.Aspect
import io.github.ambatucodedev.betah.core.model.AspectCount
import io.github.ambatucodedev.betah.core.model.GeoPoint
import io.github.ambatucodedev.betah.core.model.OpenState
import io.github.ambatucodedev.betah.core.model.PlaceResult
import io.github.ambatucodedev.betah.core.model.PriceRange
import io.github.ambatucodedev.betah.core.model.RequestedAspect
import io.github.ambatucodedev.betah.core.model.SearchOutcome
import io.github.ambatucodedev.betah.core.model.SearchQuery
import io.github.ambatucodedev.betah.core.model.TravelAdvice
import java.time.LocalDate
import java.time.LocalDateTime

/**
 * Fictional data for previews, fakes, and tests. Every place is a sample, so the UI must label it
 * "Contoh" exactly as it would label the bundled sample places.
 */
object SampleData {
    val tebet = Area(id = "tebet", name = "Tebet", center = GeoPoint(-6.2262, 106.8583))
    val rawamangun =
        Area(id = "rawamangun", name = "Rawamangun", center = GeoPoint(-6.1937, 106.8885))
    val areas = listOf(tebet, rawamangun)

    val query = SearchQuery(
        location = tebet.center,
        radiusKm = 2.0,
        text = "sepi, banyak colokan",
        requestedAspects = emptySet(),
        priceRange = null,
        time = LocalDateTime.of(2026, 12, 7, 10, 0)
    )

    val quietCafe = PlaceResult(
        id = "sample-kopi-senja",
        name = "Kopi Senja Tebet",
        location = GeoPoint(-6.2291, 106.8551),
        distanceKm = 0.48,
        score = 0.78f,
        isWeakMatch = false,
        aspects = mapOf(
            Aspect.POWER_OUTLET to AspectCount(positive = 8, negative = 2),
            Aspect.WIFI to AspectCount(positive = 6, negative = 1),
            Aspect.PRICE to AspectCount(positive = 4, negative = 3),
            Aspect.CROWD to AspectCount(positive = 7, negative = 2),
            Aspect.PARKING to AspectCount(positive = 1, negative = 1)
        ),
        quote = "Colokan ada di tiap meja dan suasananya sepi, enak buat fokus.",
        priceRange = PriceRange(minRupiah = 25_000, maxRupiah = 40_000),
        priceCheckedAt = LocalDate.of(2026, 11, 20),
        openState = OpenState.OPEN,
        isSample = true,
        risk = 0.2f,
        travelAdvice = TravelAdvice.WALK
    )

    val workspace = PlaceResult(
        id = "sample-ruang-kerja",
        name = "Ruang Kerja Lapan",
        location = GeoPoint(-6.2210, 106.8622),
        distanceKm = 0.72,
        score = 0.64f,
        isWeakMatch = false,
        aspects = mapOf(
            Aspect.POWER_OUTLET to AspectCount(positive = 5, negative = 2),
            Aspect.WIFI to AspectCount(positive = 9, negative = 0),
            Aspect.PRICE to AspectCount(positive = 1, negative = 4),
            Aspect.CROWD to AspectCount(positive = 4, negative = 3),
            Aspect.PARKING to AspectCount(positive = 3, negative = 0)
        ),
        quote = "Colokannya lumayan banyak, cuma kadang rebutan pas sore.",
        priceRange = PriceRange(minRupiah = 35_000, maxRupiah = 60_000),
        priceCheckedAt = LocalDate.of(2026, 11, 18),
        openState = OpenState.UNKNOWN,
        isSample = true,
        risk = 0.2f,
        travelAdvice = TravelAdvice.WALK
    )

    val busyCafe = PlaceResult(
        id = "sample-warung-rame",
        name = "Warung Kopi Ramean",
        location = GeoPoint(-6.2335, 106.8507),
        distanceKm = 1.15,
        score = 0.41f,
        isWeakMatch = true,
        aspects = mapOf(
            Aspect.POWER_OUTLET to AspectCount(positive = 1, negative = 1),
            Aspect.CROWD to AspectCount(positive = 1, negative = 6),
            Aspect.PARKING to AspectCount(positive = 5, negative = 1)
        ),
        quote = null,
        priceRange = PriceRange(minRupiah = 10_000, maxRupiah = 25_000),
        priceCheckedAt = LocalDate.of(2026, 11, 20),
        openState = OpenState.CLOSED_NOW,
        isSample = true,
        risk = 0.2f,
        travelAdvice = TravelAdvice.MOTORBIKE
    )

    val results = SearchOutcome.Results(
        places = listOf(quietCafe, workspace, busyCafe),
        searchedAspects = setOf(RequestedAspect.QUIET, RequestedAspect.POWER_OUTLET)
    )
}
