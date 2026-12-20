package com.example.liftassistant.domain.workout

import com.example.liftassistant.data.repos.WorkoutExerciseRepository
import com.example.liftassistant.data.repos.WorkoutSetRepository
import com.example.liftassistant.domain.TransactionRunner

/**
 * Swaps the exercise of a workout exercise for another, in a routine slot or not. The planned sets
 * stay (with their targets), and so do sets the user already did, which now count for the new
 * exercise. Rows not done yet lose their weight so the screen fills them in from the new
 * exercise's last time.
 */
class ReplaceWorkoutExercise(
    private val workoutExerciseRepository: WorkoutExerciseRepository,
    private val workoutSetRepository: WorkoutSetRepository,
    private val transactionRunner: TransactionRunner
) {
    suspend operator fun invoke(workoutExerciseId: Int, exerciseId: Int) = transactionRunner.run {
        workoutExerciseRepository.updateExerciseId(workoutExerciseId, exerciseId)
        workoutSetRepository.findSetsForWorkoutExercise(workoutExerciseId)
            .filter { !it.isCompleted && it.reps == 0 && it.weight != 0f }
            .forEach { workoutSetRepository.updateWorkoutSet(it.copy(weight = 0f)) }
    }
}
