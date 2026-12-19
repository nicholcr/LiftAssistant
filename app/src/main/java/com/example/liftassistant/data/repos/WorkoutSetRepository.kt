package com.example.liftassistant.data.repos

import com.example.liftassistant.data.WorkoutSet
import kotlinx.coroutines.flow.Flow
import java.util.Date

interface WorkoutSetRepository {
    fun getSetsForWorkoutExerciseStream(workoutExerciseId: Int): Flow<List<WorkoutSet>>
    suspend fun insertWorkoutSet(workoutSet: WorkoutSet): Long
    suspend fun insertAllWorkoutSets(workoutSets: List<WorkoutSet>)
    suspend fun updateWorkoutSet(workoutSet: WorkoutSet)
    suspend fun deleteWorkoutSet(workoutSet: WorkoutSet)
    /** One-shot read, safe to call inside a transaction. */
    suspend fun findSetsForWorkoutExercise(workoutExerciseId: Int): List<WorkoutSet>
    /** The completed sets of this exercise's previous finished workout (P-CARD-1). */
    suspend fun findLastTimeSets(exerciseId: Int, before: Date, excludeWorkoutId: Int): List<WorkoutSet>
}
