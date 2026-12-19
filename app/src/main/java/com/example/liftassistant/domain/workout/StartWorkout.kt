package com.example.liftassistant.domain.workout

import com.example.liftassistant.data.SetScheme
import com.example.liftassistant.data.Workout
import com.example.liftassistant.data.WorkoutExercise
import com.example.liftassistant.data.WorkoutSet
import com.example.liftassistant.data.repos.RoutineSlotRepository
import com.example.liftassistant.data.repos.WorkoutExerciseRepository
import com.example.liftassistant.data.repos.WorkoutRepository
import com.example.liftassistant.data.repos.WorkoutRoutineRepository
import com.example.liftassistant.data.repos.WorkoutSetRepository
import com.example.liftassistant.domain.TransactionRunner
import java.util.Calendar
import java.util.Date

/**
 * Starts a workout, optionally from a routine, and returns its id. Only one workout can be in
 * progress (R-WO-2), so if one already is, its id is returned and nothing is created.
 *
 * From a routine, each fixed slot becomes a workout exercise with one empty set per set in its
 * scheme, and each flexible slot becomes a placeholder (no exercise yet) that the user resolves
 * during the workout. All rows are written in one transaction.
 */
class StartWorkout(
    private val workoutRepository: WorkoutRepository,
    private val workoutRoutineRepository: WorkoutRoutineRepository,
    private val routineSlotRepository: RoutineSlotRepository,
    private val workoutExerciseRepository: WorkoutExerciseRepository,
    private val workoutSetRepository: WorkoutSetRepository,
    private val transactionRunner: TransactionRunner,
    private val now: () -> Date = { Date() }
) {
    suspend operator fun invoke(routineId: Int?): Int = transactionRunner.run {
        workoutRepository.findInProgressWorkout()?.let { return@run it.id }

        val routine = routineId?.let { workoutRoutineRepository.findWorkoutRoutine(it) }
        val startedAt = now()
        val workoutId = workoutRepository.insertWorkout(
            Workout(
                name = routine?.name ?: timeOfDayName(startedAt),
                date = startedAt,
                routineUsedId = routine?.id
            )
        ).toInt()

        if (routine != null) {
            routineSlotRepository.findSlotsForRoutine(routine.id)
                .filter { it.fixedExerciseId != null || it.categoryLabel != null }
                .forEachIndexed { index, slot ->
                    val workoutExerciseId = workoutExerciseRepository.insertWorkoutExercise(
                        WorkoutExercise(
                            workoutId = workoutId,
                            exerciseId = slot.fixedExerciseId,
                            order = index,
                            routineSlotId = slot.id
                        )
                    ).toInt()
                    if (slot.fixedExerciseId != null) {
                        insertPlannedSets(workoutSetRepository, workoutExerciseId, slot.setScheme)
                    }
                }
        }
        workoutId
    }

    private fun timeOfDayName(date: Date): String {
        val hour = Calendar.getInstance().apply { time = date }.get(Calendar.HOUR_OF_DAY)
        return when (hour) {
            in 5..11 -> "Morning Workout"
            in 12..16 -> "Afternoon Workout"
            in 17..20 -> "Evening Workout"
            else -> "Night Workout"
        }
    }
}

/**
 * Inserts one empty set per set in [setScheme] and returns them as stored. Reps and weight start
 * empty (R-SS-3); the scheme's rep targets are kept on the set for the recommendation, not shown
 * as hints (R-WO-12).
 */
internal suspend fun insertPlannedSets(
    workoutSetRepository: WorkoutSetRepository,
    workoutExerciseId: Int,
    setScheme: String
): List<WorkoutSet> {
    val sets = SetScheme.parse(setScheme).mapIndexed { index, planned ->
        WorkoutSet(
            workoutExerciseId = workoutExerciseId,
            order = index,
            reps = 0,
            weight = 0f,
            isAmrap = planned.isAmrap,
            targetReps = planned.reps,
            targetRepsMax = planned.repsMax
        )
    }
    if (sets.isEmpty()) return emptyList()
    workoutSetRepository.insertAllWorkoutSets(sets)
    return workoutSetRepository.findSetsForWorkoutExercise(workoutExerciseId)
}
