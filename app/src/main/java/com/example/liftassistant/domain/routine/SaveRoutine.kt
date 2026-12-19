package com.example.liftassistant.domain.routine

import com.example.liftassistant.data.RoutineSlot
import com.example.liftassistant.data.WorkoutRoutine
import com.example.liftassistant.data.repos.RoutineSlotRepository
import com.example.liftassistant.data.repos.WorkoutRoutineRepository
import com.example.liftassistant.domain.TransactionRunner

/**
 * Creates a routine (when [routineId] is null) or updates one, and makes its stored slots match
 * [slots], in one transaction. Slots keep their ids when they still exist, so workouts started
 * from the routine stay linked to them. Returns the routine's id.
 */
class SaveRoutine(
    private val workoutRoutineRepository: WorkoutRoutineRepository,
    private val routineSlotRepository: RoutineSlotRepository,
    private val transactionRunner: TransactionRunner
) {
    suspend operator fun invoke(
        routineId: Int?,
        name: String,
        slots: List<RoutineSlot>
    ): Int = transactionRunner.run {
        val id = if (routineId == null) {
            workoutRoutineRepository.insertWorkoutRoutine(WorkoutRoutine(name = name.trim())).toInt()
        } else {
            workoutRoutineRepository.updateWorkoutRoutine(WorkoutRoutine(id = routineId, name = name.trim()))
            routineId
        }
        routineSlotRepository.syncSlotsForRoutine(id, slots)
        id
    }
}
