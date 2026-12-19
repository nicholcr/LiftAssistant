package com.example.liftassistant.domain.workout

import com.example.liftassistant.data.Workout
import com.example.liftassistant.data.WorkoutExercise
import com.example.liftassistant.data.WorkoutSet
import com.example.liftassistant.domain.FakeStore
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.util.Date

class FinishedWorkoutEditTest {
    private val start = Date(1_000_000L)
    private val end = Date(5_000_000L)
    private val finished = Workout(id = 1, name = "Push", date = start, endTime = end)
    private val inProgress = finished.copy(endTime = null)
    private val set = WorkoutSet(id = 1, workoutExerciseId = 1, order = 0, reps = 0, weight = 0f)

    @Test
    fun setsInProgressKeepTheirCompletion() {
        val filled = set.copy(reps = 8, weight = 100f)
        assertNull(filled.withCompletionFor(inProgress, isBodyweight = false).completedAt)
    }

    @Test
    fun filledInSetOfFinishedWorkoutIsCompletedAtItsEnd() {
        val filled = set.copy(reps = 8, weight = 100f)
        assertEquals(end, filled.withCompletionFor(finished, isBodyweight = false).completedAt)
    }

    @Test
    fun alreadyCompletedSetKeepsItsTime() {
        val earlier = Date(2_000_000L)
        val filled = set.copy(reps = 8, weight = 100f, completedAt = earlier)
        assertEquals(earlier, filled.withCompletionFor(finished, isBodyweight = false).completedAt)
    }

    @Test
    fun clearedSetOfFinishedWorkoutIsNoLongerCompleted() {
        val cleared = set.copy(reps = 0, weight = 100f, completedAt = end)
        assertNull(cleared.withCompletionFor(finished, isBodyweight = false).completedAt)
    }

    @Test
    fun bodyweightSetWithoutWeightCounts() {
        val filled = set.copy(reps = 10, weight = 0f)
        assertEquals(end, filled.withCompletionFor(finished, isBodyweight = true).completedAt)
        assertNull(filled.withCompletionFor(finished, isBodyweight = false).completedAt)
    }

    @Test
    fun updateDetailsValidatesAndSaves() = runTest {
        val store = FakeStore()
        store.workouts.insertWorkout(finished)
        val update = UpdateWorkoutDetails(store.workouts)

        assertEquals(UpdateWorkoutDetails.Result.NOT_FINISHED, update(inProgress, "Pull", start, end))
        assertEquals(UpdateWorkoutDetails.Result.BLANK_NAME, update(finished, "  ", start, end))
        assertEquals(UpdateWorkoutDetails.Result.END_BEFORE_START, update(finished, "Pull", end, start))
        assertEquals(UpdateWorkoutDetails.Result.END_BEFORE_START, update(finished, "Pull", start, start))
        assertEquals(finished, store.workouts.findWorkout(1))

        val newEnd = Date(6_000_000L)
        assertEquals(UpdateWorkoutDetails.Result.SAVED, update(finished, " Pull day ", start, newEnd))
        assertEquals(finished.copy(name = "Pull day", endTime = newEnd), store.workouts.findWorkout(1))
    }

    @Test
    fun detailsStreamJoinsExerciseSlotAndSets() = runTest {
        val store = FakeStore()
        store.workouts.insertWorkout(finished)
        store.workoutExercises.insertWorkoutExercise(WorkoutExercise(id = 1, workoutId = 1, exerciseId = null, order = 0))
        store.sets.insertWorkoutSet(set.copy(id = 2, order = 1))
        store.sets.insertWorkoutSet(set.copy(id = 3, order = 0))

        val details = store.workoutExercises.getWorkoutExerciseDetailsStream(1).first()
        assertEquals(1, details.size)
        assertNull(details[0].exercise)
        assertEquals(listOf(3, 2), details[0].orderedSets.map { it.id })
    }
}
