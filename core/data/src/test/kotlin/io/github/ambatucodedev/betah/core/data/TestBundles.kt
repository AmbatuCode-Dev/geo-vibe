package io.github.ambatucodedev.betah.core.data

import io.github.ambatucodedev.betah.core.data.bundle.AreaJson
import io.github.ambatucodedev.betah.core.data.bundle.BundleJson
import io.github.ambatucodedev.betah.core.data.bundle.BundleParser
import io.github.ambatucodedev.betah.core.data.bundle.CatalogRepository
import io.github.ambatucodedev.betah.core.data.bundle.PlaceJson
import io.github.ambatucodedev.betah.core.data.bundle.ReviewJson
import io.github.ambatucodedev.betah.core.data.bundle.SentenceJson
import io.github.ambatucodedev.betah.core.model.GeoPoint
import io.github.ambatucodedev.betah.core.model.RequestedAspect
import io.github.ambatucodedev.betah.core.model.SearchQuery
import java.io.File
import java.time.LocalDateTime
import kotlinx.coroutines.Dispatchers

/** Builders for small bundles in tests. */
internal object TestBundles {
    val center = GeoPoint(-6.2262, 106.8583)

    /** Monday 10:00, not a holiday. */
    val monday: LocalDateTime = LocalDateTime.of(2026, 12, 7, 10, 0)

    fun sentence(text: String, vararg labels: Pair<String, String>) =
        SentenceJson(text, labels.toMap())

    fun review(
        id: String,
        createdAt: String,
        vararg sentences: SentenceJson,
        synthetic: Boolean = true
    ) = ReviewJson(
        id = id,
        createdAt = createdAt,
        source = "synthetic",
        license = "team-synthetic",
        synthetic = synthetic,
        sentences = sentences.toList()
    )

    /** A sample place [northKm] north of [center]. */
    fun place(
        id: String,
        northKm: Double,
        vararg reviews: ReviewJson,
        price: IntRange? = 20_000..40_000,
        openingHours: String? = "Mo-Su 08:00-22:00",
        status: String = "active",
        isSample: Boolean = true
    ) = PlaceJson(
        id = id,
        name = "Tempat $id",
        lat = center.lat + northKm / 111.2,
        lon = center.lon,
        priceMin = price?.first,
        priceMax = price?.last,
        priceCheckedAt = "2026-11-20",
        openingHours = openingHours,
        status = status,
        isSample = isSample,
        source = "synthetic",
        reviews = reviews.toList()
    )

    fun bundle(vararg places: PlaceJson, holidays: List<String> = emptyList()) = BundleJson(
        dataVersion = "test",
        areas = listOf(AreaJson("tebet", "Tebet", center.lat, center.lon)),
        holidays = holidays,
        places = places.toList()
    )

    fun repository(bundle: BundleJson) = CatalogRepository(
        reader = { BundleParser.encode(bundle) },
        ioDispatcher = Dispatchers.Unconfined
    )

    fun query(
        text: String = "",
        aspects: Set<RequestedAspect> = emptySet(),
        radiusKm: Double = 2.0,
        priceRange: io.github.ambatucodedev.betah.core.model.PriceRange? = null,
        time: LocalDateTime = monday
    ) = SearchQuery(
        location = center,
        radiusKm = radiusKm,
        text = text,
        requestedAspects = aspects,
        priceRange = priceRange,
        time = time
    )

    /** The bundle shipped in the APK. */
    fun shippedBundleText(): String = File("src/main/assets/bundle/bundle.json").readText()
}
