package com.example.liftassistant.ui.progress

import com.example.liftassistant.domain.progress.DayRange
import com.example.liftassistant.domain.progress.ExerciseChart
import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

class DayRangeFormattingTest {
    private val utc = TimeZone.getTimeZone("UTC")

    private fun day(year: Int, month: Int, day: Int): Long = ExerciseChart.epochDay(
        Date(Calendar.getInstance(utc).apply { clear(); set(year, month, day, 12, 0) }.timeInMillis),
        utc
    )

    private val today = day(2026, Calendar.DECEMBER, 21)

    @Test
    fun rangeInThisYearLeavesOutTheYear() {
        val range = DayRange(day(2026, Calendar.DECEMBER, 14), day(2026, Calendar.DECEMBER, 20))
        assertEquals("Dec 14 – Dec 20", formatDayRange(range, today, Locale.US))
    }

    @Test
    fun dayInAnotherYearShowsIt() {
        assertEquals("Mar 3, 2025", formatDay(day(2025, Calendar.MARCH, 3), today, Locale.US))
    }
}
