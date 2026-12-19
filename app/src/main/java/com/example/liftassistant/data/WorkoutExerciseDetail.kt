package com.example.liftassistant.data

import androidx.room.Embedded
import androidx.room.Relation

/**
 * A workout exercise with everything the workout screens show: its exercise (archived ones
 * included), the routine slot it came from with the slot's tags, and its sets. Read as one Room
 * relation, so a Flow of these re-emits whenever any of those rows change.
 */
data class WorkoutExerciseDetail(
    @Embedded val workoutExercise: WorkoutExercise,
    @Relation(entity = Exercise::class, parentColumn = "exerciseId", entityColumn = "id")
    val exercise: ExerciseWithCategories?,
    @Relation(entity = RoutineSlot::class, parentColumn = "routineSlotId", entityColumn = "id")
    val slot: RoutineSlotWithCategories?,
    @Relation(parentColumn = "id", entityColumn = "workoutExerciseId")
    val sets: List<WorkoutSet>
) {
    /** Sets in their saved order (relations don't sort). */
    val orderedSets: List<WorkoutSet>
        get() = sets.sortedWith(compareBy({ it.order }, { it.id }))

    /** The set scheme to show: the snapshot taken at the end, else the slot's current one. */
    val setScheme: String?
        get() = workoutExercise.setScheme ?: slot?.slot?.setScheme
}
