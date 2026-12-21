package com.example.liftassistant.data.repos

import com.example.liftassistant.data.ProgressSet
import com.example.liftassistant.data.WorkoutTotals
import kotlinx.coroutines.flow.Flow

/** Read-only history for the progress screens, computed from finished workouts. */
interface ProgressRepository {
    /** Completed sets of one exercise, newest workout first (see [ProgressSet]). */
    fun getExerciseSetsStream(exerciseId: Int): Flow<List<ProgressSet>>

    /** Every finished workout with its totals, oldest first (see [WorkoutTotals]). */
    fun getWorkoutTotalsStream(): Flow<List<WorkoutTotals>>
}
