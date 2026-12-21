package com.example.liftassistant.domain.progress

import com.example.liftassistant.data.WorkoutTotals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.Date
import java.util.TimeZone

class ProgressRangesTest {
    private val utc = TimeZone.getTimeZone("UTC")

    /** Noon UTC on the given date. */
    private fun at(year: Int, month: Int, day: Int, hour: Int = 12): Long =
        Calendar.getInstance(utc).apply { clear(); set(year, month, day, hour, 0) }.timeInMillis

    private fun day(year: Int, month: Int, day: Int) = ExerciseChart.epochDay(Date(at(year, month, day)), utc)

    private var nextId = 1
    private fun workout(time: Long, minutes: Int = 60, sets: Int = 10, volume: Double = 1000.0) =
        WorkoutTotals(nextId++, Date(time), Date(time + minutes * 60_000L), sets, volume)

    // Monday 2026-12-21.
    private val today = day(2026, Calendar.DECEMBER, 21)
    private val first = day(2025, Calendar.MARCH, 3)

    private fun resolve(selection: RangeSelection) = ProgressRanges.resolve(selection, today, first)

    @Test
    fun weekRunsMondayToSundayAndStepsBack() {
        val week = resolve(RangeSelection(RangePreset.WEEK))
        assertEquals(DayRange(day(2026, Calendar.DECEMBER, 21), day(2026, Calendar.DECEMBER, 27)), week.days)
        assertEquals(DayRange(day(2026, Calendar.DECEMBER, 14), day(2026, Calendar.DECEMBER, 20)), week.previous)
        assertFalse(week.canStepForward)
        val lastWeek = resolve(RangeSelection(RangePreset.WEEK, offset = 1))
        assertEquals(week.previous, lastWeek.days)
        assertTrue(lastWeek.canStepForward)
    }

    @Test
    fun monthsAndYearsAreCalendarOnes() {
        val february = ProgressRanges.resolve(RangeSelection(RangePreset.MONTH, offset = 1), day(2028, Calendar.MARCH, 10), first)
        // 2028 is a leap year.
        assertEquals(DayRange(day(2028, Calendar.FEBRUARY, 1), day(2028, Calendar.FEBRUARY, 29)), february.days)
        val threeMonths = resolve(RangeSelection(RangePreset.THREE_MONTHS))
        assertEquals(DayRange(day(2026, Calendar.OCTOBER, 1), day(2026, Calendar.DECEMBER, 31)), threeMonths.days)
        assertEquals(DayRange(day(2026, Calendar.JULY, 1), day(2026, Calendar.SEPTEMBER, 30)), threeMonths.previous)
        val lastYear = resolve(RangeSelection(RangePreset.YEAR, offset = 1))
        assertEquals(DayRange(day(2025, Calendar.JANUARY, 1), day(2025, Calendar.DECEMBER, 31)), lastYear.days)
        // Nothing before the first workout's year.
        assertFalse(lastYear.canStepBack)
    }

    @Test
    fun customRangeComparesWithAsLongBeforeIt() {
        val custom = DayRange(day(2026, Calendar.DECEMBER, 10), day(2026, Calendar.DECEMBER, 12))
        val range = resolve(RangeSelection(RangePreset.CUSTOM, custom = custom))
        assertEquals(custom, range.days)
        assertEquals(DayRange(day(2026, Calendar.DECEMBER, 7), day(2026, Calendar.DECEMBER, 9)), range.previous)
        val stepped = resolve(RangeSelection(RangePreset.CUSTOM, offset = 1, custom = custom))
        assertEquals(range.previous, stepped.days)
    }

    @Test
    fun allTimeRunsFromTheFirstWorkoutWithNothingBefore() {
        val all = resolve(RangeSelection(RangePreset.ALL_TIME))
        assertEquals(DayRange(first, today), all.days)
        assertNull(all.previous)
        assertFalse(all.canStepBack)
        assertFalse(all.canStepForward)
    }

    @Test
    fun compareAddsUpTheRangeAndThePeriodBefore() {
        val workouts = listOf(
            workout(at(2026, Calendar.DECEMBER, 1)),
            workout(at(2026, Calendar.DECEMBER, 14), minutes = 50, sets = 12, volume = 5000.0),
            workout(at(2026, Calendar.DECEMBER, 20), minutes = 70, sets = 18, volume = 7000.0),
            workout(at(2026, Calendar.DECEMBER, 21, hour = 7), minutes = 60, sets = 15, volume = 6000.0),
        )
        val week = ProgressRanges.compare(workouts, resolve(RangeSelection(RangePreset.WEEK)), utc)
        assertEquals(PeriodTotals(1, 3_600_000L, 15, 6000.0), week.current)
        assertEquals(PeriodTotals(2, 120 * 60_000L, 30, 12000.0), week.previous)
    }

    @Test
    fun barsArePerDayWeekOrMonthByLength() {
        assertEquals(Granularity.DAY, ProgressRanges.granularity(DayRange(0, 30)))
        assertEquals(Granularity.WEEK, ProgressRanges.granularity(DayRange(0, 91)))
        assertEquals(Granularity.MONTH, ProgressRanges.granularity(DayRange(0, 365)))
    }

    @Test
    fun weeklyBucketsIncludeEmptyWeeksAndAverageLeavesOutTheCurrentOne() {
        val workouts = listOf(
            workout(at(2026, Calendar.DECEMBER, 21)),
            workout(at(2026, Calendar.DECEMBER, 17)),
            workout(at(2026, Calendar.DECEMBER, 15)),
            workout(at(2026, Calendar.DECEMBER, 1)),
        )
        val range = DayRange(day(2026, Calendar.NOVEMBER, 30), day(2026, Calendar.DECEMBER, 27))
        val buckets = ProgressRanges.buckets(workouts, range, Granularity.WEEK, utc)
        assertEquals(listOf(1, 0, 2, 1), buckets.map { it.count })
        assertEquals(today, buckets.last().startDay)
        assertEquals(3, ProgressRanges.currentBucketIndex(buckets, Granularity.WEEK, today))
        assertEquals(1.0, ProgressRanges.average(buckets, Granularity.WEEK, today), 1e-9)
    }

    @Test
    fun monthlyBucketsStartOnTheFirst() {
        val workouts = listOf(workout(at(2026, Calendar.NOVEMBER, 5)), workout(at(2026, Calendar.NOVEMBER, 20)))
        val range = DayRange(day(2026, Calendar.JANUARY, 1), day(2026, Calendar.DECEMBER, 31))
        val buckets = ProgressRanges.buckets(workouts, range, Granularity.MONTH, utc)
        assertEquals(12, buckets.size)
        assertEquals(day(2026, Calendar.NOVEMBER, 1), buckets[10].startDay)
        assertEquals(2, buckets[10].count)
    }
}
