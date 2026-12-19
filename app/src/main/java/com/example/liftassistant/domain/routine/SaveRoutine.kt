package com.example.liftassistant.domain.routine

import com.example.liftassistant.data.RoutineSlot
import com.example.liftassistant.data.RoutineSlotWithCategories
import com.example.liftassistant.data.SetScheme
import com.example.liftassistant.data.WorkoutExercise
import com.example.liftassistant.data.WorkoutRoutine
import com.example.liftassistant.data.WorkoutSet
import com.example.liftassistant.data.repos.ExerciseRepository
import com.example.liftassistant.data.repos.RoutineSlotRepository
import com.example.liftassistant.data.repos.WorkoutExerciseRepository
import com.example.liftassistant.data.repos.WorkoutRepository
import com.example.liftassistant.data.repos.WorkoutRoutineRepository
import com.example.liftassistant.data.repos.WorkoutSetRepository
import com.example.liftassistant.domain.TransactionRunner
import com.example.liftassistant.domain.workout.insertPlannedSets

/**
 * Creates a routine (when [routineId] is null) or updates one, and makes its stored slots and
 * their tags match [slots]. Slots keep their ids when they still exist, so workouts started from
 * the routine stay linked to them. Returns the routine's id.
 *
 * If a workout started from this routine is in progress, it is updated to match, in the same
 * transaction (R-RT-7). Finished workouts are never touched (R-RT-6), and neither is anything the
 * user has logged: completed or filled-in sets are never changed or removed.
 * - Added slot: added at the end of the workout (fixed: with its planned sets; flexible: to pick).
 * - Removed slot: its exercise is removed, unless it has logged sets, then it stays as a plain
 *   exercise.
 * - Fixed exercise changed, or fixed slot made flexible: the exercise is swapped, unless sets are
 *   logged.
 * - Set scheme changed: rep targets update, missing sets are added, and extra empty sets removed.
 */
class SaveRoutine(
    private val workoutRoutineRepository: WorkoutRoutineRepository,
    private val routineSlotRepository: RoutineSlotRepository,
    private val workoutRepository: WorkoutRepository,
    private val workoutExerciseRepository: WorkoutExerciseRepository,
    private val workoutSetRepository: WorkoutSetRepository,
    private val exerciseRepository: ExerciseRepository,
    private val transactionRunner: TransactionRunner
) {
    suspend operator fun invoke(
        routineId: Int?,
        name: String,
        slots: List<RoutineSlotWithCategories>
    ): Int = transactionRunner.run {
        val id = if (routineId == null) {
            workoutRoutineRepository.insertWorkoutRoutine(WorkoutRoutine(name = name.trim())).toInt()
        } else {
            workoutRoutineRepository.updateWorkoutRoutine(WorkoutRoutine(id = routineId, name = name.trim()))
            routineId
        }

        val workout = workoutRepository.findInProgressWorkout()?.takeIf { it.routineUsedId == id }
        val oldSlots = routineSlotRepository.findSlotsWithCategoriesForRoutine(id).associate { it.slot.id to it.slot }
        val linked = workout?.let { w ->
            workoutExerciseRepository.findExercisesForWorkout(w.id)
                .filter { we -> we.routineSlotId?.let { it in oldSlots } == true }
                .associateBy { it.routineSlotId!! }
        }.orEmpty()

        val savedIds = routineSlotRepository.syncSlotsForRoutine(id, slots)

        if (workout != null) {
            val saved = savedIds.zip(slots).map { (slotId, item) -> item.slot.copy(id = slotId, routineId = id) }
            syncWorkout(workout.id, oldSlots, saved, linked)
        }
        id
    }

    private suspend fun syncWorkout(
        workoutId: Int,
        oldSlots: Map<Int, RoutineSlot>,
        saved: List<RoutineSlot>,
        linked: Map<Int, WorkoutExercise>
    ) {
        val savedIds = saved.map { it.id }.toSet()
        linked.filterKeys { it !in savedIds }.values.forEach { workoutExercise ->
            if (hasLoggedSets(workoutExercise)) {
                workoutExerciseRepository.updateWorkoutExercise(workoutExercise.copy(routineSlotId = null))
            } else {
                deleteSets(workoutExercise.id)
                workoutExerciseRepository.deleteWorkoutExercise(workoutExercise)
            }
        }

        var nextOrder = (workoutExerciseRepository.findExercisesForWorkout(workoutId).maxOfOrNull { it.order } ?: -1) + 1
        saved.forEach { slot ->
            val existing = linked[slot.id]
            if (existing == null) {
                val workoutExerciseId = workoutExerciseRepository.insertWorkoutExercise(
                    WorkoutExercise(
                        workoutId = workoutId,
                        exerciseId = slot.fixedExerciseId,
                        order = nextOrder++,
                        routineSlotId = slot.id
                    )
                ).toInt()
                if (slot.fixedExerciseId != null) {
                    insertPlannedSets(workoutSetRepository, workoutExerciseId, slot.setScheme)
                }
            } else {
                updateLinkedExercise(existing, oldSlots[slot.id], slot)
            }
        }
    }

    private suspend fun updateLinkedExercise(
        workoutExercise: WorkoutExercise,
        oldSlot: RoutineSlot?,
        slot: RoutineSlot
    ) {
        val wasFixed = oldSlot?.fixedExerciseId != null
        val wantedExerciseId = when {
            slot.fixedExerciseId != null -> slot.fixedExerciseId
            wasFixed -> null // made flexible: back to an unresolved slot
            else -> workoutExercise.exerciseId // flexible stays flexible: keep the user's pick
        }
        if (wantedExerciseId != workoutExercise.exerciseId && !hasLoggedSets(workoutExercise)) {
            deleteSets(workoutExercise.id)
            workoutExerciseRepository.updateWorkoutExercise(workoutExercise.copy(exerciseId = wantedExerciseId))
            if (wantedExerciseId != null) {
                insertPlannedSets(workoutSetRepository, workoutExercise.id, slot.setScheme)
            }
        } else if (workoutExercise.exerciseId != null && oldSlot?.setScheme != slot.setScheme) {
            reconcileSets(workoutExercise, slot.setScheme)
        }
    }

    /** Applies a new set scheme to a workout exercise without touching logged sets. */
    private suspend fun reconcileSets(workoutExercise: WorkoutExercise, setScheme: String) {
        val planned = SetScheme.parse(setScheme)
        val sets = workoutSetRepository.findSetsForWorkoutExercise(workoutExercise.id)
        val isBodyweight = isBodyweight(workoutExercise)
        planned.forEachIndexed { index, plan ->
            val set = sets.getOrNull(index)
            if (set == null) {
                workoutSetRepository.insertWorkoutSet(
                    WorkoutSet(
                        workoutExerciseId = workoutExercise.id,
                        order = index,
                        reps = 0,
                        weight = 0f,
                        isAmrap = plan.isAmrap,
                        targetReps = plan.reps,
                        targetRepsMax = plan.repsMax
                    )
                )
            } else if (!set.isCompleted) {
                workoutSetRepository.updateWorkoutSet(
                    set.copy(isAmrap = plan.isAmrap, targetReps = plan.reps, targetRepsMax = plan.repsMax)
                )
            }
        }
        sets.drop(planned.size)
            .filter { !it.isCompleted && !it.isFilledIn(isBodyweight) }
            .forEach { workoutSetRepository.deleteWorkoutSet(it) }
    }

    private suspend fun isBodyweight(workoutExercise: WorkoutExercise): Boolean =
        workoutExercise.exerciseId
            ?.let { exerciseRepository.findExerciseWithCategories(it)?.exercise?.isBodyweight }
            ?: false

    private suspend fun hasLoggedSets(workoutExercise: WorkoutExercise): Boolean {
        val isBodyweight = isBodyweight(workoutExercise)
        return workoutSetRepository.findSetsForWorkoutExercise(workoutExercise.id)
            .any { it.isCompleted || it.isFilledIn(isBodyweight) }
    }

    private suspend fun deleteSets(workoutExerciseId: Int) {
        workoutSetRepository.findSetsForWorkoutExercise(workoutExerciseId)
            .forEach { workoutSetRepository.deleteWorkoutSet(it) }
    }
}
