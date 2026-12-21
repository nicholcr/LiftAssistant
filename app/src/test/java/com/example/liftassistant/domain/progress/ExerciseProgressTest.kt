package com.example.liftassistant.domain.progress

import com.example.liftassistant.data.ProgressSet
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Date

class ExerciseProgressTest {
    private fun set(workoutId: Int, day: Long, weight: Float, reps: Int, amrap: Boolean = false) =
        ProgressSet(
            workoutId = workoutId,
            workoutName = "Workout $workoutId",
            date = Date(day * 86_400_000L),
            weight = weight,
            reps = reps,
            isAmrap = amrap
        )

    @Test
    fun groupsSetsIntoSessionsKeepingOrder() {
        val sessions = ExerciseProgress.sessions(
            listOf(
                set(2, day = 10, weight = 145f, reps = 8),
                set(2, day = 10, weight = 155f, reps = 6),
                set(1, day = 5, weight = 135f, reps = 10),
            )
        )
        assertEquals(listOf(2, 1), sessions.map { it.workoutId })
        assertEquals(listOf(145f, 155f), sessions[0].sets.map { it.weight })
        assertEquals("Workout 2", sessions[0].workoutName)
        assertEquals(Date(10 * 86_400_000L), sessions[0].date)
    }

    @Test
    fun noSetsMeansNoSessions() {
        assertTrue(ExerciseProgress.sessions(emptyList()).isEmpty())
        assertTrue(ExerciseProgress.bestRepsByWeight(emptyList()).isEmpty())
    }

    @Test
    fun sessionTopWeightRepsAndVolume() {
        val session = ExerciseProgress.sessions(
            listOf(
                set(1, 1, 135f, 10),
                set(1, 1, 155f, 5),
                set(1, 1, 155f, 7, amrap = true),
            )
        ).single()
        assertEquals(155f, session.topWeight)
        assertEquals(7, session.repsAtTopWeight)
        assertEquals(135f * 10 + 155f * 5 + 155f * 7, session.volume)
        assertTrue(session.sets.last().isAmrap)
    }

    @Test
    fun bestRepsAtEachWeightHeaviestFirst() {
        // Spec example (R-HI-5): "155 × 12".
        val sessions = ExerciseProgress.sessions(
            listOf(
                set(3, 20, 155f, 12),
                set(3, 20, 155f, 9),
                set(2, 10, 145f, 12),
                set(1, 5, 135f, 15),
                set(1, 5, 145f, 10),
            )
        )
        val records = ExerciseProgress.bestRepsByWeight(sessions)
        assertEquals(listOf(155f to 12, 145f to 12, 135f to 15), records.map { it.weight to it.reps })
    }

    @Test
    fun aRowIsBeatenWhenAHeavierWeightWasDoneForAsManyReps() {
        val sessions = ExerciseProgress.sessions(
            listOf(
                set(2, 10, 155f, 12),
                set(1, 5, 145f, 12),
                set(1, 5, 135f, 15),
                set(1, 5, 125f, 10),
            )
        )
        val beaten = ExerciseProgress.bestRepsByWeight(sessions).associate { it.weight to it.isBeaten }
        assertEquals(mapOf(155f to false, 145f to true, 135f to false, 125f to true), beaten)
    }

    @Test
    fun recordDateAndWorkoutAreTheFirstTimeTheBestWasDone() {
        // Newest first, as the DAO returns them; 155 × 10 was first done on day 5.
        val sessions = ExerciseProgress.sessions(
            listOf(
                set(3, 20, 155f, 10),
                set(2, 10, 155f, 8),
                set(1, 5, 155f, 10),
            )
        )
        val record = ExerciseProgress.bestRepsByWeight(sessions).single()
        assertEquals(10, record.reps)
        assertEquals(Date(5 * 86_400_000L), record.date)
        assertEquals(1, record.workoutId)
    }

    @Test
    fun assistedBodyweightSetsSortWithLessAssistanceAsHeavier() {
        val sessions = ExerciseProgress.sessions(
            listOf(
                set(1, 1, 0f, 6),
                set(1, 1, -20f, 8),
                set(1, 1, -40f, 8),
                set(1, 1, 25f, 3),
            )
        )
        val records = ExerciseProgress.bestRepsByWeight(sessions)
        assertEquals(listOf(25f, 0f, -20f, -40f), records.map { it.weight })
        assertEquals(listOf(false, false, false, true), records.map { it.isBeaten })
    }
}
