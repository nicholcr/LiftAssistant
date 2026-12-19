package com.example.liftassistant.domain.workout

import com.example.liftassistant.data.WorkoutExercise
import com.example.liftassistant.data.repos.WorkoutExerciseRepository
import com.example.liftassistant.domain.TransactionRunner

/** Saves the new `order` of every given workout exercise in one transaction. */
class ReorderWorkoutExercises(
    private val workoutExerciseRepository: WorkoutExerciseRepository,
    private val transactionRunner: TransactionRunner
) {
    suspend operator fun invoke(workoutExercises: List<WorkoutExercise>) = transactionRunner.run {
        workoutExercises.forEach { workoutExerciseRepository.updateWorkoutExercise(it) }
    }
}
