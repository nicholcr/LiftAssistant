package com.example.liftassistant.domain.workout

import com.example.liftassistant.data.WorkoutSet
import com.example.liftassistant.data.repos.WorkoutSetRepository
import com.example.liftassistant.domain.TransactionRunner

/**
 * Deletes a set and renumbers the rest of that exercise's sets from 0, in one transaction.
 * Returns the remaining sets in order. [undo] puts a deleted set back where it was.
 */
class DeleteSet(
    private val workoutSetRepository: WorkoutSetRepository,
    private val transactionRunner: TransactionRunner
) {
    suspend operator fun invoke(set: WorkoutSet): List<WorkoutSet> = transactionRunner.run {
        workoutSetRepository.deleteWorkoutSet(set)
        renumber(workoutSetRepository.findSetsForWorkoutExercise(set.workoutExerciseId))
    }

    /**
     * Reinserts [set], with its id and values, as the [index]th set of its exercise (0-based;
     * clamped to the sets there now) and renumbers the others around it. Returns all the sets.
     */
    suspend fun undo(set: WorkoutSet, index: Int): List<WorkoutSet> = transactionRunner.run {
        val others = workoutSetRepository.findSetsForWorkoutExercise(set.workoutExerciseId)
        val position = index.coerceIn(0, others.size)
        // Move the later sets first so no two sets share an order at any point.
        val after = renumber(others.drop(position), from = position + 1)
        val restored = set.copy(order = position)
        workoutSetRepository.insertWorkoutSet(restored)
        others.take(position) + restored + after
    }

    private suspend fun renumber(sets: List<WorkoutSet>, from: Int = 0): List<WorkoutSet> =
        sets.mapIndexed { index, set ->
            val order = from + index
            if (set.order == order) set
            else set.copy(order = order).also { workoutSetRepository.updateWorkoutSet(it) }
        }
}
