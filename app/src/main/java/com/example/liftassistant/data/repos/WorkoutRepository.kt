package com.example.liftassistant.data.repos

import com.example.liftassistant.data.Workout
import kotlinx.coroutines.flow.Flow
import java.util.Date

interface WorkoutRepository {
    fun getAllWorkoutStream(): Flow<List<Workout>>
    fun getWorkoutStream(id: Int): Flow<Workout?>
    fun getWorkoutsForRoutineStream(routineId: Int): Flow<List<Workout>>
    fun getInProgressWorkoutStream(): Flow<Workout?>
    suspend fun insertWorkout(workout: Workout): Long
    suspend fun deleteWorkout(workout: Workout)
    suspend fun updateWorkout(workout: Workout)
    suspend fun setEndTime(workoutId: Int, endTime: Date)
    /** One-shot read, safe to call inside a transaction. */
    suspend fun findInProgressWorkout(): Workout?
    suspend fun findWorkout(id: Int): Workout?
}
