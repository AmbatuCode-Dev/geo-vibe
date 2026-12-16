package io.github.ambatucodedev.betah.ui.format

import io.github.ambatucodedev.betah.core.model.TravelAdvice
import io.github.ambatucodedev.betah.core.model.Weather

// Copy for the travel advice card on Detail (PRD P1-4). It explains the advice and never shows the
// risk, the temperature or the rain as a number.

fun travelAdviceTitle(advice: TravelAdvice): String = when (advice) {
    TravelAdvice.WALK -> "Jalan kaki aja"
    TravelAdvice.MOTORBIKE -> "Naik motor"
    TravelAdvice.PUBLIC_TRANSPORT -> "Naik transport umum"
    TravelAdvice.POSTPONE -> "Tunda dulu, atau pilih yang lebih dekat"
}

/**
 * The weather behind the advice, or `null` when it is unknown. In dry weather the distance is named
 * as the reason only when the advice is cautious and the place really is far.
 */
fun weatherLine(weather: Weather?, advice: TravelAdvice, distanceKm: Double): String? {
    if (weather == null) return null
    val cautious = advice == TravelAdvice.PUBLIC_TRANSPORT || advice == TravelAdvice.POSTPONE
    return when {
        weather.isRaining -> "Di sekitarmu lagi hujan"

        cautious && distanceKm > FAR_KM ->
            "Nggak hujan, tapi jaraknya ${formatDistance(distanceKm)}"

        else -> "Di sekitarmu nggak hujan"
    }
}

/** [weatherKnown] is `false` when the risk was computed without weather. */
fun riskLine(risk: Float, weatherKnown: Boolean): String = when {
    !weatherKnown -> "Risiko belum pasti, cuaca belum bisa dicek"
    risk < MEDIUM_RISK_FROM -> "Risiko perjalanan rendah"
    risk <= MEDIUM_RISK_TO -> "Risiko perjalanan sedang"
    else -> "Risiko perjalanan tinggi"
}

/** Above this the risk rules of PRD 10 count a trip as long. */
private const val FAR_KM = 3.0

/** The risk limits of the advice table in PRD 10. */
private const val MEDIUM_RISK_FROM = 0.35f
private const val MEDIUM_RISK_TO = 0.65f
