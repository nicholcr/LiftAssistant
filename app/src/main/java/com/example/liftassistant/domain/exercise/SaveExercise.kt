package com.example.liftassistant.domain.exercise

import com.example.liftassistant.data.Exercise
import com.example.liftassistant.data.ExerciseCategory
import com.example.liftassistant.data.repos.ExerciseRepository
import com.example.liftassistant.domain.TransactionRunner

/**
 * Creates an exercise (id 0) or updates one, and replaces its category links with
 * [categoryIds], in one transaction. The name is trimmed and must not be blank or match another
 * active exercise, ignoring case (R-EX-1, R-EX-7).
 */
class SaveExercise(
    private val exerciseRepository: ExerciseRepository,
    private val transactionRunner: TransactionRunner
) {
    sealed interface Result {
        data class Saved(val id: Int) : Result
        data object BlankName : Result
        data class NameTaken(val existingName: String) : Result
    }

    suspend operator fun invoke(exercise: Exercise, categoryIds: List<Int>): Result =
        transactionRunner.run {
            if (exercise.name.isBlank()) return@run Result.BlankName
            val clash = exerciseRepository.findActiveExerciseByName(exercise.name)
            if (clash != null && clash.id != exercise.id) {
                return@run Result.NameTaken(clash.name)
            }
            val id = if (exercise.id == 0) {
                exerciseRepository.insertExercise(exercise).toInt()
            } else {
                // Keep fields this doesn't edit: the archive date and the stat overrides.
                val stored = exerciseRepository.findExerciseWithCategories(exercise.id)?.exercise
                exerciseRepository.updateExercise(
                    exercise.copy(
                        archivedAt = stored?.archivedAt ?: exercise.archivedAt,
                        prOverride = stored?.prOverride,
                        prOverrideAt = stored?.prOverrideAt,
                        latestOverride = stored?.latestOverride,
                        latestOverrideAt = stored?.latestOverrideAt
                    )
                )
                exerciseRepository.deleteAllCategoriesForExercise(exercise.id)
                exercise.id
            }
            val links = categoryIds.distinct().map { ExerciseCategory(exerciseId = id, categoryId = it) }
            if (links.isNotEmpty()) {
                exerciseRepository.insertAllExerciseCategories(links)
            }
            Result.Saved(id)
        }
}
