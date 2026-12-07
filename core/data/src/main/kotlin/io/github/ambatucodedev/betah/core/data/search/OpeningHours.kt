package io.github.ambatucodedev.betah.core.data.search

import io.github.ambatucodedev.betah.core.model.OpenState
import java.time.LocalDateTime

/**
 * Reads the common subset of the OpenStreetMap `opening_hours` syntax:
 *
 * - `24/7`
 * - rules separated by `;`, such as `Mo-Fr 08:00-22:00; Sa,Su 10:00-23:00`, where a later rule
 *   replaces the hours of the days it names
 * - several time ranges per rule (`10:00-14:00,17:00-22:00`) and ranges past midnight
 *   (`16:00-02:00` or `16:00-26:00`)
 * - `off` or `closed` for a closed day, rules without days for every day, and `PH` for public
 *   holidays
 *
 * Anything else gives [OpenState.UNKNOWN]: hours are never guessed (PRD 6).
 */
internal object OpeningHours {
    private const val DAY_MINUTES = 24 * 60
    private val dayNames = listOf("Mo", "Tu", "We", "Th", "Fr", "Sa", "Su")
    private val timeRange = Regex("""^(\d{1,2}):(\d{2})-(\d{1,2}):(\d{2})$""")

    private data class Interval(val start: Int, val end: Int)

    private class Week(val days: List<List<Interval>>, val holiday: List<Interval>?)

    fun stateAt(
        spec: String?,
        time: LocalDateTime,
        isHoliday: Boolean = false,
        isYesterdayHoliday: Boolean = false
    ): OpenState {
        if (spec.isNullOrBlank()) return OpenState.UNKNOWN
        val week = parse(spec.trim()) ?: return OpenState.UNKNOWN
        val minute = time.hour * 60 + time.minute
        val today = time.dayOfWeek.value - 1
        val yesterday = (today + 6) % 7
        val todayHours = if (isHoliday && week.holiday != null) week.holiday else week.days[today]
        val yesterdayHours =
            if (isYesterdayHoliday && week.holiday != null) week.holiday else week.days[yesterday]
        val open = todayHours.any { minute >= it.start && minute < it.end } ||
            yesterdayHours.any { minute + DAY_MINUTES < it.end }
        return if (open) OpenState.OPEN else OpenState.CLOSED_NOW
    }

    private fun parse(spec: String): Week? {
        if (spec == "24/7") return Week(List(7) { listOf(Interval(0, DAY_MINUTES)) }, null)
        val days = MutableList(7) { emptyList<Interval>() }
        var holiday: List<Interval>? = null
        for (rule in spec.split(';').map { it.trim() }.filter { it.isNotEmpty() }) {
            val firstSpace = rule.indexOf(' ')
            val startsWithTime = rule.first().isDigit()
            val hasDays = !startsWithTime && firstSpace >= 0
            val dayPart = if (hasDays) rule.substring(0, firstSpace) else null
            val timePart = if (dayPart == null) rule else rule.substring(firstSpace + 1).trim()
            if (dayPart == null && !startsWithTime) return null
            val intervals = parseTimes(timePart) ?: return null
            when (dayPart) {
                null -> days.indices.forEach { days[it] = intervals }
                "PH" -> holiday = intervals
                else -> (parseDays(dayPart) ?: return null).forEach { days[it] = intervals }
            }
        }
        return Week(days, holiday)
    }

    private fun parseDays(part: String): List<Int>? = part.split(',').flatMap { item ->
        val bounds = item.split('-')
        val first = dayNames.indexOf(bounds[0])
        val last = dayNames.indexOf(bounds.getOrElse(1) { bounds[0] })
        if (bounds.size > 2 || first < 0 || last < 0) return null
        if (first <= last) (first..last).toList() else (first..6) + (0..last)
    }

    private fun parseTimes(part: String): List<Interval>? {
        if (part == "off" || part == "closed") return emptyList()
        return part.split(',').map { range ->
            val match = timeRange.matchEntire(range.trim()) ?: return null
            val (startHour, startMinute, endHour, endMinute) = match.destructured.toList().map {
                it.toInt()
            }
            if (startHour > 23 || endHour > 48 || startMinute > 59 || endMinute > 59) return null
            val start = startHour * 60 + startMinute
            var end = endHour * 60 + endMinute
            if (end <= start) end += DAY_MINUTES
            Interval(start, end)
        }
    }
}
