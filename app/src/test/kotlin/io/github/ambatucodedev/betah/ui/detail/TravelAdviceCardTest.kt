package io.github.ambatucodedev.betah.ui.detail

import io.github.ambatucodedev.betah.R
import io.github.ambatucodedev.betah.core.model.SearchNotice
import io.github.ambatucodedev.betah.core.model.TravelAdvice
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TravelAdviceCardTest {

    @Test
    fun weatherBannerIsLeftToTheCard() {
        assertEquals(
            listOf(SearchNotice.CLASSIFIER_UNAVAILABLE),
            detailBanners(
                setOf(SearchNotice.CLASSIFIER_UNAVAILABLE, SearchNotice.WEATHER_UNAVAILABLE)
            )
        )
        assertTrue(detailBanners(setOf(SearchNotice.WEATHER_UNAVAILABLE)).isEmpty())
    }

    @Test
    fun icons() {
        assertEquals(R.drawable.ic_directions_walk, TravelAdvice.WALK.icon())
        assertEquals(R.drawable.ic_two_wheeler, TravelAdvice.MOTORBIKE.icon())
        assertEquals(R.drawable.ic_directions_bus, TravelAdvice.PUBLIC_TRANSPORT.icon())
        assertEquals(R.drawable.ic_schedule, TravelAdvice.POSTPONE.icon())
    }
}
