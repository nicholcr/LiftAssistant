package com.example.liftassistant.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import java.util.Date

@Entity(
    tableName = "workout_sets",
    foreignKeys = [ForeignKey(
        entity = WorkoutExercise::class,
        parentColumns = ["id"],
        childColumns = ["workoutExerciseId"],
        onDelete = ForeignKey.CASCADE
    )],
    indices = [Index(value = ["workoutExerciseId"])]
)
/**
 * One set of a workout exercise. [reps] and [weight] are what the user logged; new sets start
 * empty (0). [targetReps] and [targetRepsMax] come from the routine's set scheme ("8-12" gives 8
 * and 12, "5" gives 5 and 5; see [PlannedSet]), are null for sets added by hand, and are never
 * shown as hints in set rows (R-WO-12). Only sets with [completedAt] count towards PR, latest weight and history.
 */
data class WorkoutSet(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val workoutExerciseId: Int,
    val order: Int,
    val reps: Int,
    val weight: Float,
    val isAmrap: Boolean = false,
    val completedAt: Date? = null,
    val targetReps: Int? = null,
    val targetRepsMax: Int? = null
) {
    val isCompleted: Boolean
        get() = completedAt != null

    /**
     * Whether the user has filled this set in: some reps, and a weight unless the exercise is
     * bodyweight (where 0 means plain bodyweight). Only such sets can be marked complete, and
     * ending a workout offers to complete the ones the user filled in but didn't tick.
     */
    fun isFilledIn(isBodyweight: Boolean): Boolean = reps > 0 && (isBodyweight || weight != 0f)
}
