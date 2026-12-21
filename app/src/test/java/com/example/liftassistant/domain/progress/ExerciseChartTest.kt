package com.example.liftassistant.domain.progress

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Date
import java.util.TimeZone

class ExerciseChartTest {
    private val utc = TimeZone.getTimeZone("UTC")
    private val day = 86_400_000L
    private val now = 1_000 * day + 12 * 3_600_000L // noon on day 1000

    private fun session(id: Int, dayNumber: Long, vararg sets: Pair<Float, Int>, hour: Int = 18) = ExerciseSession(
        workoutId = id,
        workoutName = "W$id",
        date = Date(dayNumber * day + hour * 3_600_000L),
        sets = sets.map { (w, r) -> SessionSet(w, r) }
    )

    // Newest first, as the screen holds them.
    private val sessions = listOf(
        session(4, 999, 155f to 8, 155f to 7),
        session(3, 990, 150f to 10, 150f to 9),
        session(2, 980, 155f to 6),
        session(1, 700, 135f to 12),
    )

    @Test
    fun topWeightPointsOldestFirstWithNewBests() {
        val points = ExerciseChart.points(sessions, ProgressMetric.TOP_WEIGHT, ChartRange.ALL, now, utc)
        assertEquals(listOf(700L, 980L, 990L, 999L), points.map { it.day })
        assertEquals(listOf(135.0, 155.0, 150.0, 155.0), points.map { it.value })
        // The first day is never a new best; an equal top weight isn't one either.
        assertEquals(listOf(false, true, false, false), points.map { it.isNewBest })
        assertEquals(listOf(12, 6, 10, 8), points.map { it.repsAtTopWeight })
    }

    @Test
    fun rangeKeepsRecentDaysButJudgesBestsOnAllHistory() {
        val points = ExerciseChart.points(sessions, ProgressMetric.TOP_WEIGHT, ChartRange.ONE_MONTH, now, utc)
        assertEquals(listOf(980L, 990L, 999L), points.map { it.day })
        assertTrue(points.first().isNewBest)
    }

    @Test
    fun volumeAndRepsMetrics() {
        val volume = ExerciseChart.points(sessions, ProgressMetric.VOLUME, ChartRange.ALL, now, utc)
        assertEquals(listOf(1620.0, 930.0, 2850.0, 2325.0), volume.map { it.value })
        assertTrue(volume.none { it.isNewBest })

        val reps = ExerciseChart.points(sessions, ProgressMetric.TOP_REPS, ChartRange.ALL, now, utc)
        assertEquals(listOf(12.0, 6.0, 10.0, 8.0), reps.map { it.value })
        assertTrue(reps.none { it.isNewBest })
    }

    @Test
    fun twoWorkoutsOnOneDayMakeOnePoint() {
        val sameDay = listOf(
            session(2, 999, 100f to 10, hour = 19),
            session(1, 999, 120f to 5, hour = 8),
        )
        val top = ExerciseChart.points(sameDay, ProgressMetric.TOP_WEIGHT, ChartRange.ALL, now, utc).single()
        assertEquals(120.0, top.value, 0.0)
        assertEquals(5, top.repsAtTopWeight)
        val volume = ExerciseChart.points(sameDay, ProgressMetric.VOLUME, ChartRange.ALL, now, utc).single()
        assertEquals(1600.0, volume.value, 0.0)
    }

    @Test
    fun daysFollowTheLocalCalendar() {
        // 23:30 UTC on day 999 is already day 1000 in UTC+2.
        val late = Date(999 * day + 23 * 3_600_000L + 30 * 60_000L)
        assertEquals(999L, ExerciseChart.epochDay(late, utc))
        assertEquals(1000L, ExerciseChart.epochDay(late, TimeZone.getTimeZone("GMT+02:00")))
    }

    @Test
    fun defaultMetricIsRepsForBodyweight() {
        assertEquals(ProgressMetric.TOP_REPS, ExerciseChart.defaultMetric(isBodyweight = true))
        assertEquals(ProgressMetric.TOP_WEIGHT, ExerciseChart.defaultMetric(isBodyweight = false))
    }

    @Test
    fun axisUsesRoundNumbersAroundTheData() {
        val axis = ExerciseChart.axis(listOf(135.0, 155.0, 150.0))
        assertTrue(axis.min <= 135.0 && axis.max >= 155.0)
        assertTrue(axis.min > 0.0) // doesn't flatten the line by starting at zero
        assertEquals(0.0, axis.min % axis.step, 1e-9)
        assertEquals(0.0, axis.max % axis.step, 1e-9)
        val intervals = (axis.max - axis.min) / axis.step
        assertTrue("$axis", intervals in 3.0..7.0)
    }

    @Test
    fun axisHandlesOnePointAndNegativeWeights() {
        val single = ExerciseChart.axis(listOf(100.0))
        assertTrue(single.min < 100.0 && single.max > 100.0)
        val assisted = ExerciseChart.axis(listOf(-40.0, -20.0, 0.0))
        assertTrue(assisted.min <= -40.0 && assisted.max >= 0.0)
        val reps = ExerciseChart.axis(listOf(0.0, 2.0))
        assertEquals(0.0, reps.min, 0.0)
    }

    @Test
    fun labelSpacingSpreadsAboutFourDates() {
        val points = ExerciseChart.points(sessions, ProgressMetric.TOP_WEIGHT, ChartRange.ALL, now, utc)
        assertEquals(100, ExerciseChart.labelSpacingDays(points))
        assertEquals(1, ExerciseChart.labelSpacingDays(points.take(1)))
    }
}
