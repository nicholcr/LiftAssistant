package com.example.liftassistant.domain.exercise

import com.example.liftassistant.data.Exercise
import com.example.liftassistant.data.repos.ExerciseRepository
import com.example.liftassistant.domain.TransactionRunner
import java.util.Date

/**
 * Deletes an exercise the user has confirmed (R-EX-8). One that no workout or routine uses is
 * removed for good. One with history is archived instead: it leaves the exercise list and
 * pickers and frees its name, but past workouts still show it with their sets.
 *
 * Routine slots that name an archived exercise are left as they are for now; turning them into
 * flexible slots (R-RT-8) comes with the slot tag changes.
 */
class DeleteExercise(
    private val exerciseRepository: ExerciseRepository,
    private val transactionRunner: TransactionRunner,
    private val now: () -> Date = { Date() }
) {
    enum class Outcome { DELETED, ARCHIVED }

    suspend operator fun invoke(exercise: Exercise): Outcome = transactionRunner.run {
        if (exerciseRepository.findExerciseUsage(exercise.id).isInUse) {
            val stored = exerciseRepository.findExerciseWithCategories(exercise.id)?.exercise ?: exercise
            exerciseRepository.updateExercise(stored.copy(archivedAt = now()))
            Outcome.ARCHIVED
        } else {
            exerciseRepository.deleteExercise(exercise)
            Outcome.DELETED
        }
    }
}
