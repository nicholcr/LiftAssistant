package com.example.liftassistant.domain.workout

import com.example.liftassistant.data.WorkoutExercise
import com.example.liftassistant.data.WorkoutSet
import com.example.liftassistant.domain.FakeStore
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Date

class ReplaceWorkoutExerciseTest {
    @Test
    fun replacingKeepsDoneSetsAndClearsPrefilledWeights() = runTest {
        val store = FakeStore()
        store.workoutExercises.insertWorkoutExercise(WorkoutExercise(id = 1, workoutId = 1, exerciseId = 7, order = 0, routineSlotId = null))
        val done = WorkoutSet(id = 1, workoutExerciseId = 1, order = 0, reps = 8, weight = 135f, completedAt = Date(1))
        val typed = WorkoutSet(id = 2, workoutExerciseId = 1, order = 1, reps = 6, weight = 135f)
        val prefilled = WorkoutSet(id = 3, workoutExerciseId = 1, order = 2, reps = 0, weight = 135f, targetReps = 8)
        listOf(done, typed, prefilled).forEach { store.sets.insertWorkoutSet(it) }

        ReplaceWorkoutExercise(store.workoutExercises, store.sets, store.transactionRunner)(1, exerciseId = 9)

        assertEquals(9, store.tables.workoutExercises.getValue(1).exerciseId)
        assertEquals(listOf(done, typed, prefilled.copy(weight = 0f)), store.tables.sets.values.sortedBy { it.id })
    }
}
