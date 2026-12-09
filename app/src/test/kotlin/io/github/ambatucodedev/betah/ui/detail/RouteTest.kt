package io.github.ambatucodedev.betah.ui.detail

import io.github.ambatucodedev.betah.core.model.GeoPoint
import org.junit.Assert.assertEquals
import org.junit.Test

class RouteTest {

    @Test
    fun realOnline() =
        assertEquals(RouteState.ENABLED, routeState(isSample = false, offline = false))

    @Test
    fun realOffline() =
        assertEquals(RouteState.OFFLINE, routeState(isSample = false, offline = true))

    @Test
    fun sampleWinsOverOffline() =
        assertEquals(RouteState.SAMPLE, routeState(isSample = true, offline = true))

    @Test
    fun uris() = assertEquals(
        listOf(
            "geo:0,0?q=-6.2262,106.8583(Kopi%20Teduh)",
            "https://www.google.com/maps/dir/?api=1&destination=-6.2262,106.8583"
        ),
        mapsUris(GeoPoint(-6.2262, 106.8583), "Kopi Teduh")
    )
}
