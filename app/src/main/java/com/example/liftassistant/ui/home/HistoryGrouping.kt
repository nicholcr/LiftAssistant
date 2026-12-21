package com.example.liftassistant.ui.home

import com.example.liftassistant.data.Workout
import java.util.Calendar
import java.util.Date
import java.util.TimeZone

/** The finished workouts of one week (Monday to Sunday), newest first. */
data class WorkoutWeek(
    /** Midnight at the start of the week's Monday. */
    val weekStart: Date,
    /** 0 for the week containing today, 1 for last week, and so on. */
    val weeksAgo: Int,
    val workouts: List<Workout>
)

/** Groups History into weeks, so the list reads as a training log rather than a flat feed. */
object HistoryGrouping {

    fun byWeek(
        workouts: List<Workout>,
        today: Date = Date(),
        timeZone: TimeZone = TimeZone.getDefault()
    ): List<WorkoutWeek> {
        val thisWeek = weekStart(today, timeZone)
        return workouts
            .sortedByDescending { it.date }
            .groupBy { weekStart(it.date, timeZone) }
            .map { (start, inWeek) ->
                WorkoutWeek(
                    weekStart = start,
                    weeksAgo = weeksBetween(start, thisWeek, timeZone),
                    workouts = inWeek
                )
            }
    }

    /** Midnight on the Monday on or before [date]. */
    fun weekStart(date: Date, timeZone: TimeZone = TimeZone.getDefault()): Date =
        Calendar.getInstance(timeZone).apply {
            firstDayOfWeek = Calendar.MONDAY
            time = date
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            val daysSinceMonday = (get(Calendar.DAY_OF_WEEK) - Calendar.MONDAY + 7) % 7
            add(Calendar.DAY_OF_MONTH, -daysSinceMonday)
        }.time

    /** Whole weeks from [from] to [to], both week starts; counts calendar weeks across DST changes. */
    private fun weeksBetween(from: Date, to: Date, timeZone: TimeZone): Int {
        val calendar = Calendar.getInstance(timeZone).apply { time = from }
        var weeks = 0
        while (calendar.time.before(to)) {
            calendar.add(Calendar.WEEK_OF_YEAR, 1)
            weeks++
        }
        return weeks
    }
}
