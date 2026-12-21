package com.example.liftassistant.domain.progress

import com.example.liftassistant.data.WorkoutTotals
import java.util.Date
import java.util.TimeZone

/** The quick choices on the Progress tab's range bar (R-PG-11). */
enum class RangePreset { WEEK, MONTH, THREE_MONTHS, YEAR, ALL_TIME, CUSTOM }

/**
 * What the user picked: a preset, stepped [offset] periods back from the current one (0 is the
 * current week, month, …), or a [custom] range, stepped by its own length.
 */
data class RangeSelection(
    val preset: RangePreset = RangePreset.WEEK,
    val offset: Int = 0,
    val custom: DayRange? = null
)

/** A selection worked out into days, with the equally long period before it to compare with. */
data class ProgressRange(
    val selection: RangeSelection,
    val days: DayRange,
    /** Null for all time, which has nothing before it. */
    val previous: DayRange?,
    /** False once the range reaches today, so it can't step forward into the future. */
    val canStepForward: Boolean,
    val canStepBack: Boolean
) {
    val lengthDays: Long get() = days.endDay - days.startDay + 1
}

/** How the workouts chart groups a range: per day or per week. */
enum class Granularity { DAY, WEEK }

/**
 * How the workouts card shows a range (R-PG-12): a strip of day dots for a week or less (a day
 * has 0 or 1 workouts, so on/off reads best), weekly bars up to about six months, and a smoothed
 * weekly trend line over faint weekly bars beyond that.
 */
enum class ChartStyle(val granularity: Granularity) {
    DAY_STRIP(Granularity.DAY),
    WEEK_BARS(Granularity.WEEK),
    WEEK_TREND(Granularity.WEEK)
}

/** Workouts in one bar of the chart, starting on [startDay]. */
data class Bucket(val startDay: Long, val count: Int)

object ProgressRanges {

    /** Works out [selection] as of [today]; [firstWorkoutDay] starts the all-time range. */
    fun resolve(selection: RangeSelection, today: Long, firstWorkoutDay: Long?): ProgressRange {
        val days = daysOf(selection, today, firstWorkoutDay)
        val isAllTime = selection.preset == RangePreset.ALL_TIME
        val previous = if (isAllTime) null else daysOf(selection.copy(offset = selection.offset + 1), today, firstWorkoutDay)
        return ProgressRange(
            selection = selection,
            days = days,
            previous = previous,
            canStepForward = !isAllTime && days.endDay < today,
            canStepBack = !isAllTime && (firstWorkoutDay == null || days.startDay > firstWorkoutDay)
        )
    }

    private fun daysOf(selection: RangeSelection, today: Long, firstWorkoutDay: Long?): DayRange =
        when (selection.preset) {
            RangePreset.WEEK -> {
                val week = Dashboard.weekOf(today) - selection.offset
                DayRange(Dashboard.weekStartDay(week), Dashboard.weekStartDay(week) + 6)
            }
            RangePreset.MONTH -> months(Dashboard.monthOf(today) - selection.offset, 1)
            RangePreset.THREE_MONTHS -> months(Dashboard.monthOf(today) - 2 - 3 * selection.offset, 3)
            RangePreset.YEAR -> {
                val year = Dashboard.monthOf(today) / 12 - selection.offset
                months(year * 12, 12)
            }
            RangePreset.ALL_TIME -> DayRange(minOf(firstWorkoutDay ?: today, today), today)
            RangePreset.CUSTOM -> {
                val custom = selection.custom ?: DayRange(today, today)
                val length = custom.endDay - custom.startDay + 1
                DayRange(custom.startDay - length * selection.offset, custom.endDay - length * selection.offset)
            }
        }

    /** [count] calendar months from [firstMonth] (year × 12 + month). */
    private fun months(firstMonth: Int, count: Int) =
        DayRange(Dashboard.monthStartDay(firstMonth), Dashboard.monthStartDay(firstMonth + count) - 1)

    /** Day dots up to a week, weekly bars up to 186 days, a weekly trend line beyond. */
    fun chartStyle(range: DayRange): ChartStyle {
        val length = range.endDay - range.startDay + 1
        return when {
            length <= 7 -> ChartStyle.DAY_STRIP
            length <= 186 -> ChartStyle.WEEK_BARS
            else -> ChartStyle.WEEK_TREND
        }
    }

    /** Weeks in the trend line's moving average. */
    const val TREND_WINDOW = 4

    /**
     * The trend line: for each finished week, the average of it and the weeks before it, up to
     * [window] in all. Weeks still under way or ahead of [today] get no value (null).
     */
    fun movingAverage(buckets: List<Bucket>, today: Long, window: Int = TREND_WINDOW): List<Double?> =
        buckets.indices.map { i ->
            if (buckets[i].startDay + 6 >= today) null
            else {
                val from = maxOf(0, i - window + 1)
                buckets.subList(from, i + 1).sumOf { it.count }.toDouble() / (i + 1 - from)
            }
        }

    private fun WorkoutTotals.day(timeZone: TimeZone) = ExerciseChart.epochDay(date, timeZone)

    /** Workouts whose start day falls in [range]. */
    fun inRange(workouts: List<WorkoutTotals>, range: DayRange, timeZone: TimeZone): List<WorkoutTotals> =
        workouts.filter { it.day(timeZone) in range.startDay..range.endDay }

    /** What [range] and the one before it add up to, as the tiles show them. */
    fun compare(
        workouts: List<WorkoutTotals>,
        range: ProgressRange,
        timeZone: TimeZone = TimeZone.getDefault()
    ): PeriodComparison = PeriodComparison(
        current = Dashboard.total(inRange(workouts, range.days, timeZone)),
        previous = range.previous?.let { Dashboard.total(inRange(workouts, it, timeZone)) } ?: PeriodTotals(),
        currentRange = range.days,
        previousRange = range.previous
    )

    /**
     * Workouts per day or week across [range], oldest first, empty ones as 0. Weeks at the edges
     * are whole even where the range starts or ends partway through one.
     */
    fun buckets(
        workouts: List<WorkoutTotals>,
        range: DayRange,
        granularity: Granularity,
        timeZone: TimeZone = TimeZone.getDefault()
    ): List<Bucket> {
        val days = inRange(workouts, range, timeZone).map { it.day(timeZone) }
        return when (granularity) {
            Granularity.DAY -> {
                val counts = days.groupingBy { it }.eachCount()
                (range.startDay..range.endDay).map { Bucket(it, counts[it] ?: 0) }
            }
            Granularity.WEEK -> {
                val counts = days.groupingBy { Dashboard.weekOf(it) }.eachCount()
                (Dashboard.weekOf(range.startDay)..Dashboard.weekOf(range.endDay)).map {
                    Bucket(Dashboard.weekStartDay(it), counts[it] ?: 0)
                }
            }
        }
    }

    /** The average bar, leaving out bars after [today] and the one under way. */
    fun average(buckets: List<Bucket>, granularity: Granularity, today: Long): Double {
        val finished = buckets.filter { bucket ->
            val end = when (granularity) {
                Granularity.DAY -> bucket.startDay
                Granularity.WEEK -> bucket.startDay + 6
            }
            end < today
        }
        return if (finished.isEmpty()) 0.0 else finished.sumOf { it.count }.toDouble() / finished.size
    }

    /** The bar holding [today], drawn lighter while it's under way; -1 if none does. */
    fun currentBucketIndex(buckets: List<Bucket>, granularity: Granularity, today: Long): Int =
        buckets.indexOfLast { it.startDay <= today }.takeIf { index ->
            index >= 0 && when (granularity) {
                Granularity.DAY -> buckets[index].startDay == today
                Granularity.WEEK -> today <= buckets[index].startDay + 6
            }
        } ?: -1

    /** Local midnight at the start of [day] and at the end of [day], for database queries. */
    fun startOfDay(day: Long, timeZone: TimeZone): Date {
        val utc = ExerciseChart.dayToUtcMillis(day)
        return Date(utc - timeZone.getOffset(utc))
    }
}
