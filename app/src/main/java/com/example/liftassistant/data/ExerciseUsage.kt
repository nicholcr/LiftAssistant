package com.example.liftassistant.data

/**
 * How many workouts and routines refer to an exercise. An exercise that is still referenced
 * cannot be deleted, because its workout history and routine slots depend on it.
 */
data class ExerciseUsage(
    val workoutCount: Int,
    val routineCount: Int
) {
    val isInUse: Boolean get() = workoutCount > 0 || routineCount > 0
}
