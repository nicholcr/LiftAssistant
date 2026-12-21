package com.example.liftassistant.domain.progress

import com.example.liftassistant.data.WorkoutTiming
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Date

class LongWorkoutsTest {
    private val hour = 3_600_000L
    private val minute = 60_000L

    private fun timing(id: Int, startHour: Long, lengthMillis: Long, lastSetAfter: Long? = null) = WorkoutTiming(
        workoutId = id,
        name = "Workout $id",
        date = Date(startHour * hour),
        endTime = Date(startHour * hour + lengthMillis),
        lastSetAt = lastSetAfter?.let { Date(startHour * hour + it) }
    )

    @Test
    fun normalWorkoutsAreLeftAlone() {
        assertTrue(LongWorkouts.find(listOf(timing(1, 0, 75 * minute), timing(2, 48, 4 * hour))).isEmpty())
    }

    @Test
    fun leftRunningWorkoutEndsFiveMinutesAfterItsLastSet() {
        val found = LongWorkouts.find(listOf(timing(1, 0, 50 * hour, lastSetAfter = 70 * minute))).single()
        assertEquals(75 * minute, found.suggestedMillis)
        assertEquals(50 * hour, found.recordedMillis)
        assertEquals(false, found.isEstimate)
    }

    @Test
    fun withoutTickedSetsTheTypicalLengthIsUsed() {
        val timings = listOf(
            timing(1, 0, 50 * minute),
            timing(2, 24, 60 * minute),
            timing(3, 48, 90 * minute),
            timing(4, 72, 30 * hour),
        )
        val found = LongWorkouts.find(timings).single()
        assertEquals(4, found.timing.workoutId)
        assertEquals(60 * minute, found.suggestedMillis)
        assertTrue(found.isEstimate)
    }

    @Test
    fun noOtherWorkoutsMeansOneHour() {
        assertEquals(hour, LongWorkouts.find(listOf(timing(1, 0, 30 * hour))).single().suggestedMillis)
    }

    @Test
    fun newestFirst() {
        val found = LongWorkouts.find(listOf(timing(1, 0, 10 * hour), timing(2, 100, 10 * hour)))
        assertEquals(listOf(2, 1), found.map { it.timing.workoutId })
    }

    @Test
    fun staleEndIsOfferedOnlyForLongWorkoutsIdleForAnHour() {
        val start = Date(0)
        val lastSet = Date(70 * minute)
        assertEquals(Date(75 * minute), LongWorkouts.staleEnd(start, lastSet, Date(20 * hour)))
        // Still within four hours: end now.
        assertEquals(null, LongWorkouts.staleEnd(start, lastSet, Date(3 * hour)))
        // A long workout with a set ticked in the last hour.
        assertEquals(null, LongWorkouts.staleEnd(start, Date(5 * hour), Date(5 * hour + 30 * minute)))
        // Nothing ticked: nothing to go by.
        assertEquals(null, LongWorkouts.staleEnd(start, null, Date(20 * hour)))
    }
}
