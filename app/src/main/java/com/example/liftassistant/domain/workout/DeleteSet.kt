package com.example.liftassistant.domain.workout

import com.example.liftassistant.data.WorkoutSet
import com.example.liftassistant.data.repos.WorkoutSetRepository
import com.example.liftassistant.domain.TransactionRunner

/**
 * Deletes a set and renumbers the rest of that exercise's sets from 0, in one transaction.
 * Returns the remaining sets in order.
 */
class DeleteSet(
    private val workoutSetRepository: WorkoutSetRepository,
    private val transactionRunner: TransactionRunner
) {
    suspend operator fun invoke(set: WorkoutSet): List<WorkoutSet> = transactionRunner.run {
        workoutSetRepository.deleteWorkoutSet(set)
        workoutSetRepository.findSetsForWorkoutExercise(set.workoutExerciseId)
            .mapIndexed { index, remaining ->
                if (remaining.order == index) remaining
                else remaining.copy(order = index).also { workoutSetRepository.updateWorkoutSet(it) }
            }
    }
}
