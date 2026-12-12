package io.github.ambatucodedev.betah.ui.format

import io.github.ambatucodedev.betah.core.model.Aspect
import io.github.ambatucodedev.betah.core.model.AspectCount
import io.github.ambatucodedev.betah.core.model.PriceRange
import java.time.LocalDate
import kotlin.math.roundToInt

/** The five aspects on Detail, in the order of Figma "Detail" (PRD P0-7). */
val DETAIL_ASPECTS: List<Aspect> =
    listOf(Aspect.POWER_OUTLET, Aspect.CROWD, Aspect.WIFI, Aspect.PARKING, Aspect.PRICE)

/** Crowd is always read as "sepi" here: a positive crowd label means quiet (PRD 5.4). */
fun detailAspectTitle(aspect: Aspect): String = when (aspect) {
    Aspect.POWER_OUTLET -> "Colokan"
    Aspect.CROWD -> "Suasana sepi"
    Aspect.WIFI -> "Wifi"
    Aspect.PARKING -> "Parkir"
    Aspect.PRICE -> "Harga"
}

/** "8 dari 10 ulasan bilang gampang dapat colokan", or the little-data copy (PRD 6). */
fun detailAspectSentence(aspect: Aspect, count: AspectCount): String = when {
    count.total == 0 -> "Belum ada yang bahas"
    else -> "${count.positive} dari ${count.total} ulasan bilang ${positiveVerdict(aspect)}"
}

/** Below this many reviews a verdict is still shown, with the "belum banyak" note. */
const val FEW_REVIEWS = 3

fun hasFewReviews(total: Int): Boolean = total in 1 until FEW_REVIEWS

/** The note under an aspect with 1–2 reviews; `null` otherwise. */
fun littleDataNote(count: AspectCount): String? =
    if (hasFewReviews(count.total)) "Baru ${count.total} ulasan, belum banyak" else null

/**
 * One segment per review, at most [MAX_SEGMENTS]; `true` is positive. Above that the positive
 * share is scaled to ten segments.
 */
fun segmentFill(count: AspectCount): List<Boolean> {
    if (count.total <= MAX_SEGMENTS) {
        return List(count.positive) { true } + List(count.negative) { false }
    }
    val filled = (count.positive * MAX_SEGMENTS.toDouble() / count.total).roundToInt()
    return List(filled) { true } + List(MAX_SEGMENTS - filled) { false }
}

/** "Rp25.000–Rp40.000 per orang", or "Rp25.000 per orang" for a single price. */
fun formatPriceLong(range: PriceRange): String {
    val min = rupiah(range.minRupiah)
    val max = rupiah(range.maxRupiah)
    return if (min == max) "$min per orang" else "$min–$max per orang"
}

/** "Harga dicek 20 Nov 2026" (PRD P0-4: the price date is shown). */
fun priceCheckedLine(date: LocalDate): String =
    "Harga dicek ${date.dayOfMonth} ${monthShort(date.month)} ${date.year}"

fun distanceFromYou(km: Double): String = "${formatDistance(km)} dari lokasimu"

private const val MAX_SEGMENTS = 10

private fun positiveVerdict(aspect: Aspect): String = when (aspect) {
    Aspect.POWER_OUTLET -> "gampang dapat colokan"
    Aspect.CROWD -> "tenang buat kerja"
    Aspect.WIFI -> "lancar"
    Aspect.PARKING -> "gampang parkir"
    Aspect.PRICE -> "harganya terjangkau"
}

private fun rupiah(value: Int): String =
    "Rp" + value.toString().reversed().chunked(3).joinToString(".").reversed()
