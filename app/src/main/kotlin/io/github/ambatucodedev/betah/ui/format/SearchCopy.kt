package io.github.ambatucodedev.betah.ui.format

import io.github.ambatucodedev.betah.core.model.PlaceResult
import io.github.ambatucodedev.betah.core.model.RequestedAspect
import io.github.ambatucodedev.betah.core.model.SearchNotice
import io.github.ambatucodedev.betah.ui.search.Crowd
import io.github.ambatucodedev.betah.ui.search.PricePreset
import java.math.BigDecimal

// Copy for the Cari and Hasil screens (Figma 98:128, 98:182 and the "Keadaan" frames).

private const val SEPARATOR = " · "

/** Search radius as set by the user, for example "2 km" or "0,5 km". */
fun formatRadius(km: Double): String {
    val value = BigDecimal(km.toString()).stripTrailingZeros().toPlainString()
    return "${value.replace('.', ',')} km"
}

/** Labels of the aspect chips on Cari. */
fun chipLabel(aspect: RequestedAspect): String = when (aspect) {
    RequestedAspect.POWER_OUTLET -> "Colokan"
    RequestedAspect.WIFI -> "Wifi kencang"
    RequestedAspect.QUIET -> "Sepi"
    RequestedAspect.LIVELY -> "Rame"
    RequestedAspect.PARKING -> "Parkir"
    RequestedAspect.PRICE -> "Murah menurut ulasan"
}

/** Short names of what was searched, for the query summary and the Hasil pills. */
fun requestedAspectLabel(aspect: RequestedAspect): String = when (aspect) {
    RequestedAspect.POWER_OUTLET -> "Colokan"
    RequestedAspect.WIFI -> "Wifi"
    RequestedAspect.QUIET -> "Sepi"
    RequestedAspect.LIVELY -> "Rame"
    RequestedAspect.PARKING -> "Parkir"
    RequestedAspect.PRICE -> "Harga"
}

fun crowdLabel(crowd: Crowd): String = when (crowd) {
    Crowd.QUIET -> "Sepi"
    Crowd.ANY -> "Bebas"
    Crowd.LIVELY -> "Rame"
}

/** The Budget field and the price picker rows. */
fun priceFieldLabel(price: PricePreset): String = when (price) {
    PricePreset.ALL -> "Semua harga"
    PricePreset.UNDER_25K -> "Di bawah Rp25.000"
    PricePreset.FROM_25K_TO_50K -> "Rp25.000–Rp50.000"
    PricePreset.FROM_50K_TO_100K -> "Rp50.000–Rp100.000"
    PricePreset.ABOVE_100K -> "Di atas Rp100.000"
}

/** Helper under the Budget field (Figma 98:176): budget is a price, the chip is what reviews say. */
fun budgetHelperText(): String =
    "Terpisah dari chip \"${chipLabel(RequestedAspect.PRICE)}\": budget = angka harga, " +
        "chip = apa kata ulasan."

/** The price part of the query summary, or `null` when there is no price filter. */
fun priceShortLabel(price: PricePreset): String? = when (price) {
    PricePreset.ALL -> null
    PricePreset.UNDER_25K -> "di bawah Rp25 rb"
    PricePreset.ABOVE_100K -> "di atas Rp100 rb"
    PricePreset.FROM_25K_TO_50K, PricePreset.FROM_50K_TO_100K -> formatPriceShort(price.range!!)
}

/** "Colokan · Sepi · ± 2 km · Rp25–50 rb". Aspects follow the order of [RequestedAspect]. */
fun querySummaryLine(aspects: Set<RequestedAspect>, radiusKm: Double, price: PricePreset): String =
    (
        RequestedAspect.entries.filter { it in aspects }.map(::requestedAspectLabel) +
            listOfNotNull("± ${formatRadius(radiusKm)}", priceShortLabel(price))
        ).joinToString(SEPARATOR)

/** "2 tempat cocok, 1 kurang cocok", or "3 tempat terdekat" for places without reviews. */
fun resultsHeadline(places: List<PlaceResult>, notices: Set<SearchNotice>): String {
    if (SearchNotice.NO_REVIEWS_NEARBY in notices) return "${places.size} tempat terdekat"
    val weak = places.count { it.isWeakMatch }
    val strong = places.size - weak
    return when {
        weak == 0 -> "$strong tempat cocok"
        strong == 0 -> "$weak tempat kurang cocok"
        else -> "$strong tempat cocok, $weak kurang cocok"
    }
}

/** Body of the empty state (Figma 108:586). */
fun noResultsBody(radiusKm: Double, price: PricePreset, withoutPriceFilter: Boolean): String {
    val radius = formatRadius(radiusKm)
    return if (withoutPriceFilter && price != PricePreset.ALL) {
        val priceText = priceFieldLabel(price).replaceFirst("Di ", "di ")
        "Di radius $radius belum ada tempat dengan harga $priceText. Coba tanpa filter harga; " +
            "tempat yang muncul akan ditandai kurang cocok."
    } else {
        "Di radius $radius belum ada tempat yang cocok. Coba perbesar radius atau pilih " +
            "kebutuhan lain."
    }
}
