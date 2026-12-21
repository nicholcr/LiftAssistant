package com.example.liftassistant.domain.progress

import com.example.liftassistant.data.WorkoutTotals
import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Calendar
import java.util.Date
import java.util.TimeZone

class DashboardTest {
    private val utc = TimeZone.getTimeZone("UTC")

    /** Noon UTC on the given date. */
    private fun at(year: Int, month: Int, day: Int, hour: Int = 12): Long =
        Calendar.getInstance(utc).apply { clear(); set(year, month, day, hour, 0) }.timeInMillis

    private var nextId = 1
    private fun workout(time: Long, minutes: Int = 60, sets: Int = 10, volume: Double = 1000.0) =
        WorkoutTotals(nextId++, Date(time), Date(time + minutes * 60_000L), sets, volume)

    // Monday 2026-12-21.
    private val now = at(2026, Calendar.DECEMBER, 21, hour = 15)

    @Test
    fun weeksStartOnMonday() {
        val monday = ExerciseChart.epochDay(Date(at(2026, Calendar.DECEMBER, 21)), utc)
        val sunday = ExerciseChart.epochDay(Date(at(2026, Calendar.DECEMBER, 20)), utc)
        assertEquals(Dashboard.weekOf(sunday) + 1, Dashboard.weekOf(monday))
        assertEquals(monday, Dashboard.weekStartDay(Dashboard.weekOf(monday)))
        assertEquals(monday, Dashboard.weekStartDay(Dashboard.weekOf(monday + 6)))
    }

    @Test
    fun currentStreakSurvivesAWeekNotYetStarted() {
        val workouts = listOf(
            workout(at(2026, Calendar.DECEMBER, 18)),
            workout(at(2026, Calendar.DECEMBER, 9)),
            workout(at(2026, Calendar.DECEMBER, 2)),
            workout(at(2026, Calendar.NOVEMBER, 18)),
            workout(at(2026, Calendar.NOVEMBER, 11)),
            workout(at(2026, Calendar.NOVEMBER, 4)),
            workout(at(2026, Calendar.OCTOBER, 28)),
        )
        // Nothing yet this week (Monday): the streak counts from last week back.
        assertEquals(Streaks(current = 3, longest = 4), Dashboard.streaks(workouts, now, utc))
        // A workout this week extends it.
        val withToday = workouts + workout(at(2026, Calendar.DECEMBER, 21, hour = 8))
        assertEquals(Streaks(current = 4, longest = 4), Dashboard.streaks(withToday, now, utc))
    }

    @Test
    fun streakBreaksAfterAMissedWeek() {
        val workouts = listOf(workout(at(2026, Calendar.DECEMBER, 9)))
        assertEquals(Streaks(current = 0, longest = 1), Dashboard.streaks(workouts, now, utc))
        assertEquals(Streaks(0, 0), Dashboard.streaks(emptyList(), now, utc))
    }

    @Test
    fun workoutDaysAreLocalDays() {
        val late = workout(at(2026, Calendar.DECEMBER, 20, hour = 23))
        val tokyo = TimeZone.getTimeZone("GMT+09:00")
        val utcDay = ExerciseChart.epochDay(Date(at(2026, Calendar.DECEMBER, 20)), utc)
        assertEquals(setOf(utcDay), Dashboard.workoutDays(listOf(late), utc))
        assertEquals(setOf(utcDay + 1), Dashboard.workoutDays(listOf(late), tokyo))
    }
}
