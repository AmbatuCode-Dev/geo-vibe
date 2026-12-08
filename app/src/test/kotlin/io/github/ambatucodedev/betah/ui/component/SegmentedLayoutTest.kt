package io.github.ambatucodedev.betah.ui.component

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SegmentedLayoutTest {

    @Test
    fun fitsWhenTheWidestOptionFitsItsEqualShare() {
        // 320 wide, two 4px gaps: each option gets 104.
        assertTrue(
            fitsInOneRow(optionWidths = listOf(80, 104, 60), availableWidth = 320, spacing = 4)
        )
    }

    @Test
    fun doesNotFitWhenOneOptionIsWiderThanItsShare() {
        // At 200% font the selected "Sepi" with its check needs more than a third of a small phone.
        assertFalse(
            fitsInOneRow(optionWidths = listOf(126, 111, 106), availableWidth = 320, spacing = 4)
        )
    }

    @Test
    fun anEmptyListFits() {
        assertTrue(fitsInOneRow(optionWidths = emptyList(), availableWidth = 0, spacing = 4))
    }
}
