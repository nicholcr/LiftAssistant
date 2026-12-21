package com.example.liftassistant.domain.progress

import com.example.liftassistant.data.PrSet
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Date

class PrHistoryTest {
    private fun set(exercise: Int, workout: Int, day: Long, weight: Float, reps: Int, name: String = "E$exercise") =
        PrSet(exercise, name, false, workout, Date(day * 86_400_000L), weight, reps)

    // Oldest workout first, as the DAO returns them.
    private val sets = listOf(
        set(1, 1, 1, 135f, 10, "Bench"),
        set(2, 1, 1, 225f, 5, "Squat"),
        set(1, 2, 3, 145f, 8, "Bench"),
        set(1, 2, 3, 145f, 9, "Bench"),
        set(2, 2, 3, 225f, 6, "Squat"),
        set(1, 3, 5, 140f, 10, "Bench"),
        set(2, 3, 5, 235f, 3, "Squat"),
        set(1, 4, 7, 150f, 6, "Bench"),
    )

    @Test
    fun aPrIsATopSetHeavierThanEveryEarlierWorkout() {
        val events = PrHistory.events(sets)
        assertEquals(
            listOf(Triple("Bench", 145f, 9), Triple("Squat", 235f, 3), Triple("Bench", 150f, 6)),
            events.map { Triple(it.exerciseName, it.weight, it.reps) }
        )
        assertEquals(listOf(135f, 225f, 145f), events.map { it.previousBest })
        assertEquals(listOf(2, 3, 4), events.map { it.workoutId })
    }

    @Test
    fun theFirstWorkoutAndEqualWeightsAreNotPrs() {
        val events = PrHistory.events(sets)
        assertTrue(events.none { it.workoutId == 1 })
        // Squat 225 in workout 2 only equalled the best.
        assertTrue(events.none { it.exerciseName == "Squat" && it.workoutId == 2 })
    }

    @Test
    fun recentIsNewestFirstAndCapped() {
        val events = PrHistory.events(sets)
        assertEquals(listOf(4, 3), PrHistory.recent(events, count = 2).map { it.workoutId })
    }

    @Test
    fun prsInOneWorkout() {
        val events = PrHistory.events(sets)
        assertEquals(listOf("Squat"), PrHistory.inWorkout(events, 3).map { it.exerciseName })
        assertTrue(PrHistory.inWorkout(events, 1).isEmpty())
    }

    @Test
    fun lessAssistanceCountsAsHeavier() {
        val assisted = listOf(
            set(1, 1, 1, -40f, 8),
            set(1, 2, 2, -20f, 8),
            set(1, 3, 3, -30f, 10),
        )
        val events = PrHistory.events(assisted)
        assertEquals(listOf(-20f), events.map { it.weight })
        assertEquals(-40f, events.single().previousBest)
    }
}
