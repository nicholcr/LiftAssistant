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
    fun weekComparisonSplitsAtMonday() {
        val workouts = listOf(
            workout(at(2026, Calendar.DECEMBER, 14), minutes = 50, sets = 12, volume = 5000.0),
            workout(at(2026, Calendar.DECEMBER, 20), minutes = 70, sets = 18, volume = 7000.0),
            workout(at(2026, Calendar.DECEMBER, 21, hour = 7), minutes = 60, sets = 15, volume = 6000.0),
            workout(at(2026, Calendar.DECEMBER, 1)),
        )
        val week = Dashboard.compare(workouts, Period.WEEK, now, utc)
        assertEquals(PeriodTotals(1, 3_600_000L, 15, 6000.0), week.current)
        assertEquals(PeriodTotals(2, 120 * 60_000L, 30, 12000.0), week.previous)
    }

    @Test
    fun monthComparisonUsesCalendarMonths() {
        val workouts = listOf(
            workout(at(2026, Calendar.NOVEMBER, 30)),
            workout(at(2026, Calendar.DECEMBER, 1)),
            workout(at(2026, Calendar.DECEMBER, 21)),
            workout(at(2026, Calendar.OCTOBER, 31)),
        )
        val month = Dashboard.compare(workouts, Period.MONTH, now, utc)
        assertEquals(2, month.current.workouts)
        assertEquals(1, month.previous.workouts)
    }

    @Test
    fun januaryComparesWithDecember() {
        val january = at(2027, Calendar.JANUARY, 5)
        val month = Dashboard.compare(listOf(workout(at(2026, Calendar.DECEMBER, 31))), Period.MONTH, january, utc)
        assertEquals(1, month.previous.workouts)
    }

    private fun day(year: Int, month: Int, day: Int) = ExerciseChart.epochDay(Date(at(year, month, day)), utc)

    @Test
    fun weekRangesRunMondayToSunday() {
        val week = Dashboard.compare(emptyList(), Period.WEEK, now, utc)
        assertEquals(DayRange(day(2026, Calendar.DECEMBER, 21), day(2026, Calendar.DECEMBER, 27)), week.currentRange)
        assertEquals(DayRange(day(2026, Calendar.DECEMBER, 14), day(2026, Calendar.DECEMBER, 20)), week.previousRange)
    }

    @Test
    fun monthRangesRunFirstToLastDay() {
        val march = at(2028, Calendar.MARCH, 10)
        val month = Dashboard.compare(emptyList(), Period.MONTH, march, utc)
        assertEquals(DayRange(day(2028, Calendar.MARCH, 1), day(2028, Calendar.MARCH, 31)), month.currentRange)
        // 2028 is a leap year.
        assertEquals(DayRange(day(2028, Calendar.FEBRUARY, 1), day(2028, Calendar.FEBRUARY, 29)), month.previousRange)
    }

    @Test
    fun allTimeAddsUpEveryWorkoutSinceTheFirst() {
        val workouts = listOf(
            workout(at(2026, Calendar.DECEMBER, 21), sets = 15, volume = 6000.0),
            workout(at(2026, Calendar.DECEMBER, 1), sets = 10, volume = 4000.0),
        )
        val all = Dashboard.compare(workouts, Period.ALL_TIME, now, utc)
        assertEquals(PeriodTotals(2, 120 * 60_000L, 25, 10000.0), all.current)
        assertEquals(DayRange(day(2026, Calendar.DECEMBER, 1), day(2026, Calendar.DECEMBER, 21)), all.currentRange)
        assertEquals(null, all.previousRange)
        // Mon Nov 30 week through the week of Mon Dec 21.
        assertEquals(4L, all.weeks)
    }

    @Test
    fun weeklyCountsIncludeEmptyWeeksOldestFirst() {
        val workouts = listOf(
            workout(at(2026, Calendar.DECEMBER, 21)),
            workout(at(2026, Calendar.DECEMBER, 17)),
            workout(at(2026, Calendar.DECEMBER, 15)),
            workout(at(2026, Calendar.DECEMBER, 1)),
        )
        val counts = Dashboard.weeklyCounts(workouts, now, weeks = 4, timeZone = utc)
        assertEquals(listOf(1, 0, 2, 1), counts.map { it.count })
        assertEquals(ExerciseChart.epochDay(Date(at(2026, Calendar.DECEMBER, 21)), utc), counts.last().weekStartDay)
        // The week under way is left out of the average.
        assertEquals(1.0, Dashboard.averagePerWeek(counts), 1e-9)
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
