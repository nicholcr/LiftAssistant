package com.example.liftassistant.domain.exercise

import com.example.liftassistant.data.Exercise
import com.example.liftassistant.data.RoutineSlotCategory
import com.example.liftassistant.data.repos.ExerciseRepository
import com.example.liftassistant.data.repos.RoutineSlotRepository
import com.example.liftassistant.domain.TransactionRunner
import java.util.Date

/**
 * Deletes an exercise the user has confirmed (R-EX-8). One that no workout or routine uses is
 * removed for good. One with history is archived instead: it leaves the exercise list and
 * pickers and frees its name, but past workouts still show it with their sets.
 *
 * Routine slots that had it as their fixed exercise become flexible slots named after it, with
 * its tags (R-RT-8).
 */
class DeleteExercise(
    private val exerciseRepository: ExerciseRepository,
    private val routineSlotRepository: RoutineSlotRepository,
    private val transactionRunner: TransactionRunner,
    private val now: () -> Date = { Date() }
) {
    enum class Outcome { DELETED, ARCHIVED }

    suspend operator fun invoke(exercise: Exercise): Outcome = transactionRunner.run {
        if (exerciseRepository.findExerciseUsage(exercise.id).isInUse) {
            val stored = exerciseRepository.findExerciseWithCategories(exercise.id)
            val row = stored?.exercise ?: exercise
            exerciseRepository.updateExercise(row.copy(archivedAt = now()))
            val tagIds = stored?.categories.orEmpty().map { it.id }
            routineSlotRepository.findSlotsWithFixedExercise(exercise.id).forEach { slot ->
                routineSlotRepository.updateRoutineSlot(slot.copy(fixedExerciseId = null, name = row.name))
                routineSlotRepository.deleteCategoriesForSlot(slot.id)
                if (tagIds.isNotEmpty()) {
                    routineSlotRepository.insertSlotCategories(
                        tagIds.map { RoutineSlotCategory(slotId = slot.id, categoryId = it) }
                    )
                }
            }
            Outcome.ARCHIVED
        } else {
            exerciseRepository.deleteExercise(exercise)
            Outcome.DELETED
        }
    }
}
