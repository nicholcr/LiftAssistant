package com.example.liftassistant.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.PrimaryKey

@Entity(
    tableName = "routine_slots",
    foreignKeys = [
        ForeignKey(
            entity = WorkoutRoutine::class,
            parentColumns = ["id"],
            childColumns = ["routineId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = Exercise::class,
            parentColumns = ["id"],
            childColumns = ["fixedExerciseId"],
            onDelete = ForeignKey.RESTRICT
        )
    ]
)
/**
 * One step of a routine. A fixed slot names an exercise ([fixedExerciseId]). A flexible slot
 * has none: it has a [name] (for example "Upper push") and tags (RoutineSlotCategory), and
 * during a workout the user picks an exercise with any of those tags (section 5.1).
 */
data class RoutineSlot(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val routineId: Int,
    val order: Int,
    val setScheme: String,
    val fixedExerciseId: Int? = null,
    val name: String? = null,
    val note: String? = null
)
