package io.github.ambatucodedev.betah.ui.detail

import io.github.ambatucodedev.betah.core.model.GeoPoint
import java.net.URLEncoder

/** What the "Buka rute di Maps" button does. */
enum class RouteState {
    /** Opens Maps. */
    ENABLED,

    /** Disabled: a sample place has a made-up address. Wins over [OFFLINE]. */
    SAMPLE,

    /** Looks disabled; a tap explains that Maps needs the internet. */
    OFFLINE
}

fun routeState(isSample: Boolean, offline: Boolean): RouteState = when {
    isSample -> RouteState.SAMPLE
    offline -> RouteState.OFFLINE
    else -> RouteState.ENABLED
}

/**
 * The URIs to try in order: the Maps app, then Maps in a browser when the app is missing
 * (PRD 6).
 */
fun mapsUris(point: GeoPoint, name: String): List<String> {
    val coordinates = "${point.lat},${point.lon}"
    val label = URLEncoder.encode(name, Charsets.UTF_8.name()).replace("+", "%20")
    return listOf(
        "geo:0,0?q=$coordinates($label)",
        "https://www.google.com/maps/dir/?api=1&destination=$coordinates"
    )
}
