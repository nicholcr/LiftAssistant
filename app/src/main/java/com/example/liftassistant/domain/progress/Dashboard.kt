package com.example.liftassistant.domain.progress

import com.example.liftassistant.data.WorkoutTotals
import java.util.Calendar
import java.util.Date
import java.util.TimeZone

/** What a week or month added up to. */
data class PeriodTotals(
    val workouts: Int = 0,
    val durationMillis: Long = 0,
    val sets: Int = 0,
    val volume: Double = 0.0
)

/** Local calendar days [startDay]..[endDay] inclusive, as epoch days. */
data class DayRange(val startDay: Long, val endDay: Long)

/**
 * The selected range's totals next to the equally long period before it, with the days each
 * covers. For all time, [current] is every workout and there is no previous period.
 */
data class PeriodComparison(
    val current: PeriodTotals,
    val previous: PeriodTotals,
    val currentRange: DayRange,
    val previousRange: DayRange? = null
) {
    /** Weeks the current range touches, counting a part week as one; at least 1. */
    val weeks: Long
        get() = Dashboard.weekOf(currentRange.endDay) - Dashboard.weekOf(currentRange.startDay) + 1
}

/** Consecutive weeks with at least one workout. */
data class Streaks(
    val current: Int,
    val longest: Int
)

/**
 * Pure functions behind the Progress tab (R-PG-10..13). Days are local calendar days as epoch
 * days (see [ExerciseChart.epochDay]); weeks start on Monday; a workout belongs to the day it
 * started.
 */
object Dashboard {

    /** The Monday-start week [day] falls in, as a running week number. 1970-01-01 was a Thursday. */
    fun weekOf(day: Long): Long = Math.floorDiv(day + 3, 7)

    /** The epoch day of the Monday that starts [week]. */
    fun weekStartDay(week: Long): Long = week * 7 - 3

    /** The calendar month [day] falls in, as year × 12 + month. */
    fun monthOf(day: Long): Int {
        val calendar = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
        calendar.timeInMillis = ExerciseChart.dayToUtcMillis(day)
        return calendar.get(Calendar.YEAR) * 12 + calendar.get(Calendar.MONTH)
    }

    /** The epoch day of the 1st of [month] (year × 12 + month, as [monthOf] gives it). */
    fun monthStartDay(month: Int): Long {
        val calendar = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
        calendar.clear()
        calendar.set(month / 12, month % 12, 1)
        return Math.floorDiv(calendar.timeInMillis, 86_400_000L)
    }

    private fun WorkoutTotals.day(timeZone: TimeZone) = ExerciseChart.epochDay(date, timeZone)

    /** What [workouts] add up to. */
    fun total(workouts: List<WorkoutTotals>) = PeriodTotals(
        workouts = workouts.size,
        durationMillis = workouts.sumOf { it.durationMillis },
        sets = workouts.sumOf { it.completedSets },
        volume = workouts.sumOf { it.volume }
    )

    /** The days that had a workout. */
    fun workoutDays(workouts: List<WorkoutTotals>, timeZone: TimeZone = TimeZone.getDefault()): Set<Long> =
        workouts.mapTo(HashSet()) { it.day(timeZone) }

    /**
     * Week streaks. The current streak counts back from this week if it has a workout, otherwise
     * from last week, so a streak isn't broken until a whole week goes by without one.
     */
    fun streaks(
        workouts: List<WorkoutTotals>,
        now: Long,
        timeZone: TimeZone = TimeZone.getDefault()
    ): Streaks {
        val weeks = workouts.mapTo(HashSet()) { weekOf(it.day(timeZone)) }
        if (weeks.isEmpty()) return Streaks(0, 0)

        val thisWeek = weekOf(ExerciseChart.epochDay(Date(now), timeZone))
        var week = if (thisWeek in weeks) thisWeek else thisWeek - 1
        var current = 0
        while (week in weeks) {
            current++
            week--
        }

        var longest = 0
        var run = 0
        var previous: Long? = null
        weeks.sorted().forEach { w ->
            run = if (previous == w - 1) run + 1 else 1
            longest = maxOf(longest, run)
            previous = w
        }
        return Streaks(current, longest)
    }
}
