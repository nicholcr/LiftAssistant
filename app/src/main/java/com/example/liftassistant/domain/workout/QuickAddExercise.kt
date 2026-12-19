package com.example.liftassistant.domain.workout

import com.example.liftassistant.data.Exercise
import com.example.liftassistant.data.ExerciseWithCategories
import com.example.liftassistant.data.WorkoutExercise
import com.example.liftassistant.data.repos.ExerciseRepository
import com.example.liftassistant.data.repos.WorkoutExerciseRepository
import com.example.liftassistant.domain.TransactionRunner

/**
 * Creates a new exercise by name and adds it to a workout ("Create and add", R-EX-6), in one
 * transaction, so a failure can't leave an exercise that was never added. If an active exercise
 * already has that name (ignoring case and surrounding spaces, R-EX-7), that one is added instead.
 */
class QuickAddExercise(
    private val exerciseRepository: ExerciseRepository,
    private val workoutExerciseRepository: WorkoutExerciseRepository,
    private val transactionRunner: TransactionRunner
) {
    data class Result(
        val exercise: ExerciseWithCategories,
        val workoutExercise: WorkoutExercise
    )

    suspend operator fun invoke(workoutId: Int, name: String, order: Int): Result =
        transactionRunner.run {
            val exerciseId = exerciseRepository.findActiveExerciseByName(name)?.id
                ?: exerciseRepository.insertExercise(Exercise(name = name.trim())).toInt()
            val workoutExercise = WorkoutExercise(
                workoutId = workoutId,
                exerciseId = exerciseId,
                order = order
            )
            val workoutExerciseId = workoutExerciseRepository.insertWorkoutExercise(workoutExercise)
            Result(
                exercise = checkNotNull(exerciseRepository.findExerciseWithCategories(exerciseId)),
                workoutExercise = workoutExercise.copy(id = workoutExerciseId.toInt())
            )
        }
}
