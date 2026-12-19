package com.example.liftassistant.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "workout_exercises",
    foreignKeys = [
        ForeignKey(
            entity = Workout::class,
            parentColumns = ["id"],
            childColumns = ["workoutId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = Exercise::class,
            parentColumns = ["id"],
            childColumns = ["exerciseId"],
            onDelete = ForeignKey.RESTRICT
        ),
        ForeignKey(
            entity = RoutineSlot::class,
            parentColumns = ["id"],
            childColumns = ["routineSlotId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [
        Index(value = ["workoutId"]),
        Index(value = ["exerciseId"]),
        Index(value = ["routineSlotId"])
    ]
)
data class WorkoutExercise(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val workoutId: Int,
    val exerciseId: Int?,
    val order: Int,
    val routineSlotId: Int? = null,
    /**
     * The routine slot's set scheme, copied when the workout ends so later routine edits don't
     * change past workouts (R-RT-7). Null while the workout is in progress (read the slot then)
     * and for exercises added outside a routine.
     */
    val setScheme: String? = null
)
