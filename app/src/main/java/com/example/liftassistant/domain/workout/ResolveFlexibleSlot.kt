package com.example.liftassistant.domain.workout

import com.example.liftassistant.data.WorkoutSet
import com.example.liftassistant.data.repos.WorkoutExerciseRepository
import com.example.liftassistant.data.repos.WorkoutSetRepository
import com.example.liftassistant.domain.TransactionRunner

/**
 * Fills a flexible slot's placeholder with the exercise the user picked and creates its planned
 * sets, in one transaction. Returns the sets as stored.
 */
class ResolveFlexibleSlot(
    private val workoutExerciseRepository: WorkoutExerciseRepository,
    private val workoutSetRepository: WorkoutSetRepository,
    private val transactionRunner: TransactionRunner
) {
    suspend operator fun invoke(
        workoutExerciseId: Int,
        exerciseId: Int,
        setScheme: String
    ): List<WorkoutSet> = transactionRunner.run {
        workoutExerciseRepository.updateExerciseId(workoutExerciseId, exerciseId)
        insertPlannedSets(workoutSetRepository, workoutExerciseId, setScheme)
    }
}
