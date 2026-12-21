package com.example.liftassistant.data.repos

import com.example.liftassistant.data.RoutineSearchTerm
import com.example.liftassistant.data.WorkoutRoutine
import kotlinx.coroutines.flow.Flow

interface WorkoutRoutineRepository {
    fun getAllWorkoutRoutineStream(): Flow<List<WorkoutRoutine>>
    /** Exercise and slot names in each routine, for the routine list search. */
    fun getRoutineSearchTermsStream(): Flow<List<RoutineSearchTerm>>
    fun getWorkoutRoutineStream(id: Int): Flow<WorkoutRoutine?>
    suspend fun insertWorkoutRoutine(workoutRoutine: WorkoutRoutine): Long
    suspend fun deleteWorkoutRoutine(workoutRoutine: WorkoutRoutine)
    suspend fun updateWorkoutRoutine(workoutRoutine: WorkoutRoutine)
    /** One-shot read, safe to call inside a transaction. */
    suspend fun findWorkoutRoutine(id: Int): WorkoutRoutine?
}
