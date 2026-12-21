package com.example.liftassistant.ui.home

import com.example.liftassistant.data.Workout
import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Calendar
import java.util.Date
import java.util.TimeZone

class HistoryGroupingTest {
    private val zone = TimeZone.getTimeZone("America/New_York")

    private fun day(year: Int, month: Int, dayOfMonth: Int, hour: Int = 18): Date =
        Calendar.getInstance(zone).apply {
            clear()
            set(year, month - 1, dayOfMonth, hour, 0)
        }.time

    private fun workout(id: Int, date: Date) =
        Workout(id = id, name = "W$id", date = date, endTime = Date(date.time + 3_600_000L))

    @Test
    fun weeksStartOnMonday() {
        // Sunday Dec 20 2026 belongs to the week of Monday Dec 14.
        assertEquals(day(2026, 12, 14, hour = 0), HistoryGrouping.weekStart(day(2026, 12, 20), zone))
        assertEquals(day(2026, 12, 21, hour = 0), HistoryGrouping.weekStart(day(2026, 12, 21, hour = 0), zone))
    }

    @Test
    fun groupsNewestFirstWithWeeksAgo() {
        val today = day(2026, 12, 23) // Wednesday
        val weeks = HistoryGrouping.byWeek(
            listOf(
                workout(1, day(2026, 12, 14)),
                workout(2, day(2026, 12, 22)),
                workout(3, day(2026, 12, 20)),
                workout(4, day(2026, 12, 1)),
                workout(5, day(2026, 12, 21, hour = 7)),
            ),
            today = today,
            timeZone = zone
        )

        assertEquals(listOf(0, 1, 3), weeks.map { it.weeksAgo })
        assertEquals(listOf(listOf(2, 5), listOf(3, 1), listOf(4)), weeks.map { w -> w.workouts.map { it.id } })
    }

    @Test
    fun weeksAgoCountsAcrossDaylightSavingChanges() {
        // US clocks go back on Nov 1 2026; Oct 26 is still exactly two weeks before Nov 9.
        val weeks = HistoryGrouping.byWeek(
            listOf(workout(1, day(2026, 10, 27))),
            today = day(2026, 11, 10),
            timeZone = zone
        )
        assertEquals(2, weeks.single().weeksAgo)
    }
}
