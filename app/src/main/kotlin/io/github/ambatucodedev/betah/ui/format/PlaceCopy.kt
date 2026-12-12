package io.github.ambatucodedev.betah.ui.format

import io.github.ambatucodedev.betah.core.model.Aspect
import io.github.ambatucodedev.betah.core.model.OpenState
import io.github.ambatucodedev.betah.core.model.PlaceResult
import io.github.ambatucodedev.betah.core.model.PriceRange
import io.github.ambatucodedev.betah.core.model.RequestedAspect
import io.github.ambatucodedev.betah.core.model.SentimentLabel
import java.math.BigDecimal
import java.math.RoundingMode

// Copy built from contract data (design direction, "Copy yang harus bisa diisi dari kontrak data").
// Numbers are formatted by hand so the device locale never changes the comma or the dot.

private val MIN_DISTANCE = BigDecimal("0.1")

/** Straight-line distance as an estimate, for example "± 0,6 km" (PRD 10). */
fun formatDistance(km: Double): String {
    val rounded = BigDecimal(km.toString()).setScale(1, RoundingMode.HALF_UP).max(MIN_DISTANCE)
    return "± ${rounded.toPlainString().replace('.', ',')} km"
}

fun openStateLabel(state: OpenState): String = when (state) {
    OpenState.OPEN -> "Buka sekarang"
    OpenState.CLOSED_NOW -> "Sedang tutup"
    OpenState.UNKNOWN -> "Belum tahu buka"
}

/** Price per person in thousands, for a card: "Rp25–40 rb", or "Rp25 rb" for a single price. */
fun formatPriceShort(range: PriceRange): String {
    val min = thousands(range.minRupiah)
    val max = thousands(range.maxRupiah)
    return if (min == max) "Rp$min rb" else "Rp$min–$max rb"
}

fun aspectName(aspect: Aspect): String = when (aspect) {
    Aspect.POWER_OUTLET -> "Colokan"
    Aspect.WIFI -> "Wifi"
    Aspect.PRICE -> "Harga"
    Aspect.CROWD -> "Suasana"
    Aspect.PARKING -> "Parkir"
}

/**
 * The evidence for one searched aspect, for example "Colokan: 8 dari 10 ulasan positif", or `null`
 * when the place has no reviews at all.
 */
fun evidenceLine(place: PlaceResult, requested: RequestedAspect): String? {
    val evidence = place.evidence(requested) ?: return null
    val name = aspectName(requested.aspect)
    return when {
        evidence.total == 0 -> "$name: belum ada ulasan"

        else -> {
            val line = "$name: ${evidence.matching} dari ${evidence.total} ${verdict(requested)}"
            if (hasFewReviews(evidence.total)) "$line · belum banyak" else line
        }
    }
}

/** "± 0,6 km · Buka sekarang · Rp25–40 rb"; the price is left out when unknown. */
fun placeMetaLine(place: PlaceResult): String = listOfNotNull(
    formatDistance(place.distanceKm),
    openStateLabel(place.openState),
    place.priceRange?.let(::formatPriceShort)
).joinToString(" · ")

private fun verdict(requested: RequestedAspect): String {
    val positive = requested.wantedLabel == SentimentLabel.POSITIVE
    return if (requested.aspect == Aspect.CROWD) {
        if (positive) "bilang sepi" else "bilang rame"
    } else {
        if (positive) "ulasan positif" else "ulasan negatif"
    }
}

private fun thousands(rupiah: Int): String {
    val value = BigDecimal(rupiah)
        .divide(BigDecimal(1000))
        .setScale(1, RoundingMode.HALF_UP)
        .stripTrailingZeros()
        .toPlainString()
    val whole = value.substringBefore('.')
    val fraction = value.substringAfter('.', missingDelimiterValue = "")
    val grouped = whole.reversed().chunked(3).joinToString(".").reversed()
    return if (fraction.isEmpty()) grouped else "$grouped,$fraction"
}
