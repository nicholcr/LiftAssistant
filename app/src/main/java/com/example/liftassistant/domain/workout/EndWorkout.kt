package com.example.liftassistant.domain.workout

import com.example.liftassistant.data.repos.ExerciseRepository
import com.example.liftassistant.data.repos.RoutineSlotRepository
import com.example.liftassistant.data.repos.WorkoutExerciseRepository
import com.example.liftassistant.data.repos.WorkoutRepository
import com.example.liftassistant.data.repos.WorkoutSetRepository
import com.example.liftassistant.domain.TransactionRunner
import java.util.Date

/**
 * Ends a workout, in one transaction:
 * - sets its end time, which is what lets its sets count towards PR and latest weight (R-WT-2);
 * - if [completeFilledIn], marks the sets the user filled in but didn't tick as completed
 *   (see WorkoutSet.isFilledIn), so forgetting the ✓ doesn't lose them;
 * - copies each routine slot's set scheme onto its workout exercise, so later routine edits
 *   don't change this workout (R-RT-7).
 *
 * [endAt] replaces "now" as the end time, for a workout left running (R-WO-14).
 *
 * Ending a workout that has already ended does nothing.
 */
class EndWorkout(
    private val workoutRepository: WorkoutRepository,
    private val workoutExerciseRepository: WorkoutExerciseRepository,
    private val workoutSetRepository: WorkoutSetRepository,
    private val exerciseRepository: ExerciseRepository,
    private val routineSlotRepository: RoutineSlotRepository,
    private val transactionRunner: TransactionRunner,
    private val now: () -> Date = { Date() }
) {
    suspend operator fun invoke(
        workoutId: Int,
        completeFilledIn: Boolean = true,
        endAt: Date? = null
    ) = transactionRunner.run {
        val workout = workoutRepository.findWorkout(workoutId) ?: return@run
        if (!workout.isInProgress) return@run
        val endedAt = endAt?.takeIf { it.after(workout.date) } ?: now()

        workoutExerciseRepository.findExercisesForWorkout(workoutId).forEach { workoutExercise ->
            val slotScheme = workoutExercise.routineSlotId
                ?.let { routineSlotRepository.findSlotWithCategories(it) }
                ?.slot?.setScheme
            if (workoutExercise.setScheme == null && slotScheme != null) {
                workoutExerciseRepository.updateWorkoutExercise(
                    workoutExercise.copy(setScheme = slotScheme)
                )
            }

            if (!completeFilledIn) return@forEach
            val exerciseId = workoutExercise.exerciseId ?: return@forEach
            val isBodyweight = exerciseRepository.findExerciseWithCategories(exerciseId)
                ?.exercise?.isBodyweight ?: false
            workoutSetRepository.findSetsForWorkoutExercise(workoutExercise.id)
                .filter { !it.isCompleted && it.isFilledIn(isBodyweight) }
                .forEach { workoutSetRepository.updateWorkoutSet(it.copy(completedAt = endedAt)) }
        }
        workoutRepository.setEndTime(workoutId, endedAt)
    }
}
