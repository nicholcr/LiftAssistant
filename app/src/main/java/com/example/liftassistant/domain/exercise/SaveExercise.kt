package com.example.liftassistant.domain.exercise

import com.example.liftassistant.data.Exercise
import com.example.liftassistant.data.ExerciseCategory
import com.example.liftassistant.data.repos.ExerciseRepository
import com.example.liftassistant.domain.TransactionRunner

/**
 * Creates an exercise (id 0) or updates one, and replaces its category links with
 * [categoryIds], in one transaction. Returns the exercise's id.
 */
class SaveExercise(
    private val exerciseRepository: ExerciseRepository,
    private val transactionRunner: TransactionRunner
) {
    suspend operator fun invoke(exercise: Exercise, categoryIds: List<Int>): Int =
        transactionRunner.run {
            val id = if (exercise.id == 0) {
                exerciseRepository.insertExercise(exercise).toInt()
            } else {
                exerciseRepository.updateExercise(exercise)
                exerciseRepository.deleteAllCategoriesForExercise(exercise.id)
                exercise.id
            }
            val links = categoryIds.distinct().map { ExerciseCategory(exerciseId = id, categoryId = it) }
            if (links.isNotEmpty()) {
                exerciseRepository.insertAllExerciseCategories(links)
            }
            id
        }
}
