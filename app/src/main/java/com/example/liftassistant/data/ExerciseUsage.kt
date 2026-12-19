package com.example.liftassistant.data

/**
 * How many workouts and routines refer to an exercise. Deleting an exercise that is still
 * referenced archives it instead, so its history is kept (R-EX-8).
 */
data class ExerciseUsage(
    val workoutCount: Int,
    val routineCount: Int
) {
    val isInUse: Boolean get() = workoutCount > 0 || routineCount > 0
}
