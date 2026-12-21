package com.example.liftassistant.domain.progress

import java.util.Date
import java.util.TimeZone
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.log10
import kotlin.math.pow

/** What the exercise chart plots, one value per day (R-PG-6). */
enum class ProgressMetric {
    /** Heaviest completed set that day (the most added weight on bodyweight exercises). */
    TOP_WEIGHT,

    /** Weight × reps summed over the day's sets. */
    VOLUME,

    /** Most reps in one set that day. */
    TOP_REPS
}

/** How far back the chart looks. [days] is null for all time. */
enum class ChartRange(val days: Int?) {
    ONE_MONTH(30),
    THREE_MONTHS(91),
    SIX_MONTHS(182),
    ONE_YEAR(365),
    ALL(null)
}

/**
 * One point on the chart: a calendar day with at least one session. [isNewBest] marks a day that
 * beat every earlier day on the plotted metric (only for top weight and top reps). [topWeight]
 * and [repsAtTopWeight] describe the day's best set, for the point's label.
 */
data class ChartPoint(
    val day: Long,
    val value: Double,
    val isNewBest: Boolean,
    val topWeight: Float,
    val repsAtTopWeight: Int
)

/** A y-axis from [min] to [max] with a guideline every [step]. */
data class ChartAxis(val min: Double, val max: Double, val step: Double)

/** Pure functions behind the exercise chart. */
object ExerciseChart {
    private const val DAY_MILLIS = 86_400_000L

    /** The calendar day of [date] in [timeZone], as days since 1970-01-01. */
    fun epochDay(date: Date, timeZone: TimeZone = TimeZone.getDefault()): Long =
        Math.floorDiv(date.time + timeZone.getOffset(date.time), DAY_MILLIS)

    /** Midnight UTC of [day]: format it with a UTC formatter to get the calendar date back. */
    fun dayToUtcMillis(day: Long): Long = day * DAY_MILLIS

    /** The metric a new chart starts on: reps for bodyweight exercises, top weight otherwise. */
    fun defaultMetric(isBodyweight: Boolean): ProgressMetric =
        if (isBodyweight) ProgressMetric.TOP_REPS else ProgressMetric.TOP_WEIGHT

    /**
     * The chart's points, oldest first, for the days within [range] of [now]. Two workouts on
     * one day make one point: the higher value, or for volume the sum. New bests are judged
     * against all earlier days, including ones before the range starts.
     */
    fun points(
        sessions: List<ExerciseSession>,
        metric: ProgressMetric,
        range: ChartRange,
        now: Long,
        timeZone: TimeZone = TimeZone.getDefault()
    ): List<ChartPoint> {
        val byDay = sessions
            .groupBy { epochDay(it.date, timeZone) }
            .toSortedMap()

        var bestSoFar: Double? = null
        val all = byDay.map { (day, daySessions) ->
            val sets = daySessions.flatMap { it.sets }
            val value = when (metric) {
                ProgressMetric.TOP_WEIGHT -> sets.maxOf { it.weight }.toDouble()
                ProgressMetric.VOLUME -> daySessions.sumOf { it.volume.toDouble() }
                ProgressMetric.TOP_REPS -> sets.maxOf { it.reps }.toDouble()
            }
            val previousBest = bestSoFar
            val isNewBest = metric != ProgressMetric.VOLUME && previousBest != null && value > previousBest
            if (previousBest == null || value > previousBest) bestSoFar = value
            val topWeight = sets.maxOf { it.weight }
            ChartPoint(
                day = day,
                value = value,
                isNewBest = isNewBest,
                topWeight = topWeight,
                repsAtTopWeight = sets.filter { it.weight == topWeight }.maxOf { it.reps }
            )
        }

        val days = range.days ?: return all
        val firstDay = epochDay(Date(now), timeZone) - days
        return all.filter { it.day >= firstDay }
    }

    /**
     * A y-axis that fits [values] with some room above and below, on round numbers, with about
     * [intervals] guidelines. Weights can be negative (assisted bodyweight sets).
     */
    fun axis(values: List<Double>, intervals: Int = 4): ChartAxis {
        if (values.isEmpty()) return ChartAxis(0.0, 1.0, 1.0)
        val low = values.min()
        val high = values.max()
        val spread = (high - low).takeIf { it > 0 } ?: maxOf(kotlin.math.abs(high) * 0.2, 5.0)
        val step = niceStep(spread * 1.2 / intervals)
        var min = floor((low - spread * 0.1) / step) * step
        val max = ceil((high + spread * 0.1) / step) * step
        // Don't dip below zero for metrics that can't be negative.
        if (low >= 0 && min < 0) min = 0.0
        return ChartAxis(min, if (max > min) max else min + step, step)
    }

    /** The smallest of 1, 2, 2.5 or 5 × 10ⁿ that is at least [raw]. */
    private fun niceStep(raw: Double): Double {
        val magnitude = 10.0.pow(floor(log10(raw)))
        val fraction = raw / magnitude
        val nice = when {
            fraction <= 1.0 -> 1.0
            fraction <= 2.0 -> 2.0
            fraction <= 2.5 -> 2.5
            fraction <= 5.0 -> 5.0
            else -> 10.0
        }
        return nice * magnitude
    }

    /** Days between labels on the x-axis so that about [labels] dates fit. */
    fun labelSpacingDays(points: List<ChartPoint>, labels: Int = 4): Int {
        if (points.size < 2) return 1
        val span = points.last().day - points.first().day
        return maxOf(1, ceil(span.toDouble() / (labels - 1)).toInt())
    }
}
