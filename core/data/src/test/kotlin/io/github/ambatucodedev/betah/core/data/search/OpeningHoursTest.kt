package io.github.ambatucodedev.betah.core.data.search

import io.github.ambatucodedev.betah.core.model.OpenState
import java.time.LocalDateTime
import org.junit.Assert.assertEquals
import org.junit.Test

class OpeningHoursTest {
    // 2026-12-07 is a Monday.
    private fun at(day: Int, hour: Int, minute: Int = 0) =
        LocalDateTime.of(2026, 12, 7 + day, hour, minute)

    private fun state(spec: String?, time: LocalDateTime, holiday: Boolean = false) =
        OpeningHours.stateAt(spec, time, holiday)

    @Test
    fun simpleWeeklyHours() {
        val spec = "Mo-Fr 08:00-22:00; Sa,Su 10:00-23:00"

        assertEquals(OpenState.OPEN, state(spec, at(0, 8)))
        assertEquals(OpenState.CLOSED_NOW, state(spec, at(0, 22)))
        assertEquals(OpenState.CLOSED_NOW, state(spec, at(5, 9)))
        assertEquals(OpenState.OPEN, state(spec, at(6, 22, 59)))
    }

    @Test
    fun laterRuleReplacesEarlierDays() {
        val spec = "Mo-Su 08:00-22:00; Su off"

        assertEquals(OpenState.OPEN, state(spec, at(5, 12)))
        assertEquals(OpenState.CLOSED_NOW, state(spec, at(6, 12)))
    }

    @Test
    fun hoursPastMidnightSpillIntoNextDay() {
        val spec = "Mo-Fr 16:00-02:00"

        assertEquals(OpenState.OPEN, state(spec, at(1, 1, 30)))
        assertEquals(OpenState.CLOSED_NOW, state(spec, at(1, 2)))
        // Friday night spills into Saturday, Sunday night does not open.
        assertEquals(OpenState.OPEN, state(spec, at(5, 1)))
        assertEquals(OpenState.CLOSED_NOW, state(spec, at(0, 1)))
    }

    @Test
    fun alwaysOpenAndSplitHours() {
        assertEquals(OpenState.OPEN, state("24/7", at(3, 4)))
        val split = "10:00-14:00,17:00-22:00"
        assertEquals(OpenState.CLOSED_NOW, state(split, at(2, 15)))
        assertEquals(OpenState.OPEN, state(split, at(2, 18)))
    }

    @Test
    fun publicHolidayRuleAppliesOnHolidays() {
        val spec = "Mo-Su 08:00-22:00; PH off"

        assertEquals(OpenState.CLOSED_NOW, state(spec, at(0, 12), holiday = true))
        assertEquals(OpenState.OPEN, state(spec, at(0, 12)))
    }

    @Test
    fun unknownOrUnsupportedHoursAreNeverGuessed() {
        assertEquals(OpenState.UNKNOWN, state(null, at(0, 12)))
        assertEquals(OpenState.UNKNOWN, state("", at(0, 12)))
        assertEquals(OpenState.UNKNOWN, state("Jan-Mar Mo 10:00-12:00", at(0, 12)))
        assertEquals(OpenState.UNKNOWN, state("sunrise-sunset", at(0, 12)))
    }
}
